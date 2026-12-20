package com.syp.vault

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

var cBg by mutableStateOf(Color(0xFF070B1E)); var cCard by mutableStateOf(Color(0xFF111733)); val cAc = Color(0xFF6D5DF6); val cAc2 = Color(0xFF4F8BFF)
var cMu by mutableStateOf(Color(0xFF8D96C6)); var cBd by mutableStateOf(Color(0xFF222A56)); val cOk = Color(0xFF2EE59D); val cRd = Color(0xFFFF5B6E)
var sypLanguage by mutableStateOf("ar")
var sypThemeMode by mutableStateOf("dark")
fun applySypPalette(mode: String) {
    sypThemeMode = mode
    if (mode == "light") {
        cBg = Color(0xFFF4F6FF); cCard = Color(0xFFFFFFFF); cMu = Color(0xFF59627E); cBd = Color(0xFFD9DFF2)
    } else {
        cBg = Color(0xFF070B1E); cCard = Color(0xFF111733); cMu = Color(0xFF8D96C6); cBd = Color(0xFF222A56)
    }
}
fun trText(ar: String): String {
    if (sypLanguage != "en") return ar
    val exact = mapOf(
        "اللغة" to "Language", "المظهر" to "Appearance", "العربية" to "Arabic", "داكن" to "Dark", "فاتح" to "Light",
        "ضعيفة" to "Weak", "مقبولة" to "Fair", "جيدة" to "Good", "قوية" to "Strong",
        "تم النسخ (يُمسح بعد 30 ثانية)" to "Copied (cleared after 30 seconds)", "إخفاء" to "Hide", "إظهار" to "Show",
        "تعذّر التحقق، استخدم كلمة المرور" to "Verification failed. Use your password",
        "أنشئ كلمة المرور الرئيسية" to "Create your master password", "افتح خزنتك بأمان" to "Unlock your vault",
        "فتح بالبصمة" to "Unlock with biometrics", "كلمة المرور الرئيسية" to "Master password",
        "أعد كتابة كلمة المرور" to "Re-enter password", "إن نسيتها فلا يمكن استرجاع بياناتك لأن التشفير يعتمد عليها." to "If you forget it, your encrypted data cannot be recovered.",
        "إنشاء الخزنة" to "Create vault", "فتح" to "Unlock", "كلمة المرور قصيرة (8 أحرف على الأقل)" to "Password is too short (at least 8 characters)",
        "كلمتا المرور غير متطابقتين" to "Passwords do not match", "كلمة المرور غير صحيحة" to "Incorrect password",
        "بياناتك مشفّرة على هذا الجهاز ولا يتم إرسالها لأي سيرفر" to "Your data is encrypted on this device and is not sent to a server",
        "الرئيسية" to "Home", "بحث" to "Search", "النسخ الاحتياطي" to "Backup", "المزيد" to "More",
        "خزنتك آمنة" to "Your vault is secure", "كل بياناتك محفوظة محلياً" to "All your data is stored locally",
        "فحص الأمان" to "Security check", "كل شيء سليم" to "Everything looks good", "مولّد كلمات المرور" to "Password generator",
        "كلمات قوية بنقرة" to "Strong passwords in one tap", "المفضلة" to "Favorites", "أقسامي" to "Categories",
        "＋ إضافة عنصر جديد" to "＋ Add new item", "إضافة عنصر جديد" to "Add new item", "التالي" to "Next",
        "مسح النقش" to "Clear pattern", "الحقل الأول مطلوب" to "The first field is required",
        "المفتاح غير صالح (Base32)" to "Invalid key (Base32)", "نقش" to "Pattern", "ارسم نقشاً من 4 نقاط على الأقل" to "Draw a pattern using at least 4 dots",
        "أدخل كلمة سر القفل" to "Enter the lock credential", "تعديل العنصر" to "Edit item", "توليد" to "Generate",
        "حفظ" to "Save", "حذف العنصر؟" to "Delete item?", "حذف" to "Delete", "إلغاء" to "Cancel",
        "تفاصيل العنصر" to "Item details", "رمز التحقق" to "Verification code", "نسخ الكل" to "Copy all",
        "فتح الرابط" to "Open link", "تعذّر فتح الرابط" to "Could not open link", "لا توجد عناصر" to "No items",
        "البحث" to "Search", "ابحث عن أي عنصر..." to "Search for any item...", "نسخ" to "Copy",
        "توليد جديد" to "Generate again", "أحرف كبيرة (A-Z)" to "Uppercase (A-Z)", "أحرف صغيرة (a-z)" to "Lowercase (a-z)",
        "أرقام (0-9)" to "Numbers (0-9)", "رموز (!@#$)" to "Symbols (!@#$)", "تحتاج انتباه" to "Needs attention",
        "لا توجد مشاكل ✓" to "No issues ✓", "احفظ نسخة احتياطية مشفرة" to "Save an encrypted backup",
        "النسخة مشفرة بكلمة مرورك الرئيسية الحالية، ويمكنك نقلها إلى جهاز آخر." to "The backup is encrypted with your current master password and can be moved to another device.",
        "إنشاء نسخة احتياطية" to "Create backup", "نسخ النص" to "Copy text", "مشاركة" to "Share",
        "استعادة نسخة" to "Restore backup", "الصق نص النسخة الاحتياطية" to "Paste backup text",
        "كلمة المرور الرئيسية وقت إنشاء النسخة" to "Master password used when the backup was created",
        "استعادة" to "Restore", "نص النسخة الاحتياطية غير صالح" to "Invalid backup text",
        "تمت الاستعادة" to "Backup restored", "كلمة المرور غير صحيحة أو النسخة تالفة" to "Incorrect password or damaged backup",
        "قفل التطبيق تلقائياً" to "Auto-lock app", "بعد دقيقة واحدة" to "After 1 minute", "بعد 5 دقائق" to "After 5 minutes",
        "بعد 15 دقيقة" to "After 15 minutes", "بعد 30 دقيقة" to "After 30 minutes", "بدون قفل تلقائي" to "Never auto-lock",
        "تغيير كلمة المرور الرئيسية" to "Change master password", "كلمة المرور الجديدة" to "New password",
        "أعد كتابتها" to "Re-enter it", "سيتم تعطيل البصمة وعليك تفعيلها من جديد." to "Biometrics will be disabled and must be enabled again.",
        "تم تغيير كلمة المرور" to "Password changed", "تغيير" to "Change", "مسح كل البيانات نهائياً؟" to "Permanently erase all data?",
        "مسح" to "Erase", "الإعدادات" to "Settings", "المصادقة البيومترية" to "Biometric authentication",
        "البصمة أو الوجه" to "Fingerprint or face", "لا توجد بصمة مسجّلة على الجهاز" to "No biometrics are enrolled on this device",
        "تعذّر تفعيل البصمة" to "Could not enable biometrics", "تشفير البيانات" to "Data encryption",
        "قفل الآن" to "Lock now", "مسح كل البيانات" to "Erase all data",
        "AES-256-GCM + PBKDF2-SHA256 (250,000) • منع لقطات الشاشة • مسح الحافظة بعد 30 ثانية" to "AES-256-GCM + PBKDF2-SHA256 (250,000) • Screenshot protection • Clipboard cleared after 30 seconds", "الحسابات" to "Accounts", "حسابات الألعاب" to "Gaming accounts",
        "ملاحظات سرية" to "Secure notes", "كلمات المرور" to "Passwords", "أقفال الهاتف" to "Device locks",
        "بطاقات بنكية" to "Bank cards", "أخرى" to "Other", "أرقام (PIN)" to "Numbers (PIN)",
        "حروف / كلمة مرور" to "Letters / password", "حساب Google" to "Google account", "البريد الإلكتروني" to "Email",
        "رابط الدخول" to "Login URL", "حساب آخر" to "Other account", "اسم الموقع / الخدمة" to "Website / service name",
        "اسم المستخدم / البريد" to "Username / email", "حساب لعبة" to "Game account", "اسم اللعبة / المنصة" to "Game / platform name",
        "الاسم" to "Name", "رقم الهاتف" to "Phone number", "قفل الهاتف" to "Device lock",
        "اسم الهاتف / الجهاز" to "Phone / device name", "نوع القفل" to "Lock type", "كلمة سر القفل" to "Lock credential",
        "رمز التحقق (2FA)" to "Two-factor code (2FA)", "الخدمة / الحساب" to "Service / account",
        "المفتاح السري (Base32)" to "Secret key (Base32)", "ملاحظة سرية" to "Secure note", "العنوان" to "Title",
        "الملاحظة" to "Note", "بطاقة بنكية" to "Bank card", "اسم البطاقة" to "Card name",
        "رقم البطاقة" to "Card number", "تاريخ الانتهاء" to "Expiry date", "القيمة" to "Value",
    )
    exact[ar]?.let { return it }
    if (ar.startsWith("محاولات كثيرة، انتظر ")) return "Too many attempts. Wait " + ar.substringAfter("انتظر ").removeSuffix(" ثانية") + " seconds"
    if (ar.startsWith("تحتاج انتباه (")) return "Needs attention (" + ar.substringAfter("(").removeSuffix(")") + ")"
    if (ar.startsWith("بعد ") && ar.endsWith(" دقيقة من عدم الاستخدام")) return ar.removePrefix("بعد ").removeSuffix(" دقيقة من عدم الاستخدام") + " minutes of inactivity"
    if (ar.startsWith("الطول: ")) return "Length: " + ar.removePrefix("الطول: ")
    if (ar.startsWith("ضعيفة: ")) return ar.replace("ضعيفة:", "Weak:").replace("مكررة:", "Repeated:").replace("قديمة (أكثر من 6 أشهر):", "Old (over 6 months):")
    return ar
}
@Composable fun Text(
    text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified, fontStyle: FontStyle? = null, fontWeight: FontWeight? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified, textDecoration: TextDecoration? = null, textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified, overflow: TextOverflow = TextOverflow.Clip, softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE, minLines: Int = 1, onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current
) {
    androidx.compose.material3.Text(
        text = trText(text), modifier = modifier, color = color, fontSize = fontSize,
        fontStyle = fontStyle, fontWeight = fontWeight, letterSpacing = letterSpacing,
        textDecoration = textDecoration, textAlign = textAlign, lineHeight = lineHeight,
        overflow = overflow, softWrap = softWrap, maxLines = maxLines, minLines = minLines,
        onTextLayout = onTextLayout, style = style
    )
}
val SCOL = listOf(Color(0xFF444444), cRd, Color(0xFFFFB04A), Color(0xFF9BE15D), cOk)
val SLAB = listOf("", "ضعيفة", "مقبولة", "جيدة", "قوية")

