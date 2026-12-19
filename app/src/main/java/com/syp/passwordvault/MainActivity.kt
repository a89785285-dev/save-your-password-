package com.syp.passwordvault

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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

class MainActivity : ComponentActivity() {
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
            if (!unlocked) {
                LockScreen(setup, message, onSubmit = { password ->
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
                    "home" -> HomePage(entries, onAdd = { editing = null; page = "edit" },
                        onOpen = { selected = it; page = "detail" },
                        onBackup = { page = "backup" }, onSettings = { page = "settings" },
                        onLock = { store.lock(); unlocked = false })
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
                    "settings" -> SettingsPage(onBack = { page = "home" }, onLock = { store.lock(); unlocked = false })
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
private fun LockScreen(setup: Boolean, message: String, onSubmit: (CharArray) -> Unit) {
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Text("⬡", color = Color(0xFF16CFFF), fontSize = 68.sp, fontWeight = FontWeight.Black)
        Text("SAVE YOUR PASSWORD", color = White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Text(if (setup) "أنشئ كلمة المرور الرئيسية" else "أدخل كلمة المرور الرئيسية", color = Muted)
        Spacer(Modifier.height(28.dp))
        Field("كلمة المرور الرئيسية", password, { password = it }, secret = true)
        if (setup) Field("تأكيد كلمة المرور", confirm, { confirm = it }, secret = true)
        if (message.isNotBlank()) Text(message, color = Color(0xFFFF9A9A), modifier = Modifier.padding(8.dp))
        Spacer(Modifier.height(12.dp))
        ActionButton(if (setup) "إنشاء الخزنة" else "فتح الخزنة") {
            if (setup && password != confirm) return@ActionButton
            onSubmit(password.toCharArray())
            password = ""; confirm = ""
        }
        if (setup) Text("استخدم 10 أحرف على الأقل. لا يمكن استعادة الخزنة إذا نسيت كلمة المرور وفقدت النسخة الاحتياطية.",
            color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 18.dp))
    }
}

@Composable
private fun HomePage(entries: List<VaultEntry>, onAdd: () -> Unit, onOpen: (VaultEntry) -> Unit,
                     onBackup: () -> Unit, onSettings: () -> Unit, onLock: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val filtered = entries.filter { (it.title + it.username + it.url + it.category).contains(query, true) }
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column { Text("SAVE YOUR", color = White, fontWeight = FontWeight.Black, fontSize = 18.sp); Text("PASSWORD", color = Color(0xFF22C8FF), fontWeight = FontWeight.Black, fontSize = 18.sp) }
            Row { TextButton(onClick = onSettings) { Text("الإعدادات") }; TextButton(onClick = onLock) { Text("قفل") } }
        }
        Spacer(Modifier.height(20.dp))
        Text("خزنتك المشفرة", color = White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text("${entries.size} عناصر محفوظة على هذا الجهاز", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(16.dp))
        Field("ابحث في الخزنة...", query, { query = it })
        Spacer(Modifier.height(12.dp))
        ActionButton("＋  إضافة عنصر جديد", onAdd)
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBackup) { Text("النسخ الاحتياطي") }
            Text("لا توجد مزامنة سحابية", color = Muted, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterVertically))
        }
        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (entries.isEmpty()) "خزنتك فارغة. أضف أول عنصر." else "لا توجد نتائج.", color = Muted)
            }
        } else LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items(filtered, key = { it.id }) { item ->
                Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().clickable { onOpen(item) }) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("◆", color = Color(0xFF21BFFF), fontSize = 23.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.title, color = White, fontWeight = FontWeight.Bold)
                            Text(item.username.ifBlank { item.category }, color = Muted, fontSize = 12.sp)
                        }
                        Text("›", color = Muted, fontSize = 25.sp)
                    }
                }
            }
        }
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
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        PageHeader(if (existing == null) "إضافة عنصر" else "تعديل العنصر", onBack)
        Column(Modifier.weight(1f).padding(top = 12.dp).verticalScroll(androidx.compose.foundation.rememberScrollState())) {
            Field("اسم الحساب أو العنصر *", title, { title = it })
            Field("اسم المستخدم أو البريد", username, { username = it })
            Field("كلمة المرور", password, { password = it }, secret = true)
            Field("رابط الموقع", url, { url = it })
            Field("التصنيف", category, { category = it })
            Field("ملاحظات", notes, { notes = it })
        }
        ActionButton("حفظ مشفر") {
            if (title.isNotBlank()) onSave(VaultEntry(existing?.id ?: UUID.randomUUID().toString(),
                title.trim(), username, password, url, notes, category))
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
        DetailValue("ملاحظات", entry.notes, context)
        Spacer(Modifier.weight(1f))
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
private fun SettingsPage(onBack: () -> Unit, onLock: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        PageHeader("الإعدادات", onBack)
        Spacer(Modifier.height(16.dp))
        Text("الحماية", color = White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
        Text("الخزنة تستخدم تشفير AES-GCM مع اشتقاق مفتاح من كلمة المرور الرئيسية. كلمة المرور الرئيسية لا تُحفظ كنص.", color = Muted, modifier = Modifier.padding(vertical = 12.dp))
        Text("قفل الخزنة عند الانتهاء من استخدامها. المصادقة بالبصمة وإعدادات القفل التلقائي ستضاف بعد اختبارها على أجهزة Android المختلفة.", color = Muted)
        Spacer(Modifier.weight(1f))
        ActionButton("قفل الخزنة الآن", onLock)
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
