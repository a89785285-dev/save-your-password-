package com.syp.vault

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class Item(val id: String, val type: String, val f: Map<String, String>, val fav: Boolean = false,
                val ts: Long = System.currentTimeMillis(), val pts: Long = ts)
data class Fd(val k: String, val label: String, val kind: Char = 't')
data class Ty(val id: String, val name: String, val cat: String, val fields: List<Fd>)

sealed class Rt {
    object Home : Rt(); object Types : Rt(); object Search : Rt(); object Settings : Rt()
    object Backup : Rt(); object Gen : Rt(); object Audit : Rt()
    data class Form(val t: String, val id: String?) : Rt()
    data class Detail(val id: String) : Rt()
    data class Cat(val c: String) : Rt()
}

val LT_OPTS = listOf("أرقام (PIN)", "نقش", "حروف / كلمة مرور")
val TYPES = listOf(
    Ty("google", "حساب Google", "acc", listOf(Fd("email", "البريد الإلكتروني"), Fd("password", "كلمة المرور", 'p'), Fd("url", "رابط الدخول"))),
    Ty("other", "حساب آخر", "acc", listOf(Fd("name", "اسم الموقع / الخدمة"), Fd("url", "رابط الدخول"), Fd("user", "اسم المستخدم / البريد"), Fd("password", "كلمة المرور", 'p'))),
    Ty("game", "حساب لعبة", "game", listOf(Fd("name", "اسم اللعبة / المنصة"), Fd("user", "اسم المستخدم / البريد"), Fd("password", "كلمة المرور", 'p'), Fd("url", "رابط الدخول"))),
    Ty("pass", "كلمة مرور", "pass", listOf(Fd("name", "الاسم"), Fd("password", "كلمة المرور", 'p'))),
    Ty("phone", "رقم الهاتف", "other", listOf(Fd("name", "الاسم"), Fd("number", "رقم الهاتف"))),
    Ty("phonelock", "قفل الهاتف", "lock", listOf(Fd("name", "اسم الهاتف / الجهاز"), Fd("lt", "نوع القفل", 's'), Fd("secret", "كلمة سر القفل", 'p'))),
    Ty("otp", "رمز التحقق (2FA)", "acc", listOf(Fd("name", "الخدمة / الحساب"), Fd("secret", "المفتاح السري (Base32)", 'p'))),
    Ty("note", "ملاحظة سرية", "note", listOf(Fd("name", "العنوان"), Fd("text", "الملاحظة", 'a'))),
    Ty("card", "بطاقة بنكية", "card", listOf(Fd("name", "اسم البطاقة"), Fd("number", "رقم البطاقة"), Fd("exp", "تاريخ الانتهاء"), Fd("cvv", "CVV", 'p'), Fd("pin", "PIN", 'p'))),
    Ty("misc", "أخرى", "other", listOf(Fd("name", "العنوان"), Fd("text", "القيمة", 'a')))
)
val CATS = linkedMapOf("acc" to "الحسابات", "game" to "حسابات الألعاب", "note" to "ملاحظات سرية",
    "pass" to "كلمات المرور", "lock" to "أقفال الهاتف", "card" to "بطاقات بنكية", "other" to "أخرى")

fun tyOf(i: Item) = TYPES.first { it.id == i.type }
fun title(i: Item) = if (i.type == "google") "Google" else (i.f["name"] ?: tyOf(i).name)
fun sub(i: Item): String = if (i.type == "otp") "2FA" else
    (i.f["email"] ?: i.f["user"] ?: i.f["lt"] ?: i.f["number"]?.let { "•••• " + it.takeLast(4) } ?: i.f["url"] ?: "")

object Crypto {
    private val rnd = SecureRandom()
    fun rand(n: Int) = ByteArray(n).also { rnd.nextBytes(it) }
    fun derive(pw: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(pw.toCharArray(), salt, 250_000, 256)).encoded
    fun enc(key: ByteArray, data: ByteArray): ByteArray {
        val iv = rand(12)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        return iv + c.doFinal(data)
    }
    fun dec(key: ByteArray, blob: ByteArray): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, blob.copyOfRange(0, 12)))
        return c.doFinal(blob, 12, blob.size - 12)
    }
}

class App(val ctx: Context) {
    val prefs = ctx.getSharedPreferences("syp", Context.MODE_PRIVATE)
    var language by mutableStateOf(prefs.getString("language", "ar") ?: "ar")
    var theme by mutableStateOf(prefs.getString("theme", "dark") ?: "dark")
    init {
        sypLanguage = language
        applySypPalette(theme)
    }
    fun chooseLanguage(value: String) {
        language = if (value == "en") "en" else "ar"
        prefs.edit().putString("language", language).apply()
        sypLanguage = language
    }
    fun chooseTheme(value: String) {
        theme = if (value == "light") "light" else "dark"
        prefs.edit().putString("theme", theme).apply()
        applySypPalette(theme)
    }
    private val file = File(ctx.filesDir, "vault.bin")
    var key: ByteArray? = null
    var salt = ByteArray(16)
    val items = mutableStateListOf<Item>()
    var unlocked by mutableStateOf(false)
    var lockMin by mutableStateOf(prefs.getInt("lock", 1))
    var bioOn by mutableStateOf(prefs.contains("bio"))
    val stack = mutableStateListOf<Rt>(Rt.Home)