@Composable fun SypTheme(c: @Composable () -> Unit) = MaterialTheme(
    colorScheme = if (sypThemeMode == "light")
        lightColorScheme(primary = cAc2, background = cBg, surface = cCard, onBackground = Color(0xFF151A2D), onSurface = Color(0xFF151A2D))
    else darkColorScheme(primary = cAc2, background = cBg, surface = cCard, onBackground = Color.White, onSurface = Color.White),
    content = c)

fun toast(c: Context, m: String) = Toast.makeText(c, trText(m), Toast.LENGTH_SHORT).show()
fun copy(c: Context, text: String) {
    val cm = c.getSystemService(ClipboardManager::class.java)
    val clip = ClipData.newPlainText("syp", text)
    clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
    cm.setPrimaryClip(clip); toast(c, "تم النسخ (يُمسح بعد 30 ثانية)")
    Handler(Looper.getMainLooper()).postDelayed({
        if (Build.VERSION.SDK_INT >= 28) cm.clearPrimaryClip() else cm.setPrimaryClip(ClipData.newPlainText("", ""))
    }, 30000)
}

@Composable fun LanguageThemeSettings(app: App) {
    Panel {
        Text("اللغة", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = app.language == "ar", onClick = { app.chooseLanguage("ar") }, label = { Text("العربية") })
            FilterChip(selected = app.language == "en", onClick = { app.chooseLanguage("en") }, label = { Text("English") })
        }
        Spacer(Modifier.height(8.dp))
        Text("المظهر", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = app.theme == "dark", onClick = { app.chooseTheme("dark") }, label = { Text("داكن") })
            FilterChip(selected = app.theme == "light", onClick = { app.chooseTheme("light") }, label = { Text("فاتح") })
        }
    }
}

