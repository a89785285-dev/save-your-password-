package com.syp.passwordvault

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import java.security.KeyStore
import javax.crypto.spec.IvParameterSpec
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties

data class VaultEntry(
    val id: String,
    val title: String,
    val username: String,
    val password: String,
    val url: String,
    val notes: String,
    val category: String,
    val cardHolder: String = "",
    val cardNumber: String = "",
    val cardExpiry: String = "",
    val cardSecurityCode: String = "",
    val deviceLockType: String = "",
    val deviceLockValue: String = "",
    val phoneNumber: String = ""
) {
    fun toJson() = JSONObject().apply {
        put("id", id); put("title", title); put("username", username)
        put("password", password); put("url", url); put("notes", notes)
        put("category", category)
        put("cardHolder", cardHolder); put("cardNumber", cardNumber)
        put("cardExpiry", cardExpiry); put("cardSecurityCode", cardSecurityCode)
        put("deviceLockType", deviceLockType); put("deviceLockValue", deviceLockValue)
        put("phoneNumber", phoneNumber)
    }
    companion object {
        fun fromJson(o: JSONObject) = VaultEntry(
            o.optString("id"), o.optString("title"), o.optString("username"),
            o.optString("password"), o.optString("url"), o.optString("notes"),
            o.optString("category", "عام"),
            o.optString("cardHolder"), o.optString("cardNumber"), o.optString("cardExpiry"),
            o.optString("cardSecurityCode"), o.optString("deviceLockType"),
            o.optString("deviceLockValue"), o.optString("phoneNumber")
        )
    }
}

/**
 * Local encrypted vault. The master password is never stored.
 * PBKDF2 derives an AES-256 key; AES-GCM authenticates every encrypted payload.
 */
class VaultStore(context: Context) {
    private val prefs = context.getSharedPreferences("syp_vault_meta", Context.MODE_PRIVATE)
    private val file = File(context.filesDir, "vault.enc")
    private var sessionKey: SecretKey? = null
    private val random = SecureRandom()

    fun isConfigured(): Boolean = prefs.contains("salt") && prefs.contains("check")

