package com.syp.passwordvault

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Background = Color(0xFF030817)
private val SurfaceBlue = Color(0xFF141E39)
private val SurfaceDeep = Color(0xFF0B142B)
private val Ink = Color(0xFFF4F6FF)
private val Muted = Color(0xFFABB6D0)
private val ElectricBlue = Color(0xFF087FFF)
private val NeonCyan = Color(0xFF12C9FF)
private val NeonPurple = Color(0xFF8A42FF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(3, 8, 23)
        window.navigationBarColor = android.graphics.Color.rgb(3, 8, 23)
        setContent { SypApp() }
    }
}

@Composable
private fun SypApp() {
    var page by remember { mutableStateOf("home") }
    MaterialTheme(colorScheme = darkColorScheme(
        background = Background, surface = SurfaceBlue, primary = ElectricBlue,
        secondary = NeonPurple, onBackground = Ink, onSurface = Ink
    )) {
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF07152D), Background, Color(0xFF08051B)))
        )) {
            when (page) {
                "home" -> HomeScreen(
                    onAdd = { page = "add" }, onSearch = { page = "search" },
                    onBackup = { page = "backup" }, onSettings = { page = "settings" },
                    onDetail = { page = "detail" }
                )
                "add" -> AddScreen { page = "home" }
                "search" -> SearchScreen(onBack = { page = "home" }, onDetail = { page = "detail" })
                "backup" -> BackupScreen { page = "home" }
                "settings" -> SettingsScreen { page = "home" }
                else -> DetailScreen { page = "home" }
            }
        }
    }
}

@Composable
private fun SypLogo(size: Int = 72) {
    Box(Modifier.size(size.dp), contentAlignment = Alignment.Center) {
        Icon(Icons.Default.Shield, null, tint = NeonCyan, modifier = Modifier.size((size * .92f).dp))
        Icon(Icons.Default.Lock, null, tint = Ink, modifier = Modifier.size((size * .38f).dp))
    }
}

@Composable
private fun BrandBlock(compact: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        SypLogo(if (compact) 54 else 76)
        Text("SAVE YOUR", color = Ink, fontSize = if (compact) 19.sp else 24.sp, fontWeight = FontWeight.Black, lineHeight = 25.sp)
        Text("PASSWORD", color = Ink, fontSize = if (compact) 19.sp else 24.sp, fontWeight = FontWeight.Black, lineHeight = 25.sp)
        Text("━  SYP  ━", color = NeonCyan, fontSize = if (compact) 24.sp else 30.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun GradientButton(label: String, icon: ImageVector? = null, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
        contentPadding = PaddingValues(1.dp)
    ) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp))
            .background(Brush.horizontalGradient(listOf(NeonPurple, ElectricBlue))),
            contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) { Icon(icon, null); Spacer(Modifier.width(8.dp)) }
                Text(label, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun Header(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = Ink) }
        Spacer(Modifier.width(8.dp))
        Text(title, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HomeScreen(
    onAdd: () -> Unit, onSearch: () -> Unit, onBackup: () -> Unit,
    onSettings: () -> Unit, onDetail: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, null, tint = Ink) }
            Icon(Icons.Default.WorkspacePremium, null, tint = Color(0xFFFFC84A), modifier = Modifier.padding(12.dp))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            BrandBlock(compact = true)
            Spacer(Modifier.height(18.dp))
            Surface(
                color = Color.Transparent, shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF087CA8), RoundedCornerShape(22.dp))
            ) {
                Row(Modifier.background(Brush.linearGradient(listOf(Color(0xFF123E62), Color(0xFF101C3A))))
                    .padding(horizontal = 18.dp, vertical = 17.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(Color(0xFF123F50)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF42E9A0), modifier = Modifier.size(39.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("خزنتك آمنة", color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text("كل بياناتك محفوظة محلياً", color = Muted, fontSize = 12.sp)
                    }
                }
            }
            Text("أقسامك", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 17.dp, bottom = 9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CategoryCard("حسابات الألعاب", "2", Icons.Default.SportsEsports, Modifier.weight(1f), onDetail)
                CategoryCard("الحسابات", "3", Icons.Default.Language, Modifier.weight(1f), onDetail)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) {
                CategoryCard("كلمات المرور", "4", Icons.Default.Key, Modifier.weight(1f), onDetail)
                CategoryCard("ملاحظات سرية", "1", Icons.Default.Description, Modifier.weight(1f), onDetail)
            }
            Spacer(Modifier.height(15.dp))
            GradientButton("إضافة عنصر جديد", Icons.Default.Add, onAdd)
        }
        NavigationBar(containerColor = Color(0xFF080F23), contentColor = Muted) {
            NavigationBarItem(selected = true, onClick = {}, icon = { Icon(Icons.Default.Home, null) }, label = { Text("الرئيسية", fontSize = 10.sp) })
            NavigationBarItem(selected = false, onClick = onSearch, icon = { Icon(Icons.Default.Search, null) }, label = { Text("بحث", fontSize = 10.sp) })
            NavigationBarItem(selected = false, onClick = onBackup, icon = { Icon(Icons.Default.CloudUpload, null) }, label = { Text("النسخ الاحتياطي", fontSize = 9.sp) })
            NavigationBarItem(selected = false, onClick = onSettings, icon = { Icon(Icons.Default.MoreHoriz, null) }, label = { Text("المزيد", fontSize = 10.sp) })
        }
    }
}