@Composable fun Panel(mod: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val sh = RoundedCornerShape(16.dp)
    var m = mod.fillMaxWidth().clip(sh).background(cCard).border(1.dp, cBd, sh)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Column(m.padding(14.dp), content = content)
}
@Composable fun Btn(text: String, outline: Boolean = false, enabled: Boolean = true, mod: Modifier = Modifier.fillMaxWidth(), onClick: () -> Unit) {
    if (outline) OutlinedButton(onClick, mod.height(52.dp), enabled = enabled, shape = RoundedCornerShape(16.dp)) { Text(text) }
    else Button(onClick, mod.height(52.dp), enabled = enabled, shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = cAc)) { Text(text, fontWeight = FontWeight.Bold) }
}
@Composable fun PField(label: String, value: String, mod: Modifier = Modifier.fillMaxWidth(), onChange: (String) -> Unit) {
    var show by remember { mutableStateOf(false) }
    OutlinedTextField(value, onChange, mod, label = { Text(label) }, singleLine = true,
        visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = { TextButton({ show = !show }) { Text(if (show) "إخفاء" else "إظهار", fontSize = 12.sp) } })
}
@Composable fun Screen(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(cBg)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.width(120.dp), content = actions)
            Text(title, Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Box(Modifier.width(120.dp), contentAlignment = Alignment.CenterEnd) {
                if (onBack != null) IconButton(onBack) { Icon(Icons.Default.ArrowBack, null) }
            }
        }
        content()
    }
}
@Composable fun Avatar(i: Item, size: Int = 44) {
    Box(Modifier.size(size.dp).clip(RoundedCornerShape(12.dp)).background(Color.hsv((title(i).hashCode().mod(360)).toFloat(), 0.55f, 0.55f)), contentAlignment = Alignment.Center) {
        Text(title(i).take(1).uppercase(), fontWeight = FontWeight.Bold, fontSize = (size / 2).sp)
    }
}
@Composable fun ItemRow(i: Item, onClick: () -> Unit) {
    Panel(Modifier.padding(bottom = 10.dp), onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(i)
            Column(Modifier.weight(1f)) { Text(title(i), fontWeight = FontWeight.Bold); Text(sub(i), color = cMu, fontSize = 13.sp, maxLines = 1) }
            if (i.fav) Icon(Icons.Default.Star, null, tint = Color(0xFFFFC933))
        }
    }
}
@Composable fun Brand(small: Boolean = false) {
    Column(Modifier.fillMaxWidth().padding(vertical = if (small) 4.dp else 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(if (small) 64.dp else 96.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFF16256B)).border(3.dp, cAc2, RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Lock, null, Modifier.size(if (small) 32.dp else 48.dp), tint = Color(0xFFE9ECFF))
        }
        Text("SAVE YOUR PASSWORD", fontWeight = FontWeight.Bold, fontSize = if (small) 16.sp else 20.sp)
        Text("SYP", fontWeight = FontWeight.ExtraBold, fontSize = if (small) 24.sp else 34.sp, color = cAc2)
    }
}