    fun go(r: Rt) { stack.add(r) }
    fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }
    fun root(r: Rt) { stack.clear(); stack.add(Rt.Home); if (r != Rt.Home) stack.add(r) }

    fun exists() = file.exists()
    fun diskSalt(): ByteArray = file.readBytes().copyOfRange(0, 16)
    fun create(s: ByteArray, k: ByteArray) { salt = s; key = k; items.clear(); save(); unlocked = true }
    fun load(k: ByteArray): Boolean = try {
        val b = file.readBytes()
        parse(String(Crypto.dec(k, b.copyOfRange(16, b.size))))
        salt = b.copyOfRange(0, 16); key = k; unlocked = true; true
    } catch (e: Exception) { false }

    private fun parse(json: String) {
        val arr = JSONArray(json); val out = mutableListOf<Item>()
        for (n in 0 until arr.length()) {
            val o = arr.getJSONObject(n); val fo = o.getJSONObject("f"); val m = mutableMapOf<String, String>()
            fo.keys().forEach { m[it] = fo.getString(it) }
            out.add(Item(o.getString("id"), o.getString("type"), m, o.optBoolean("fav"), o.optLong("ts"), o.optLong("pts")))
        }
        items.clear(); items.addAll(out)
    }
    private fun toJson(): String {
        val arr = JSONArray()
        items.forEach { arr.put(JSONObject().put("id", it.id).put("type", it.type).put("fav", it.fav).put("ts", it.ts).put("pts", it.pts).put("f", JSONObject(it.f as Map<*, *>))) }
        return arr.toString()
    }
    fun save() { file.writeBytes(salt + Crypto.enc(key!!, toJson().toByteArray())) }
    fun put(i: Item) { val x = items.indexOfFirst { it.id == i.id }; if (x >= 0) items[x] = i else items.add(i); save() }
    fun remove(id: String) { items.removeAll { it.id == id }; save() }
    fun lock() { key = null; items.clear(); unlocked = false; stack.clear(); stack.add(Rt.Home) }
    fun changePw(s: ByteArray, k: ByteArray) { salt = s; key = k; save(); prefs.edit().remove("bio").apply(); bioOn = false }
    fun backup(): String = Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
    fun restore(text: String, pw: String): Boolean = try {
        val b = Base64.decode(text.trim(), Base64.DEFAULT)
        val plain = Crypto.dec(Crypto.derive(pw, b.copyOfRange(0, 16)), b.copyOfRange(16, b.size))
        parse(String(plain)); save(); true
    } catch (e: Exception) { false }
    fun wipe() { file.delete(); prefs.edit().clear().apply(); bioOn = false; lock() }
    fun setLock(m: Int) { lockMin = m; prefs.edit().putInt("lock", m).apply() }

    fun waitSec(): Long { val u = prefs.getLong("until", 0); val d = u - System.currentTimeMillis(); return if (d > 0) d / 1000 + 1 else 0 }
    fun fail() {
        val n = prefs.getInt("n", 0) + 1
        val e = prefs.edit().putInt("n", n)
        if (n >= 5) e.putLong("until", System.currentTimeMillis() + 30000L * (1 shl minOf(n - 5, 4)))
        e.apply()
    }
    fun ok() { prefs.edit().remove("n").remove("until").apply() }
}

