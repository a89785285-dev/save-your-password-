package com.syp.passwordvault

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.fragment.app.FragmentActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.UUID

private val Bg = Color(0xFF030817)
private val Panel = Color(0xFF121D39)
private val Blue = Color(0xFF168BFF)
private val Purple = Color(0xFF8747F5)
private val White = Color(0xFFF4F6FF)
private val Muted = Color(0xFFABB6D0)

class MainActivity : FragmentActivity() {
    fun authenticateVault(store: VaultStore, enroll: Boolean, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (BiometricManager.from(this).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            != BiometricManager.BIOMETRIC_SUCCESS) {
            onError("لا تتوفر بصمة قوية مسجلة على هذا الجهاز.")
            return
        }
        try {
            val cipher = if (enroll) store.prepareBiometricEnrollment() else store.prepareBiometricUnlock()
            val prompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        try {
                            val authenticatedCipher = result.cryptoObject?.cipher ?: error("تعذر تأكيد المصادقة")
                            if (enroll) store.completeBiometricEnrollment(authenticatedCipher)
                            else store.completeBiometricUnlock(authenticatedCipher)
                            onSuccess()
                        } catch (e: Exception) { onError(e.message ?: "تعذرت المصادقة بالبصمة.") }
                    }
                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        onError(errString.toString())
                    }
                })
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle(if (enroll) "تفعيل فتح SYP بالبصمة" else "فتح خزنة SYP")
                .setSubtitle("استخدم بصمة الجهاز لحماية مفتاح الخزنة")
                .setNegativeButtonText("إلغاء")
                .build()
            prompt.authenticate(info, BiometricPrompt.CryptoObject(cipher))
        } catch (e: Exception) { onError(e.message ?: "تعذر تشغيل المصادقة بالبصمة.") }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(3, 8, 23)
        window.navigationBarColor = android.graphics.Color.rgb(3, 8, 23)
        setContent { SypApp(this) }
    }
}