@Composable fun Root(app: App, act: FragmentActivity) {
    Surface(Modifier.fillMaxSize(), color = cBg, contentColor = if (sypThemeMode == "light") Color(0xFF151A2D) else Color.White) {
        if (!app.unlocked) LockScreen(app, act) else Main(app, act)
    }
}

@Composable fun LockScreen(app: App, act: FragmentActivity) {
    val first = !app.exists()
    var pw by remember { mutableStateOf("") }; var pw2 by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    val sc = rememberCoroutineScope()
    fun bio() { Bio.unlock(act, app) { err = "تعذّر التحقق، استخدم كلمة المرور" } }
    LaunchedEffect(Unit) { if (!first && app.bioOn && Bio.available(act)) bio() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Brand()
        Text(if (first) "أنشئ كلمة المرور الرئيسية" else "افتح خزنتك بأمان", fontSize = 20.sp)
        if (!first && app.bioOn && Bio.available(act)) Btn("فتح بالبصمة", outline = true) { bio() }
        PField("كلمة المرور الرئيسية", pw) { pw = it }
        if (first) {
            PField("أعد كتابة كلمة المرور", pw2) { pw2 = it }
            Text("إن نسيتها فلا يمكن استرجاع بياناتك لأن التشفير يعتمد عليها.", color = cMu, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
        if (err.isNotEmpty()) Text(err, color = cRd)
        Btn(if (first) "إنشاء الخزنة" else "فتح", enabled = !busy) {
            sc.launch {
                busy = true; err = ""
                val w = app.waitSec()
                if (w > 0) err = "محاولات كثيرة، انتظر $w ثانية"
                else if (first) {
                    if (pw.length < 8) err = "كلمة المرور قصيرة (8 أحرف على الأقل)"
                    else if (pw != pw2) err = "كلمتا المرور غير متطابقتين"
                    else { val s = Crypto.rand(16); val k = withContext(Dispatchers.Default) { Crypto.derive(pw, s) }; app.create(s, k) }
                } else {
                    val k = withContext(Dispatchers.Default) { Crypto.derive(pw, app.diskSalt()) }
                    if (app.load(k)) app.ok() else { app.fail(); err = "كلمة المرور غير صحيحة" }
                }
                busy = false
            }
        }
        Text("بياناتك مشفّرة على هذا الجهاز ولا يتم إرسالها لأي سيرفر", color = cMu, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

@Composable fun Shell(app: App, cur: String, content: @Composable () -> Unit) {
    Scaffold(containerColor = cBg, bottomBar = {
        NavigationBar(containerColor = cCard) {
            listOf(Triple("home", "الرئيسية", Icons.Default.Home), Triple("search", "بحث", Icons.Default.Search),
                Triple("backup", "النسخ الاحتياطي", Icons.Default.Share), Triple("more", "المزيد", Icons.Default.Settings)).forEach { (k, l, ic) ->
                NavigationBarItem(selected = cur == k, onClick = {
                    val r: Rt = when (k) { "home" -> Rt.Home; "search" -> Rt.Search; "backup" -> Rt.Backup; else -> Rt.Settings }
                    app.root(r)
                }, icon = { Icon(ic, null) }, label = { Text(l, fontSize = 11.sp) })
            }
        }
    }) { p -> Box(Modifier.padding(p).fillMaxSize()) { content() } }
}

@Composable fun Main(app: App, act: FragmentActivity) {
    BackHandler(enabled = app.stack.size > 1) { app.back() }
    when (val r = app.stack.last()) {
        Rt.Home -> Shell(app, "home") { Home(app) }
        Rt.Search -> Shell(app, "search") { Search(app) }
        Rt.Backup -> Shell(app, "backup") { Backup(app) }
        Rt.Settings -> Shell(app, "more") { SettingsScr(app, act) }
        Rt.Types -> TypesScr(app)
        Rt.Gen -> GenScr(app)
        Rt.Audit -> AuditScr(app)
        is Rt.Form -> FormScr(app, r.t, r.id)
        is Rt.Detail -> DetailScr(app, r.id)
        is Rt.Cat -> CatScr(app, r.c)
    }
}

@Composable fun Home(app: App) {
    val a = audit(app.items)
    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            item { Brand(true) }
            item {
                Panel(Modifier.padding(vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.size(52.dp).border(3.dp, cOk, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Default.Check, null, tint = cOk) }
                        Column { Text("خزنتك آمنة", fontWeight = FontWeight.Bold, fontSize = 20.sp); Text("كل بياناتك محفوظة محلياً", color = cMu) }
                    }
                }
            }
            item {
                Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Panel(Modifier.weight(1f), { app.go(Rt.Audit) }) {
                        Text("${a.score}%", fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, color = if (a.score >= 80) cOk else if (a.score >= 50) SCOL[2] else cRd)
                        Text("فحص الأمان", fontWeight = FontWeight.Bold)
                        Text(if (a.bad.isEmpty()) "كل شيء سليم" else "تحتاج انتباه (${a.bad.size})", color = cMu, fontSize = 12.sp)
                    }
                    Panel(Modifier.weight(1f), { app.go(Rt.Gen) }) {
                        Icon(Icons.Default.Refresh, null, tint = cAc2, modifier = Modifier.size(32.dp))
                        Text("مولّد كلمات المرور", fontWeight = FontWeight.Bold)
                        Text("كلمات قوية بنقرة", color = cMu, fontSize = 12.sp)
                    }
                }
            }
            val fav = app.items.filter { it.fav }.take(5)
            if (fav.isNotEmpty()) { item { Text("المفضلة", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(vertical = 8.dp)) }
                items(fav) { ItemRow(it) { app.go(Rt.Detail(it.id)) } } }
            item { Text("أقسامي", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(vertical = 8.dp)) }
            items(CATS.entries.toList().chunked(2)) { row ->
                Row(Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { e ->
                        Panel(Modifier.weight(1f), { app.go(Rt.Cat(e.key)) }) {
                            Text(e.value, fontWeight = FontWeight.Bold)
                            Text("(${app.items.count { tyOf(it).cat == e.key }})", color = cMu)
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        Box(Modifier.padding(16.dp)) { Btn("＋ إضافة عنصر جديد") { app.go(Rt.Types) } }
    }
}

@Composable fun TypesScr(app: App) {
    var sel by remember { mutableStateOf<String?>(null) }
    Screen("إضافة عنصر جديد", { app.back() }) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            TYPES.forEach { t ->
                Panel(Modifier.padding(bottom = 10.dp).let { if (sel == t.id) it.border(2.dp, cAc2, RoundedCornerShape(16.dp)) else it }, { sel = t.id }) {
                    Text(t.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
        Box(Modifier.padding(16.dp)) { Btn("التالي", enabled = sel != null) { app.go(Rt.Form(sel!!, null)) } }
    }
}

@Composable fun PatternPad(seq: String, onChange: (String) -> Unit) {
    val cur = seq.split("-").filter { it.isNotEmpty() }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            for (r in 0..2) Row {
                for (c in 0..2) {
                    val n = (r * 3 + c + 1).toString(); val idx = cur.indexOf(n)
                    Box(Modifier.padding(10.dp).size(56.dp).clip(CircleShape).background(if (idx >= 0) cAc2 else cCard).border(1.dp, cBd, CircleShape)
                        .clickable { if (idx < 0) onChange((cur + n).joinToString("-")) }, contentAlignment = Alignment.Center) {
                        Text(if (idx >= 0) "${idx + 1}" else "•", fontWeight = FontWeight.Bold)
                    }
                }
            }
            TextButton({ onChange("") }) { Text("مسح النقش") }
        }
    }
}

@Composable fun FormScr(app: App, typeId: String, editId: String?) {
    val t = TYPES.first { it.id == typeId }
    val old = editId?.let { id -> app.items.firstOrNull { it.id == id } }
    val vals = remember { mutableStateMapOf<String, String>().apply {
        old?.f?.let { putAll(it) }
        if (old == null && typeId == "google") put("url", "https://accounts.google.com")
        if (typeId == "phonelock" && !containsKey("lt")) put("lt", LT_OPTS[0])
    } }
    var err by remember { mutableStateOf("") }
    fun validate(): String? {
        if (vals[t.fields[0].k].isNullOrBlank()) return "الحقل الأول مطلوب"
        if (typeId == "otp") { val k = b32(vals["secret"] ?: ""); if (k == null || k.size < 5) return "المفتاح غير صالح (Base32)" }
        if (typeId == "phonelock") {
            if (vals["lt"] == "نقش") { if ((vals["secret"] ?: "").split("-").filter { it.isNotEmpty() }.size < 4) return "ارسم نقشاً من 4 نقاط على الأقل" }
            else if (vals["secret"].isNullOrBlank()) return "أدخل كلمة سر القفل"
        }
        return null
    }
    Screen(if (old != null) "تعديل العنصر" else t.name, { app.back() }) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            t.fields.forEach { f ->
                val v = vals[f.k] ?: ""
                when {
                    f.k == "lt" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LT_OPTS.forEach { o -> FilterChip(selected = v == o, onClick = { vals["lt"] = o; vals["secret"] = "" }, label = { Text(o, fontSize = 12.sp) }) }
                    }
                    f.k == "secret" && typeId == "phonelock" && vals["lt"] == "نقش" -> PatternPad(v) { vals["secret"] = it }
                    f.kind == 'p' -> {
                        PField(f.label, v) { vals[f.k] = it }
                        if (f.k == "password") {
                            val l = strength(v)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                LinearProgressIndicator(progress = { l / 4f }, Modifier.weight(1f), color = SCOL[l], trackColor = cBd)
                                Text(SLAB[l], color = cMu, fontSize = 12.sp)
                                TextButton({ vals["password"] = genPw(18, true, true, true, true) }) { Text("توليد") }
                            }
                        }
                    }
                    f.kind == 'a' -> OutlinedTextField(v, { vals[f.k] = it }, Modifier.fillMaxWidth(), label = { Text(f.label) }, minLines = 4)
                    else -> OutlinedTextField(v, { vals[f.k] = it }, Modifier.fillMaxWidth(), label = { Text(f.label) }, singleLine = true)
                }
            }
            if (err.isNotEmpty()) Text(err, color = cRd)
        }
        Box(Modifier.padding(16.dp)) {
            Btn("حفظ") {
                val e = validate()
                if (e != null) { err = e } else {
                    val f = vals.toMap().filterValues { it.isNotBlank() }.toMutableMap()
                    if (typeId == "otp") f["secret"] = f["secret"]!!.filter { !it.isWhitespace() && it != '=' && it != '-' }.uppercase()
                    if (old != null) {
                        val changed = old.f["password"] != null && old.f["password"] != f["password"]
                        app.put(old.copy(f = f, pts = if (changed) System.currentTimeMillis() else old.pts)); app.back()
                    } else {
                        val it = Item(UUID.randomUUID().toString(), typeId, f); app.put(it); app.back(); app.go(Rt.Detail(it.id))
                    }
                }
            }
        }
    }
}

@Composable fun DetailScr(app: App, id: String) {
    val ctx = LocalContext.current
    val i = app.items.firstOrNull { it.id == id }
    if (i == null) { LaunchedEffect(Unit) { app.back() }; return }
    var confirm by remember { mutableStateOf(false) }
    val shown = remember { mutableStateMapOf<String, Boolean>() }
    val url = i.f["url"] ?: if (i.type == "google") "https://accounts.google.com" else null
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("حذف العنصر؟") },
        confirmButton = { TextButton({ app.remove(i.id); confirm = false; app.back() }) { Text("حذف", color = cRd) } },
        dismissButton = { TextButton({ confirm = false }) { Text("إلغاء") } })
    Screen("تفاصيل العنصر", { app.back() }, actions = {
        IconButton({ app.put(i.copy(fav = !i.fav)) }) { Icon(Icons.Default.Star, null, tint = if (i.fav) Color(0xFFFFC933) else cMu) }
        IconButton({ app.go(Rt.Form(i.type, i.id)) }) { Icon(Icons.Default.Edit, null) }
        IconButton({ confirm = true }) { Icon(Icons.Default.Delete, null, tint = cRd) }
    }) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(i, 72); Text(title(i), fontWeight = FontWeight.Bold, fontSize = 22.sp); Text(sub(i), color = cMu)
            }
            if (i.type == "otp") {
                var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
                LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
                val code = totp(i.f["secret"] ?: "") ?: "—"; val rem = 30 - (now / 1000) % 30
                Panel(onClick = { copy(ctx, code) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text("رمز التحقق", color = cMu, fontSize = 12.sp)
                            Text(code.chunked(3).joinToString(" "), fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp) }
                        Text("$rem", color = if (rem <= 5) cRd else cAc2, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    }
                }
            }
            tyOf(i).fields.filter { it.k != "name" && !i.f[it.k].isNullOrEmpty() }.forEach { f ->
                val v = i.f[f.k]!!; val hide = f.kind == 'p' && shown[f.k] != true
                Panel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(f.label, color = cMu, fontSize = 12.sp); SelectionContainer { Text(if (hide) "••••••••" else v) } }
                        if (f.kind == 'p') TextButton({ shown[f.k] = hide }) { Text(if (hide) "إظهار" else "إخفاء", fontSize = 12.sp) }
                        IconButton({ copy(ctx, v) }) { Icon(Icons.Default.Share, null, tint = cAc2) }
                    }
                }
            }
            Btn("نسخ الكل") { copy(ctx, tyOf(i).fields.filter { !i.f[it.k].isNullOrEmpty() }.joinToString("\n") { "${it.label}: ${i.f[it.k]}" }) }
            if (url != null) Btn("فتح الرابط", outline = true) {
                try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(if (url.startsWith("http")) url else "https://$url"))) } catch (e: Exception) { toast(ctx, "تعذّر فتح الرابط") }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable fun CatScr(app: App, c: String) {
    Screen(CATS[c] ?: "", { app.back() }) {
        val l = app.items.filter { tyOf(it).cat == c }
        LazyColumn(Modifier.padding(horizontal = 16.dp)) {
            if (l.isEmpty()) item { Text("لا توجد عناصر", color = cMu, modifier = Modifier.padding(16.dp)) }
            items(l) { ItemRow(it) { app.go(Rt.Detail(it.id)) } }
        }
    }
}