object Bio {
    private const val ALIAS = "syp_bio"
    fun available(ctx: Context) = BiometricManager.from(ctx).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
    private fun secret(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        g.init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setUserAuthenticationRequired(true).setInvalidatedByBiometricEnrollment(true).build())
        return g.generateKey()
    }
    private fun prompt(act: FragmentActivity, title: String, c: Cipher, ok: (Cipher) -> Unit, fail: () -> Unit) {
        val info = BiometricPrompt.PromptInfo.Builder().setTitle(title).setNegativeButtonText("إلغاء")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG).build()
        BiometricPrompt(act, ContextCompat.getMainExecutor(act), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(r: BiometricPrompt.AuthenticationResult) { r.cryptoObject?.cipher?.let(ok) ?: fail() }
            override fun onAuthenticationError(code: Int, msg: CharSequence) { fail() }
        }).authenticate(info, BiometricPrompt.CryptoObject(c))
    }
    fun enable(act: FragmentActivity, app: App, done: (Boolean) -> Unit) {
        try {
            val c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE, secret())
            prompt(act, "تفعيل البصمة", c, { ci ->
                val ct = ci.doFinal(app.key!!)
                app.prefs.edit().putString("bio", Base64.encodeToString(ci.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(ct, Base64.NO_WRAP)).apply()
                app.bioOn = true; done(true)
            }, { done(false) })
        } catch (e: Exception) { done(false) }
    }
    fun unlock(act: FragmentActivity, app: App, fail: () -> Unit) {
        val s = app.prefs.getString("bio", null) ?: return fail()
        try {
            val (ivS, ctS) = s.split(":")
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, secret(), GCMParameterSpec(128, Base64.decode(ivS, Base64.NO_WRAP)))
            prompt(act, "فتح الخزنة", c, { ci ->
                try { if (!app.load(ci.doFinal(Base64.decode(ctS, Base64.NO_WRAP)))) fail() } catch (e: Exception) { fail() }
            }, fail)
        } catch (e: Exception) { app.prefs.edit().remove("bio").apply(); app.bioOn = false; fail() }
    }
}

fun b32(s: String): ByteArray? {
    val a = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"; var buf = 0; var bits = 0; val out = ArrayList<Byte>()
    for (ch in s.uppercase().filter { it != ' ' && it != '=' && it != '-' }) {
        val v = a.indexOf(ch); if (v < 0) return null
        buf = ((buf shl 5) or v) and 0xFFFF; bits += 5
        if (bits >= 8) { out.add(((buf shr (bits - 8)) and 255).toByte()); bits -= 8 }
    }
    return out.toByteArray()
}
fun totp(secret: String): String? {
    val k = b32(secret) ?: return null; if (k.isEmpty()) return null
    val msg = ByteBuffer.allocate(8).putLong(System.currentTimeMillis() / 30000).array()
    val mac = Mac.getInstance("HmacSHA1"); mac.init(SecretKeySpec(k, "HmacSHA1"))
    val h = mac.doFinal(msg); val o = h[19].toInt() and 15
    val n = ((h[o].toInt() and 127) shl 24) or ((h[o + 1].toInt() and 255) shl 16) or ((h[o + 2].toInt() and 255) shl 8) or (h[o + 3].toInt() and 255)
    return (n % 1000000).toString().padStart(6, '0')
}

fun strength(p: String): Int {
    if (p.isEmpty()) return 0
    var s = 0
    if (p.length >= 8) s++; if (p.length >= 12) s++; if (p.length >= 16) s++
    if (p.any { it.isLowerCase() } && p.any { it.isUpperCase() }) s++
    if (p.any { it.isDigit() }) s++; if (p.any { !it.isLetterOrDigit() }) s++
    if (p.toSet().size == 1 || Regex("password|123456|qwerty|admin|111111|abc123|iloveyou", RegexOption.IGNORE_CASE).containsMatchIn(p)) s = minOf(s, 1)
    return if (s <= 1) 1 else if (s <= 3) 2 else if (s <= 4) 3 else 4
}
fun genPw(len: Int, up: Boolean, lo: Boolean, di: Boolean, sy: Boolean): String {
    val sets = listOfNotNull(if (up) "ABCDEFGHJKLMNPQRSTUVWXYZ" else null, if (lo) "abcdefghijkmnpqrstuvwxyz" else null,
        if (di) "23456789" else null, if (sy) "!@#$%^&*-_+=?" else null)
    if (sets.isEmpty()) return ""
    val all = sets.joinToString(""); val r = SecureRandom()
    val out = sets.map { it[r.nextInt(it.length)] }.toMutableList()
    while (out.size < len) out.add(all[r.nextInt(all.length)])
    out.shuffle(r)
    return out.joinToString("")
}
data class Aud(val score: Int, val w: Int, val d: Int, val o: Int, val bad: List<Pair<Item, List<String>>>)
fun audit(items: List<Item>): Aud {
    val pw = items.filter { !it.f["password"].isNullOrEmpty() }
    val cnt = pw.groupingBy { it.f["password"] }.eachCount(); val now = System.currentTimeMillis()
    val res = pw.map { i ->
        val p = i.f["password"]!!; val l = mutableListOf<String>()
        if (strength(p) <= 1) l.add("ضعيفة"); if ((cnt[p] ?: 0) > 1) l.add("مكررة"); if (now - i.pts > 15552000000L) l.add("قديمة")
        i to l.toList()
    }
    val bad = res.filter { it.second.isNotEmpty() }
    return Aud(if (res.isEmpty()) 100 else 100 * (res.size - bad.size) / res.size,
        res.count { "ضعيفة" in it.second }, res.count { "مكررة" in it.second }, res.count { "قديمة" in it.second }, bad)
}