@Composable
private fun SypApp(context: Context) {
    val store = remember { VaultStore(context) }
    var unlocked by remember { mutableStateOf(false) }
    var setup by remember { mutableStateOf(!store.isConfigured()) }
    var page by remember { mutableStateOf("home") }
    var message by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf(emptyList<VaultEntry>()) }
    var selected by remember { mutableStateOf<VaultEntry?>(null) }
    var editing by remember { mutableStateOf<VaultEntry?>(null) }
    var restorePassword by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("") }
    val activity = context as? MainActivity
    val settingsPrefs = remember { context.getSharedPreferences("syp_settings", Context.MODE_PRIVATE) }
    var autoLockMinutes by remember { mutableIntStateOf(settingsPrefs.getInt("auto_lock_minutes", 1)) }
    val biometricEnabled = store.isBiometricEnabled()

    DisposableEffect(activity, unlocked, autoLockMinutes) {
        if (activity == null || !unlocked) return@DisposableEffect onDispose { }
        val handler = Handler(Looper.getMainLooper())
        val lockTask = Runnable {
            store.lock()
            unlocked = false
            page = "home"
            message = "تم قفل الخزنة تلقائياً بعد مغادرة التطبيق."
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && autoLockMinutes > 0)
                handler.postDelayed(lockTask, autoLockMinutes * 60_000L)
            if (event == Lifecycle.Event.ON_START) handler.removeCallbacks(lockTask)
        }
        activity.lifecycle.addObserver(observer)
        onDispose {
            handler.removeCallbacks(lockTask)
            activity.lifecycle.removeObserver(observer)
        }
    }

    BackHandler(enabled = true) {
        if (unlocked && page != "home") {
            page = "home"
            selected = null
            editing = null
        }
        // Keep the app open on the home and vault-lock screens.
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) try {
            context.contentResolver.openOutputStream(uri)?.use { it.write(store.exportBackup()) }
            message = "تم إنشاء النسخة الاحتياطية المشفرة."
        } catch (e: Exception) { message = "تعذر إنشاء النسخة: ${e.message}" }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) try {
            context.contentResolver.openInputStream(uri)?.use { store.importBackup(it.readBytes(), restorePassword.toCharArray()) }
            restorePassword = ""
            entries = store.entries()
            message = "تمت استعادة النسخة الاحتياطية."
        } catch (e: Exception) { message = "تعذرت الاستعادة: ${e.message}" }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = Blue, secondary = Purple,
        onBackground = White, onSurface = White
    )) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF07152D), Bg, Color(0xFF08051B))))) {
            BackgroundWaves()
            if (!unlocked) {
                LockScreen(setup, message, biometricEnabled, onBiometric = {
                    activity?.authenticateVault(store, false, {
                        unlocked = true; entries = store.entries(); message = ""
                    }, { message = it })
                }, onSubmit = { password ->
                    try {
                        if (setup) {
                            store.createMasterPassword(password)
                            setup = false
                            unlocked = true
                            entries = store.entries()
                            message = "تم إنشاء خزنتك المشفرة."
                        } else if (store.unlock(password)) {
                            unlocked = true
                            entries = store.entries()
                            message = ""
                        } else message = "كلمة المرور غير صحيحة."
                    } catch (e: Exception) { message = e.message ?: "حدث خطأ." }
                })
            } else {
                when (page) {
                    "home" -> HomePage(entries, onAdd = { page = "types" },
                        onSearch = { categoryFilter = ""; page = "search" }, onCategory = { category ->
                            categoryFilter = category
                            page = "search"
                        }, onBackup = { page = "backup" }, onSettings = { page = "settings" },
                        onLock = { store.lock(); unlocked = false })
                    "types" -> AddTypePage(onBack = { page = "home" }, onChoose = { category ->
                        editing = VaultEntry(UUID.randomUUID().toString(), "", "", "", "", "", category)
                        page = "edit"
                    })
                    "search" -> SearchPage(entries, categoryFilter, onBack = { categoryFilter = ""; page = "home" }, onOpen = { selected = it; page = "detail" })
                    "edit" -> EntryEditor(editing, onBack = { page = "home" }, onSave = { entry ->
                        entries = if (entries.any { it.id == entry.id }) entries.map { if (it.id == entry.id) entry else it } else entries + entry
                        store.saveEntries(entries)
                        page = "home"
                        message = "تم حفظ العنصر داخل الخزنة المشفرة."
                    })
                    "detail" -> selected?.let { entry -> DetailPage(entry, onBack = { page = "home" },
                        onEdit = { editing = entry; page = "edit" },
                        onDelete = {
                            entries = entries.filterNot { it.id == entry.id }
                            store.saveEntries(entries); page = "home"; message = "تم حذف العنصر."
                        }, context = context) }
                    "backup" -> BackupPage(onBack = { page = "home" },
                        onExport = { exportLauncher.launch("SYP-backup.json") },
                        onImport = { password -> restorePassword = password; importLauncher.launch(arrayOf("application/json", "text/*")) })
                    "settings" -> SettingsPage(onBack = { page = "home" }, onBackup = { page = "backup" }, onLock = { store.lock(); unlocked = false },
                        onChangePassword = { password ->
                            try { store.changeMasterPassword(password); message = "تم تغيير كلمة المرور وإعادة تشفير الخزنة. أعد تفعيل البصمة." }
                            catch (e: Exception) { message = e.message ?: "تعذر تغيير كلمة المرور." }
                        }, biometricEnabled = store.isBiometricEnabled(),
                        autoLockMinutes = autoLockMinutes,
                        onAutoLockChange = { minutes ->
                            autoLockMinutes = minutes
                            settingsPrefs.edit().putInt("auto_lock_minutes", minutes).apply()
                            message = if (minutes == 0) "تم إيقاف القفل التلقائي." else "تم ضبط القفل التلقائي بعد $minutes دقيقة."
                        },
                        onBiometricToggle = {
                            if (store.isBiometricEnabled()) {
                                store.disableBiometric()
                                message = "تم إيقاف فتح الخزنة بالبصمة."
                            } else activity?.authenticateVault(store, true, {
                                message = "تم تفعيل فتح الخزنة بالبصمة."
                            }, { message = it })
                        })
                }
                if (message.isNotBlank()) {
                    SnackbarHost(remember { SnackbarHostState() }, Modifier.align(Alignment.BottomCenter))
                    Text(message, color = White, modifier = Modifier.align(Alignment.BottomCenter)
                        .padding(12.dp).background(Panel, RoundedCornerShape(12.dp)).padding(12.dp))
                }
            }
        }
    }
}