@Composable fun Search(app: App) {
    var q by remember { mutableStateOf("") }
    Screen("البحث", null) {
        OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), placeholder = { Text("ابحث عن أي عنصر...") },
            leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true)
        val l = app.items.filter { q.isBlank() || (title(it) + " " + sub(it)).contains(q.trim(), true) }
        LazyColumn(Modifier.padding(horizontal = 16.dp)) {
            if (l.isEmpty()) item { Text("لا توجد عناصر", color = cMu, modifier = Modifier.padding(16.dp)) }
            items(l) { ItemRow(it) { app.go(Rt.Detail(it.id)) } }
        }
    }
}

@Composable fun GenScr(app: App) {
    val ctx = LocalContext.current
    var len by remember { mutableStateOf(18f) }
    var up by remember { mutableStateOf(true) }; var lo by remember { mutableStateOf(true) }
    var di by remember { mutableStateOf(true) }; var sy by remember { mutableStateOf(true) }
    var n by remember { mutableStateOf(0) }
    val pw = remember(len, up, lo, di, sy, n) { genPw(len.toInt(), up, lo, di, sy) }
    val l = strength(pw)
    Screen("مولّد كلمات المرور", { app.back() }) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Panel { SelectionContainer { Text(pw, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) }
                LinearProgressIndicator(progress = { l / 4f }, Modifier.fillMaxWidth().padding(top = 10.dp), color = SCOL[l], trackColor = cBd) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Btn("نسخ", mod = Modifier.weight(1f)) { copy(ctx, pw) }
                Btn("توليد جديد", outline = true, mod = Modifier.weight(1f)) { n++ }
            }
            Text("الطول: ${len.toInt()}", color = cMu)
            Slider(len, { len = it }, valueRange = 8f..40f)
            listOf(Triple("أحرف كبيرة (A-Z)", up) { v: Boolean -> up = v }, Triple("أحرف صغيرة (a-z)", lo) { v: Boolean -> lo = v },
                Triple("أرقام (0-9)", di) { v: Boolean -> di = v }, Triple("رموز (!@#$)", sy) { v: Boolean -> sy = v }).forEach { (t, v, set) ->
                Panel { Row(verticalAlignment = Alignment.CenterVertically) { Text(t, Modifier.weight(1f)); Switch(v, { set(it) }) } }
            }
        }
    }
}