@Composable
private fun CategoryCard(title: String, count: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, color = SurfaceBlue, shape = RoundedCornerShape(20.dp),
        modifier = modifier.height(100.dp).border(1.dp, Color(0xFF202B4B), RoundedCornerShape(20.dp))) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, null, tint = Color(0xFF55AFFF), modifier = Modifier.size(31.dp))
            Spacer(Modifier.height(4.dp))
            Text(title, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text("($count)", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun AddScreen(back: () -> Unit) {
    val items = listOf(
        Triple("حساب Google", Icons.Default.Language, Color(0xFF4285F4)),
        Triple("حساب آخر", Icons.Default.Email, Color(0xFFB7C7E8)),
        Triple("كلمة مرور", Icons.Default.Key, Color(0xFFFFC34D)),
        Triple("رقم الهاتف", Icons.Default.Phone, Color(0xFF56B8FF)),
        Triple("ملاحظة سرية", Icons.Default.Description, Color(0xFF9BBEFF)),
        Triple("بطاقة بنكية", Icons.Default.CreditCard, Color(0xFF7BB7FF)),
        Triple("أخرى", Icons.Default.MoreHoriz, Color(0xFF55C8FF))
    )
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Header("إضافة عنصر جديد", back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(18.dp))
            items.forEach { (name, icon, tint) ->
                Surface(color = SurfaceBlue, shape = RoundedCornerShape(17.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(Modifier.padding(horizontal = 15.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ChevronLeft, null, tint = Muted)
                        Spacer(Modifier.weight(1f))
                        Text(name, color = Ink, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(14.dp))
                        Icon(icon, null, tint = tint, modifier = Modifier.size(25.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        GradientButton("التالي", Icons.Default.ArrowForward) { }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun SearchScreen(onBack: () -> Unit, onDetail: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Header("البحث", onBack)
        Surface(color = SurfaceBlue, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Search, null, tint = Ink)
                Spacer(Modifier.width(10.dp))
                Text("ابحث عن أي عنصر...", color = Muted)
            }
        }
        listOf("Google" to "example@gmail.com", "Discord" to "discord.com", "Steam" to "steamcommunity.com", "YouTube" to "youtube.com").forEach { (name, detail) ->
            Surface(onClick = onDetail, color = SurfaceBlue, shape = RoundedCornerShape(17.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Language, null, tint = NeonCyan, modifier = Modifier.size(31.dp))
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, color = Ink, fontWeight = FontWeight.Bold)
                        Text(detail, color = Muted, fontSize = 12.sp)
                    }
                    Icon(Icons.Default.ChevronRight, null, tint = Muted)
                }
            }
        }
    }
}

@Composable
private fun DetailScreen(back: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Header("تفاصيل العنصر", back)
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(34.dp))
            Text("G", color = Color(0xFF4285F4), fontSize = 62.sp, fontWeight = FontWeight.Black)
            Text("Google", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("example@gmail.com", color = Muted)
            Spacer(Modifier.height(24.dp))
            DetailRow("كلمة المرور", "••••••••", Icons.Default.Key)
            DetailRow("رابط الدخول", "https://google.com", Icons.Default.Link)
            Spacer(Modifier.height(20.dp))
            GradientButton("نسخ الكل", Icons.Default.ContentCopy) { }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(25.dp)) {
                Icon(Icons.Default.OpenInNew, null); Spacer(Modifier.width(8.dp)); Text("فتح الرابط")
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, icon: ImageVector) {
    Surface(color = SurfaceBlue, shape = RoundedCornerShape(17.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = NeonCyan)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(label, color = Muted, fontSize = 11.sp)
                Text(value, color = Ink, fontSize = 14.sp)
            }
            Icon(Icons.Default.ContentCopy, null, tint = Muted)
        }
    }
}

@Composable
private fun SettingsScreen(back: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Header("الإعدادات", back)
        val rows = listOf(
            Triple("قفل التطبيق تلقائياً", "بعد 1 دقيقة من عدم الاستخدام", Icons.Default.AccessTime),
            Triple("المصادقة البيومترية", "البصمة أو الوجه", Icons.Default.Fingerprint),
            Triple("تشفير البيانات", "محمي بأقوى التشفير", Icons.Default.Lock),
            Triple("النسخ الاحتياطي المشفر", "احفظ نسخة من بياناتك", Icons.Default.CloudUpload),
            Triple("تغيير كلمة المرور الرئيسية", "", Icons.Default.Shield),
            Triple("المظهر", "داكن", Icons.Default.DarkMode),
            Triple("اللغة", "العربية", Icons.Default.Language)
        )
        Column(Modifier.verticalScroll(rememberScrollState())) {
            rows.forEach { (title, subtitle, icon) ->
                Surface(color = SurfaceBlue, shape = RoundedCornerShape(15.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Row(Modifier.padding(horizontal = 13.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ChevronLeft, null, tint = Muted)
                        Spacer(Modifier.weight(1f))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(title, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            if (subtitle.isNotEmpty()) Text(subtitle, color = Muted, fontSize = 10.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Icon(icon, null, tint = NeonCyan, modifier = Modifier.size(25.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupScreen(back: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Header("النسخ الاحتياطي", back)
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.size(160.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.CloudUpload, null, tint = ElectricBlue, modifier = Modifier.size(125.dp))
                Icon(Icons.Default.Shield, null, tint = NeonCyan, modifier = Modifier.size(48.dp).offset(x = 42.dp, y = 43.dp))
            }
            Text("احفظ نسخة احتياطية مشفرة", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text("يمكنك حفظ نسخة من بياناتك على جهازك أو نقلها إلى هاتف آخر.",
                color = Muted, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp))
            Spacer(Modifier.height(15.dp))
            GradientButton("إنشاء نسخة احتياطية", Icons.Default.Download) { }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(28.dp)) {
                Icon(Icons.Default.Upload, null); Spacer(Modifier.width(8.dp)); Text("استعادة نسخة احتياطية")
            }
            Spacer(Modifier.height(18.dp))
            Surface(color = SurfaceBlue, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Text("البيانات محفوظة محلياً ولا يتم إرسالها إلى أي خادم.",
                    color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp))
            }
        }
    }
}