@Composable
private fun LogoMark(size: androidx.compose.ui.unit.Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val shield = Path().apply {
            moveTo(w * .5f, h * .04f)
            lineTo(w * .91f, h * .22f)
            lineTo(w * .86f, h * .61f)
            quadraticTo(w * .81f, h * .82f, w * .5f, h * .96f)
            quadraticTo(w * .19f, h * .82f, w * .14f, h * .61f)
            lineTo(w * .09f, h * .22f)
            close()
        }
        drawPath(shield, Brush.linearGradient(listOf(Color(0xFF16D7FF), Color(0xFF176BFF), Color(0xFF9B42FF))))
        drawPath(shield, Color(0xFF83DFFF), style = Stroke(width = w * .035f))
        drawArc(Color(0xFFEAF7FF), 180f, 180f, false,
            topLeft = Offset(w * .34f, h * .34f), size = Size(w * .32f, h * .31f),
            style = Stroke(width = w * .055f))
        drawRoundRect(Color(0xFFEAF7FF), topLeft = Offset(w * .30f, h * .49f),
            size = Size(w * .40f, h * .28f), cornerRadius = CornerRadius(w * .055f))
        drawCircle(Color(0xFF31558C), radius = w * .035f, center = Offset(w * .5f, h * .59f))
        drawRoundRect(Color(0xFF31558C), topLeft = Offset(w * .482f, h * .60f),
            size = Size(w * .036f, h * .085f), cornerRadius = CornerRadius(w * .018f))
    }
}