@Composable fun AuditScr(app: App) {
    val a = audit(app.items)
    Screen("فحص الأمان", { app.back() }) {
        LazyColumn(Modifier.padding(horizontal = 16.dp)) {
            item {
                Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${a.score}%", fontSize = 48.sp, fontWeight = FontWeight.ExtraBold, color = if (a.score >= 80) cOk else if (a.score >= 50) SCOL[2] else cRd)
                    Text("ضعيفة: ${a.w}   •   مكررة: ${a.d}   •   قديمة (أكثر من 6 أشهر): ${a.o}", color = cMu, fontSize = 13.sp, textAlign = TextAlign.Center)
                }
            }
            item { Text("تحتاج انتباه", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(vertical = 8.dp)) }
            if (a.bad.isEmpty()) item { Text("لا توجد مشاكل ✓", color = cOk) }
            items(a.bad) { (i, why) ->
                Panel(Modifier.padding(bottom = 10.dp), { app.go(Rt.Detail(i.id)) }) {
                    Text(title(i), fontWeight = FontWeight.Bold); Text(why.joinToString(" • "), color = SCOL[2], fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable fun Backup(app: App) {
    val ctx = LocalContext.current; val sc = rememberCoroutineScope()
    var out by remember { mutableStateOf("") }; var inp by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }; var msg by remember { mutableStateOf("") }
    Screen("النسخ الاحتياطي", null) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("احفظ نسخة احتياطية مشفرة", fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Text("النسخة مشفرة بكلمة مرورك الرئيسية الحالية، ويمكنك نقلها إلى جهاز آخر.", color = cMu, fontSize = 13.sp, textAlign = TextAlign.Center)
            Btn("إنشاء نسخة احتياطية") { out = app.backup() }
            if (out.isNotEmpty()) {
                OutlinedTextField(out, {}, Modifier.fillMaxWidth(), readOnly = true, minLines = 3, maxLines = 5)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Btn("نسخ النص", outline = true, mod = Modifier.weight(1f)) { copy(ctx, out) }
                    Btn("مشاركة", outline = true, mod = Modifier.weight(1f)) {
                        ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, out) }, "SYP"))
                    }
                }
            }
            Text("استعادة نسخة", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(top = 12.dp))
            OutlinedTextField(inp, { inp = it }, Modifier.fillMaxWidth(), label = { Text("الصق نص النسخة الاحتياطية") }, minLines = 3, maxLines = 5)
            PField("كلمة المرور الرئيسية وقت إنشاء النسخة", pw) { pw = it }
            Btn("استعادة", outline = true) {
                sc.launch {
                    val b = try { android.util.Base64.decode(inp.trim(), android.util.Base64.DEFAULT) } catch (e: Exception) { null }
                    if (b == null || b.size < 30) { msg = "نص النسخة الاحتياطية غير صالح"; return@launch }
                    withContext(Dispatchers.Default) { Crypto.derive(pw, b.copyOfRange(0, 16)) }
                    msg = if (app.restore(inp, pw)) "تمت الاستعادة" else "كلمة المرور غير صحيحة أو النسخة تالفة"
                }
            }
            if (msg.isNotEmpty()) Text(msg, color = if (msg == "تمت الاستعادة") cOk else cRd)
        }
    }
}