    @Synchronized fun createMasterPassword(password: CharArray) {
        require(password.size >= 10) { "يجب أن تتكون كلمة المرور الرئيسية من 10 أحرف على الأقل." }
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val key = derive(password, salt)
        val check = encrypt("SYP-VAULT-VERIFIED".toByteArray(Charsets.UTF_8), key)
        check(prefs.edit()
            .putString("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("check", Base64.encodeToString(check, Base64.NO_WRAP))
            .commit())
        sessionKey = key
        writeEntries(emptyList())
    }

    @Synchronized fun unlock(password: CharArray): Boolean {
        val saltText = prefs.getString("salt", null) ?: return false
        val checkText = prefs.getString("check", null) ?: return false
        return try {
            val key = derive(password, Base64.decode(saltText, Base64.NO_WRAP))
            val plain = decrypt(Base64.decode(checkText, Base64.NO_WRAP), key)
            if (String(plain, Charsets.UTF_8) != "SYP-VAULT-VERIFIED") false
            else { sessionKey = key; true }
        } catch (_: Exception) { false }
    }

    @Synchronized fun lock() { sessionKey = null }

    @Synchronized fun entries(): List<VaultEntry> {
        val key = sessionKey ?: error("الخزنة مقفلة")
        if (!file.exists()) return emptyList()
        val array = JSONArray(String(decrypt(file.readBytes(), key), Charsets.UTF_8))
        return (0 until array.length()).map { VaultEntry.fromJson(array.getJSONObject(it)) }
    }

    @Synchronized fun saveEntries(entries: List<VaultEntry>) {
        check(sessionKey != null) { "الخزنة مقفلة" }
        writeEntries(entries)
    }

    private fun writeEntries(entries: List<VaultEntry>) {
        val key = sessionKey ?: error("الخزنة مقفلة")
        val array = JSONArray()
        entries.forEach { array.put(it.toJson()) }
        val encrypted = encrypt(array.toString().toByteArray(Charsets.UTF_8), key)
        val temp = File(file.parentFile, "vault.enc.tmp")
        temp.writeBytes(encrypted)
        if (!temp.renameTo(file)) {
            file.writeBytes(encrypted)
            temp.delete()
        }
    }

    @Synchronized fun exportBackup(): ByteArray {
        val key = sessionKey ?: error("الخزنة مقفلة")
        val payload = JSONObject().put("format", "SYP_BACKUP_V1")
            .put("salt", prefs.getString("salt", ""))
            .put("check", prefs.getString("check", ""))
            .put("vault", Base64.encodeToString(file.takeIf { it.exists() }?.readBytes() ?: encrypt("[]".toByteArray(), key), Base64.NO_WRAP))
        return payload.toString(2).toByteArray(Charsets.UTF_8)
    }

    @Synchronized fun importBackup(bytes: ByteArray, masterPassword: CharArray) {
        val root = JSONObject(String(bytes, Charsets.UTF_8))
        require(root.optString("format") == "SYP_BACKUP_V1") { "ملف النسخة الاحتياطية غير معروف." }
        val saltText = root.getString("salt")
        val checkText = root.getString("check")
        val salt = Base64.decode(saltText, Base64.NO_WRAP)
        val key = derive(masterPassword, salt)
        val verified = decrypt(Base64.decode(checkText, Base64.NO_WRAP), key)
        require(String(verified, Charsets.UTF_8) == "SYP-VAULT-VERIFIED") { "كلمة المرور الرئيسية غير صحيحة لهذه النسخة." }
        val vaultBytes = Base64.decode(root.getString("vault"), Base64.NO_WRAP)
        decrypt(vaultBytes, key) // authenticate before replacing the current file
        val temp = File(file.parentFile, "vault.restore.tmp")
        temp.writeBytes(vaultBytes)
        if (!temp.renameTo(file)) { file.writeBytes(vaultBytes); temp.delete() }
        check(prefs.edit().putString("salt", saltText).putString("check", checkText).commit())
        sessionKey = key
    }

    /** Re-encrypts the complete vault under a new master password. */
    @Synchronized fun changeMasterPassword(newPassword: CharArray) {
        require(newPassword.size >= 10) { "يجب أن تتكون كلمة المرور الرئيسية من 10 أحرف على الأقل." }
        val oldKey = sessionKey ?: error("افتح الخزنة أولاً")
        val currentEntries = entries()
        val newSalt = ByteArray(16).also { random.nextBytes(it) }
        val newKey = derive(newPassword, newSalt)
        val newCheck = encrypt("SYP-VAULT-VERIFIED".toByteArray(Charsets.UTF_8), newKey)
        val array = JSONArray()
        currentEntries.forEach { array.put(it.toJson()) }
        val encryptedVault = encrypt(array.toString().toByteArray(Charsets.UTF_8), newKey)
        val temp = File(file.parentFile, "vault.password.tmp")
        temp.writeBytes(encryptedVault)
        if (!temp.renameTo(file)) {
            temp.delete()
            error("تعذر تحديث ملف الخزنة بأمان.")
        }
        val committed = prefs.edit()
            .putString("salt", Base64.encodeToString(newSalt, Base64.NO_WRAP))
            .putString("check", Base64.encodeToString(newCheck, Base64.NO_WRAP))
            .commit()
        if (!committed) {
            // Restore the previous vault ciphertext if metadata could not be committed.
            val oldArray = JSONArray()
            currentEntries.forEach { oldArray.put(it.toJson()) }
            val restore = encrypt(oldArray.toString().toByteArray(Charsets.UTF_8), oldKey)
            file.writeBytes(restore)
            error("تعذر حفظ إعدادات كلمة المرور الجديدة.")
        }
        sessionKey = newKey
        disableBiometric()
    }

    fun isBiometricEnabled(): Boolean = prefs.contains("bio_iv") && prefs.contains("bio_blob")

    @Synchronized fun prepareBiometricEnrollment(): Cipher {
        check(sessionKey != null) { "افتح الخزنة أولاً" }
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (!keyStore.containsAlias("SYP_BIOMETRIC_KEY")) {
            val generator = javax.crypto.KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            val builder = KeyGenParameterSpec.Builder("SYP_BIOMETRIC_KEY",
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setUserAuthenticationRequired(true)
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
            } else {
                builder.setUserAuthenticationValidityDurationSeconds(-1)
            }
            generator.init(builder.build())
            generator.generateKey()
        }
        val key = keyStore.getKey("SYP_BIOMETRIC_KEY", null) as SecretKey
        return Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key) }
    }

    @Synchronized fun completeBiometricEnrollment(cipher: Cipher) {
        val key = sessionKey ?: error("الخزنة مقفلة")
        val encrypted = cipher.doFinal(key.encoded)
        check(prefs.edit()
            .putString("bio_iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString("bio_blob", Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .commit()) { "تعذر حفظ إعداد البصمة" }
    }

    @Synchronized fun prepareBiometricUnlock(): Cipher {
        check(isBiometricEnabled()) { "لم يتم تفعيل البصمة" }
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val key = keyStore.getKey("SYP_BIOMETRIC_KEY", null) as? SecretKey
            ?: error("مفتاح البصمة غير موجود")
        val iv = Base64.decode(prefs.getString("bio_iv", null), Base64.NO_WRAP)
        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        }
    }

    @Synchronized fun completeBiometricUnlock(cipher: Cipher) {
        val blob = Base64.decode(prefs.getString("bio_blob", null), Base64.NO_WRAP)
        sessionKey = SecretKeySpec(cipher.doFinal(blob), "AES")
        try { entries() } catch (e: Exception) { sessionKey = null; throw e } // Verify the recovered key against the vault.
    }

    @Synchronized fun disableBiometric() {
        prefs.edit().remove("bio_iv").remove("bio_blob").commit()
        try {
            KeyStore.getInstance("AndroidKeyStore").apply { load(null); deleteEntry("SYP_BIOMETRIC_KEY") }
        } catch (_: Exception) { }
    }

    private fun derive(password: CharArray, salt: ByteArray): SecretKey {
        val spec = PBEKeySpec(password, salt, 310_000, 256)
        return try {
            SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded, "AES")
        } finally { spec.clearPassword() }
    }

    private fun encrypt(plain: ByteArray, key: SecretKey): ByteArray {
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        return iv + cipher.doFinal(plain)
    }

    private fun decrypt(payload: ByteArray, key: SecretKey): ByteArray {
        require(payload.size > 28) { "بيانات مشفرة غير صالحة" }
        val iv = payload.copyOfRange(0, 12)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return cipher.doFinal(payload.copyOfRange(12, payload.size))
    }
}