@Composable
private fun BackgroundWaves() {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val upper = Path().apply {
            moveTo(0f, 0f); lineTo(w * .38f, 0f)
            cubicTo(w * .28f, h * .12f, w * .18f, h * .15f, 0f, h * .22f); close()
        }
        drawPath(upper, Brush.linearGradient(listOf(Color(0xFF123B78).copy(alpha = .42f), Color.Transparent)))
        val lower = Path().apply {
            moveTo(0f, h * .78f)
            cubicTo(w * .26f, h * .69f, w * .44f, h * .88f, w * .73f, h * .78f)
            cubicTo(w * .86f, h * .74f, w * .93f, h * .80f, w, h * .88f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(lower, Brush.linearGradient(listOf(Color(0xFF6824C8).copy(alpha = .20f), Color(0xFF087DDC).copy(alpha = .18f))))
    }
}

@Composable
private fun LockScreen(setup: Boolean, message: String, biometricEnabled: Boolean, onBiometric: () -> Unit, onSubmit: (CharArray) -> Unit) {
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var validationMessage by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        LogoMark(112.dp)
        Spacer(Modifier.height(12.dp))
        Text("SAVE YOUR PASSWORD", color = White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Text("━━━━  SYP  ━━━━", color = Color(0xFF3C8DFF), fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
        Text(if (setup) "أنشئ كلمة المرور الرئيسية" else "افتح خزنتك بأمان", color = Muted)
        Text("Your Digital Safe. Your Secrets. Your Control.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(28.dp))
        Field("كلمة المرور الرئيسية", password, { password = it }, secret = true)
        if (setup) Field("تأكيد كلمة المرور", confirm, { confirm = it }, secret = true)
        if (message.isNotBlank()) Text(message, color = Color(0xFFFF9A9A), modifier = Modifier.padding(8.dp))
        if (validationMessage.isNotBlank()) Text(validationMessage, color = Color(0xFFFF9A9A), modifier = Modifier.padding(8.dp))
        Spacer(Modifier.height(12.dp))
        if (!setup && biometricEnabled) {
            OutlinedButton(onClick = onBiometric, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(24.dp)) { Text("◉  فتح بالبصمة") }
            Spacer(Modifier.height(8.dp))
        }
        ActionButton(if (setup) "إنشاء الخزنة" else "فتح الخزنة") {
            if (setup && password.length < 10) {
                validationMessage = "كلمة المرور يجب أن تتكون من 10 أحرف على الأقل."
                return@ActionButton
            }
            if (setup && password != confirm) {
                validationMessage = "كلمتا المرور غير متطابقتين. تأكد من كتابة الكلمة نفسها في الحقلين."
                return@ActionButton
            }
            validationMessage = ""
            onSubmit(password.toCharArray())
        }
        if (setup) Text("استخدم 10 أحرف على الأقل. لا يمكن استعادة الخزنة إذا نسيت كلمة المرور وفقدت النسخة الاحتياطية.",
            color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 18.dp))
    }
}

@Composable
private fun HomePage(entries: List<VaultEntry>, onAdd: () -> Unit, onSearch: () -> Unit,
                     onCategory: (String) -> Unit, onBackup: () -> Unit,
                     onSettings: () -> Unit, onLock: () -> Unit) {
    val categories = listOf("🎮" to "حسابات الألعاب", "🌐" to "الحسابات",
        "🔑" to "كلمات المرور", "🗒" to "ملاحظات سرية",
        "💳" to "بطاقات بنكية", "📱" to "أرقام الهواتف",
        "🔐" to "رموز قفل الأجهزة")
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("⚙", color = White, fontSize = 25.sp, modifier = Modifier.clickable { onSettings() })
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                LogoMark(52.dp)
                Text("SAVE YOUR PASSWORD", color = White, fontWeight = FontWeight.Black, fontSize = 17.sp)
                Text("━━━━  SYP  ━━━━", color = Color(0xFF398FFF), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
            Text("♛", color = Color(0xFFFFC83D), fontSize = 23.sp, modifier = Modifier.clickable { onLock() })
        }
        Spacer(Modifier.height(14.dp))
        Surface(color = Color(0xFF10375A), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("✓", color = Color(0xFF48E88A), fontSize = 34.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("خزنتك آمنة", color = White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("بياناتك مشفرة ومحفوظة على هذا الجهاز", color = White, fontSize = 12.sp)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("أقسامك", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            categories.take(2).forEach { (icon, name) ->
                VaultCategoryTile(icon, name, entries.count { it.category == name }, Modifier.weight(1f)) { onCategory(name) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            categories.drop(2).take(2).forEach { (icon, name) ->
                VaultCategoryTile(icon, name, entries.count { it.category == name }, Modifier.weight(1f)) { onCategory(name) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            categories.drop(4).forEach { (icon, name) ->
                VaultCategoryTile(icon, name, entries.count { it.category == name }, Modifier.weight(1f)) { onCategory(name) }
            }
            Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        ActionButton("＋  إضافة عنصر جديد", onAdd)
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth().background(Color(0xFF081329), RoundedCornerShape(18.dp)).padding(vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Text("⌂\nالرئيسية", color = Color(0xFF35BFFF), fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text("⌕\nبحث", color = Muted, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.clickable { onSearch() })
            Text("☁\nالنسخ الاحتياطي", color = Muted, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.clickable { onBackup() })
            Text("⚙\nالمزيد", color = Muted, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.clickable { onSettings() })
        }
    }
}

@Composable
private fun VaultCategoryTile(icon: String, title: String, count: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(modifier = modifier.clickable { onClick() }, color = Panel, shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(vertical = 17.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(icon, fontSize = 29.sp)
            Text(title, color = White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text("($count)", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun AddTypePage(onBack: () -> Unit, onChoose: (String) -> Unit) {
    val types = listOf("حساب Google" to "الحسابات", "حساب آخر" to "الحسابات",
        "حساب لعبة" to "حسابات الألعاب", "كلمة مرور" to "كلمات المرور",
        "رقم الهاتف" to "أرقام الهواتف", "ملاحظة سرية" to "ملاحظات سرية",
        "بطاقة بنكية" to "بطاقات بنكية", "رمز قفل الهاتف" to "رموز قفل الأجهزة",
        "أخرى" to "أخرى")
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        PageHeader("إضافة عنصر جديد", onBack)
        Spacer(Modifier.height(18.dp))
        types.forEach { (label, category) ->
            Surface(color = Panel, shape = RoundedCornerShape(17.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onChoose(category) }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, color = White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text("‹", color = Muted, fontSize = 25.sp)
                }
            }
        }
    }
}

@Composable
private fun SearchPage(entries: List<VaultEntry>, categoryFilter: String, onBack: () -> Unit, onOpen: (VaultEntry) -> Unit) {
    var query by remember { mutableStateOf("") }
    val filtered = entries.filter {
        (categoryFilter.isBlank() || it.category == categoryFilter) &&
            (it.title + it.username + it.url + it.category + it.notes + it.cardHolder +
                it.cardNumber + it.phoneNumber + it.deviceLockType).contains(query, true)
    }
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        PageHeader("البحث", onBack)
        OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            placeholder = { Text("ابحث عن أي عنصر...") }, leadingIcon = { Text("⌕", fontSize = 22.sp) },
            singleLine = true, shape = RoundedCornerShape(18.dp))
        LazyColumn(Modifier.weight(1f).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { item ->
                Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().clickable { onOpen(item) }) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.title, color = White, fontWeight = FontWeight.Bold)
                            Text(item.username.ifBlank { item.category }, color = Muted, fontSize = 12.sp)
                        }
                        Text("›", color = Muted, fontSize = 24.sp)
                    }
                }
            }
        }
        if (filtered.isEmpty()) Text("لا توجد نتائج مطابقة", color = Muted)
    }
}

@Composable
private fun EntryEditor(existing: VaultEntry?, onBack: () -> Unit, onSave: (VaultEntry) -> Unit) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var username by remember { mutableStateOf(existing?.username ?: "") }
    var password by remember { mutableStateOf(existing?.password ?: "") }
    var url by remember { mutableStateOf(existing?.url ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "عام") }
    var cardHolder by remember { mutableStateOf(existing?.cardHolder ?: "") }
    var cardNumber by remember { mutableStateOf(existing?.cardNumber ?: "") }
    var cardExpiry by remember { mutableStateOf(existing?.cardExpiry ?: "") }
    var cardSecurityCode by remember { mutableStateOf(existing?.cardSecurityCode ?: "") }
    var deviceLockType by remember { mutableStateOf(existing?.deviceLockType ?: "PIN") }
    var deviceLockValue by remember { mutableStateOf(existing?.deviceLockValue ?: "") }
    var phoneNumber by remember { mutableStateOf(existing?.phoneNumber ?: "") }
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        PageHeader(if (existing == null) "إضافة عنصر" else "تعديل العنصر", onBack)
        Column(Modifier.weight(1f).padding(top = 12.dp).verticalScroll(androidx.compose.foundation.rememberScrollState())) {
            Field("اسم الحساب أو العنصر *", title, { title = it })
            Field("اسم المستخدم أو البريد", username, { username = it })
            Field("كلمة المرور", password, { password = it }, secret = true)
            Field("رابط الموقع", url, { url = it })
            Field("التصنيف", category, { category = it })
            if (category == "بطاقات بنكية") {
                Text("بيانات البطاقة", color = Color(0xFF22C8FF), fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 10.dp))
                Field("اسم حامل البطاقة", cardHolder, { cardHolder = it })
                Field("رقم البطاقة", cardNumber, { cardNumber = it }, secret = true)
                Field("تاريخ الانتهاء (MM/YY)", cardExpiry, { cardExpiry = it })
                Field("رمز الأمان", cardSecurityCode, { cardSecurityCode = it }, secret = true)
            }
            if (category == "أرقام الهواتف") {
                Text("بيانات رقم الهاتف", color = Color(0xFF22C8FF), fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 10.dp))
                Field("رقم الهاتف", phoneNumber, { phoneNumber = it })
            }
            if (category == "رموز قفل الأجهزة") {
                Text("بيانات رمز قفل الجهاز", color = Color(0xFF22C8FF), fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 10.dp))
                var lockMenu by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { lockMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("نوع الرمز: $deviceLockType")
                    }
                    DropdownMenu(expanded = lockMenu, onDismissRequest = { lockMenu = false }) {
                        listOf("PIN", "Pattern", "Password").forEach { option ->
                            DropdownMenuItem(text = { Text(option) }, onClick = {
                                deviceLockType = option
                                lockMenu = false
                            })
                        }
                    }
                }
                Field("رمز القفل أو وصفه", deviceLockValue, { deviceLockValue = it }, secret = true)
            }
            Field("ملاحظات", notes, { notes = it })
        }
        ActionButton("حفظ مشفر") {
            if (title.isNotBlank()) onSave(VaultEntry(existing?.id ?: UUID.randomUUID().toString(),
                title.trim(), username, password, url, notes, category,
                cardHolder, cardNumber, cardExpiry, cardSecurityCode,
                deviceLockType, deviceLockValue, phoneNumber))
        }
    }
}