@Composable fun SettingsScr(app: App, act: FragmentActivity) {
    val ctx = LocalContext.current; val sc = rememberCoroutineScope()
    var dlg by remember { mutableStateOf("") }
    var np by remember { mutableStateOf("") }; var np2 by remember { mutableStateOf("") }; var err by remember { mutableStateOf("") }
    if (dlg == "lock") AlertDialog(onDismissRequest = { dlg = "" }, title = { Text("قفل التطبيق تلقائياً") }, confirmButton = {}, text = {
        Column { listOf(1 to "بعد دقيقة واحدة", 5 to "بعد 5 دقائق", 15 to "بعد 15 دقيقة", 30 to "بعد 30 دقيقة", 0 to "بدون قفل تلقائي").forEach { (m, l) ->
            Row(Modifier.fillMaxWidth().clickable { app.setLock(m); dlg = "" }, verticalAlignment = Alignment.CenterVertically) { RadioButton(app.lockMin == m, { app.setLock(m); dlg = "" }); Text(l) } } } })
    if (dlg == "pw") AlertDialog(onDismissRequest = { dlg = "" }, title = { Text("تغيير كلمة المرور الرئيسية") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { PField("كلمة المرور الجديدة", np) { np = it }; PField("أعد كتابتها", np2) { np2 = it }
            if (err.isNotEmpty()) Text(err, color = cRd); Text("سيتم تعطيل البصمة وعليك تفعيلها من جديد.", color = cMu, fontSize = 12.sp) } },
        confirmButton = { TextButton({
            if (np.length < 8) err = "كلمة المرور قصيرة (8 أحرف على الأقل)" else if (np != np2) err = "كلمتا المرور غير متطابقتين"
            else sc.launch { val s = Crypto.rand(16); val k = withContext(Dispatchers.Default) { Crypto.derive(np, s) }; app.changePw(s, k); dlg = ""; np = ""; np2 = ""; err = ""; toast(ctx, "تم تغيير كلمة المرور") }
        }) { Text("تغيير") } }, dismissButton = { TextButton({ dlg = "" }) { Text("إلغاء") } })
    if (dlg == "wipe") AlertDialog(onDismissRequest = { dlg = "" }, title = { Text("مسح كل البيانات نهائياً؟") },
        confirmButton = { TextButton({ app.wipe() }) { Text("مسح", color = cRd) } }, dismissButton = { TextButton({ dlg = "" }) { Text("إلغاء") } })
    Screen("الإعدادات", null) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LanguageThemeSettings(app)
            Panel(onClick = { dlg = "lock" }) { Text("قفل التطبيق تلقائياً", fontWeight = FontWeight.Bold)
                Text(if (app.lockMin == 0) "بدون قفل تلقائي" else "بعد ${app.lockMin} دقيقة من عدم الاستخدام", color = cMu, fontSize = 13.sp) }
            Panel { Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("المصادقة البيومترية", fontWeight = FontWeight.Bold); Text("البصمة أو الوجه", color = cMu, fontSize = 13.sp) }
                Switch(app.bioOn, { on ->
                    if (!on) { app.prefs.edit().remove("bio").apply(); app.bioOn = false }
                    else if (!Bio.available(ctx)) toast(ctx, "لا توجد بصمة مسجّلة على الجهاز")
                    else Bio.enable(act, app) { ok -> if (!ok) toast(ctx, "تعذّر تفعيل البصمة") }
                }) } }
            Panel { Text("تشفير البيانات", fontWeight = FontWeight.Bold); Text("AES-256-GCM + PBKDF2-SHA256 (250,000) • منع لقطات الشاشة • مسح الحافظة بعد 30 ثانية", color = cMu, fontSize = 13.sp) }
            Panel(onClick = { dlg = "pw" }) { Text("تغيير كلمة المرور الرئيسية", fontWeight = FontWeight.Bold) }
            Btn("قفل الآن", outline = true) { app.lock() }
            OutlinedButton({ dlg = "wipe" }, Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) { Text("مسح كل البيانات", color = cRd) }
        }
    }
}