@Composable
private fun DetailPage(entry: VaultEntry, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit, context: Context) {
    var showPassword by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        PageHeader("تفاصيل العنصر", onBack)
        Spacer(Modifier.height(20.dp))
        Text(entry.title, color = White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(entry.category, color = Color(0xFF22C8FF))
        Spacer(Modifier.height(18.dp))
        DetailValue("اسم المستخدم", entry.username, context)
        DetailValue("كلمة المرور", if (showPassword) entry.password else "••••••••••", context)
        TextButton(onClick = { showPassword = !showPassword }) { Text(if (showPassword) "إخفاء كلمة المرور" else "إظهار كلمة المرور") }
        DetailValue("رابط الموقع", entry.url, context)
        if (entry.url.isNotBlank()) {
            OutlinedButton(onClick = {
                try {
                    val address = if (entry.url.startsWith("http://") || entry.url.startsWith("https://")) entry.url else "https://" + entry.url
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(address)))
                } catch (_: Exception) { }
            }, modifier = Modifier.fillMaxWidth()) { Text("فتح الرابط") }
        }
        if (entry.category == "بطاقات بنكية") {
            DetailValue("اسم حامل البطاقة", entry.cardHolder, context)
            DetailValue("رقم البطاقة", entry.cardNumber, context)
            DetailValue("تاريخ الانتهاء", entry.cardExpiry, context)
            DetailValue("رمز الأمان", if (showPassword) entry.cardSecurityCode else "••••", context)
        }
        if (entry.category == "أرقام الهواتف") DetailValue("رقم الهاتف", entry.phoneNumber, context)
        if (entry.category == "رموز قفل الأجهزة") {
            DetailValue("نوع رمز القفل", entry.deviceLockType, context)
            DetailValue("رمز القفل", if (showPassword) entry.deviceLockValue else "••••", context)
        }
        DetailValue("ملاحظات", entry.notes, context)
        Spacer(Modifier.weight(1f))
        ActionButton("نسخ الكل") {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val all = "العنصر: ${entry.title}\nاسم المستخدم: ${entry.username}\nكلمة المرور: ${entry.password}\nالرابط: ${entry.url}\nحامل البطاقة: ${entry.cardHolder}\nرقم البطاقة: ${entry.cardNumber}\nانتهاء البطاقة: ${entry.cardExpiry}\nرقم الهاتف: ${entry.phoneNumber}\nنوع قفل الجهاز: ${entry.deviceLockType}\nرمز قفل الجهاز: ${entry.deviceLockValue}\nملاحظات: ${entry.notes}"
            clipboard.setPrimaryClip(ClipData.newPlainText("SYP", all))
        }
        Spacer(Modifier.height(8.dp))
        ActionButton("تعديل", onEdit)
        TextButton(onClick = onDelete, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("حذف العنصر", color = Color(0xFFFF7B89)) }
    }
}

@Composable
private fun DetailValue(label: String, value: String, context: Context) {
    Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
        Text(label, color = Muted, fontSize = 12.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value.ifBlank { "—" }, color = White, modifier = Modifier.weight(1f))
            TextButton(onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
            }) { Text("نسخ") }
        }
        HorizontalDivider(color = Color(0xFF283453))
    }
}

@Composable
private fun BackupPage(onBack: () -> Unit, onExport: () -> Unit, onImport: (String) -> Unit) {
    var restorePassword by remember { mutableStateOf("") }
    var showRestore by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        PageHeader("النسخ الاحتياطي", onBack)
        Spacer(Modifier.height(22.dp))
        Text("نسخة احتياطية مشفرة", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("يتم تصدير ملف مشفر يمكنك نقله إلى جهاز آخر. احتفظ به في مكان آمن.", color = Muted, modifier = Modifier.padding(vertical = 12.dp))
        ActionButton("إنشاء نسخة احتياطية", onExport)
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = { showRestore = true }, modifier = Modifier.fillMaxWidth()) { Text("استعادة نسخة احتياطية") }
        if (showRestore) {
            AlertDialog(onDismissRequest = { showRestore = false; restorePassword = "" },
                title = { Text("كلمة مرور النسخة") },
                text = { Field("كلمة المرور الرئيسية للنسخة", restorePassword, { restorePassword = it }, secret = true) },
                confirmButton = { TextButton(onClick = { if (restorePassword.isNotEmpty()) { onImport(restorePassword); showRestore = false; restorePassword = "" } }) { Text("اختيار الملف") } },
                dismissButton = { TextButton(onClick = { showRestore = false; restorePassword = "" }) { Text("إلغاء") } })
        }
        Spacer(Modifier.height(20.dp))
        Text("لا ترفع ملف النسخة الاحتياطية إلى مكان عام، ولا تشارك كلمة المرور الرئيسية مع أي شخص.", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun SettingsPage(onBack: () -> Unit, onBackup: () -> Unit, onLock: () -> Unit,
                         onChangePassword: (CharArray) -> Unit = {}, biometricEnabled: Boolean,
                         autoLockMinutes: Int, onAutoLockChange: (Int) -> Unit,
                         onBiometricToggle: () -> Unit) {
    var showPasswordDialog by remember { mutableStateOf(false) }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        PageHeader("الإعدادات", onBack)
        Spacer(Modifier.height(16.dp))
        Text("الحماية", color = White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
        SettingsInfoRow("تشفير البيانات", "AES-GCM وتشفير محلي", "🔒")
        SettingsRow("النسخ الاحتياطي المشفر", "إنشاء نسخة أو استعادتها", "☁", onBackup)
        SettingsRow("تغيير كلمة المرور الرئيسية", "إعادة تشفير الخزنة بكلمة جديدة", "🛡", { showPasswordDialog = true })
        SettingsRow("فتح بالبصمة", if (biometricEnabled) "مفعّل على هذا الجهاز" else "تفعيل باستخدام بصمة الجهاز", "◉", onBiometricToggle)
        var showAutoLockOptions by remember { mutableStateOf(false) }
        SettingsRow("القفل التلقائي",
            if (autoLockMinutes == 0) "متوقف" else "بعد $autoLockMinutes دقيقة من مغادرة التطبيق",
            "⏱", { showAutoLockOptions = true })
        if (showAutoLockOptions) {
            AlertDialog(onDismissRequest = { showAutoLockOptions = false },
                title = { Text("مدة القفل التلقائي") },
                text = {
                    Column {
                        listOf(1, 5, 10, 0).forEach { minutes ->
                            Row(Modifier.fillMaxWidth().clickable {
                                onAutoLockChange(minutes)
                                showAutoLockOptions = false
                            }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = autoLockMinutes == minutes, onClick = {
                                    onAutoLockChange(minutes)
                                    showAutoLockOptions = false
                                })
                                Spacer(Modifier.width(8.dp))
                                Text(if (minutes == 0) "إيقاف القفل التلقائي" else "$minutes دقيقة")
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showAutoLockOptions = false }) { Text("إغلاق") } })
        }
        SettingsRow("قفل الخزنة الآن", "قفل يدوي فوري", "🔐", onLock)
        Spacer(Modifier.height(14.dp))
        Text("معلومات التطبيق", color = White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
        SettingsInfoRow("المظهر الحالي", "داكن", "🌙")
        SettingsInfoRow("لغة الواجهة", "العربية", "🌐")
        Text("يمكنك فتح الخزنة بكلمة المرور الرئيسية دائماً، أو بالبصمة عند تفعيلها على جهازك.",
            color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp))
        if (result.isNotBlank()) Text(result, color = Color(0xFFFFA3A3), modifier = Modifier.padding(top = 8.dp))
    }
    if (showPasswordDialog) {
        AlertDialog(onDismissRequest = { showPasswordDialog = false; newPassword = ""; confirmPassword = "" },
            title = { Text("تغيير كلمة المرور الرئيسية") },
            text = { Column {
                Field("كلمة المرور الجديدة (10 أحرف على الأقل)", newPassword, { newPassword = it }, secret = true)
                Field("تأكيد كلمة المرور الجديدة", confirmPassword, { confirmPassword = it }, secret = true)
            } },
            confirmButton = { TextButton(onClick = {
                if (newPassword.length < 10) result = "كلمة المرور يجب أن تكون 10 أحرف على الأقل."
                else if (newPassword != confirmPassword) result = "كلمتا المرور غير متطابقتين."
                else { onChangePassword(newPassword.toCharArray()); showPasswordDialog = false; newPassword = ""; confirmPassword = "" }
            }) { Text("تغيير") } },
            dismissButton = { TextButton(onClick = { showPasswordDialog = false; newPassword = ""; confirmPassword = "" }) { Text("إلغاء") } })
    }
}

@Composable
private fun SettingsRow(title: String, subtitle: String, icon: String, onClick: () -> Unit) {
    Surface(color = Panel, shape = RoundedCornerShape(15.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onClick() }) {
        Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 23.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = White, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Muted, fontSize = 11.sp)
            }
            Text("‹", color = Muted, fontSize = 23.sp)
        }
    }
}

@Composable
private fun SettingsInfoRow(title: String, subtitle: String, icon: String) {
    Surface(color = Panel, shape = RoundedCornerShape(15.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 23.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = White, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Muted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun PageHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("‹", color = White, fontSize = 32.sp, modifier = Modifier.clickable { onBack() }.padding(end = 12.dp))
        Text(title, color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Field(label: String, value: String, onValue: (String) -> Unit, secret: Boolean = false) {
    OutlinedTextField(value = value, onValueChange = onValue, label = { Text(label) },
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), singleLine = !label.contains("ملاحظات"),
        shape = RoundedCornerShape(15.dp), visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = if (secret) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = White, unfocusedTextColor = White,
            focusedBorderColor = Blue, unfocusedBorderColor = Color(0xFF354363),
            focusedLabelColor = Color(0xFF22C8FF), unfocusedLabelColor = Muted,
            cursorColor = Blue
        ))
}

@Composable
private fun ActionButton(label: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(28.dp), colors = ButtonDefaults.buttonColors(containerColor = Blue),
        contentPadding = PaddingValues(1.dp)) {
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Purple, Blue)), RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center) { Text(label, color = White, fontWeight = FontWeight.Bold) }
    }
}
