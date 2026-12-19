package com.syp.passwordvault

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF050A1B)
private val Panel = Color(0xFF151E38)
private val Blue = Color(0xFF087DFF)
private val Purple = Color(0xFF813BFF)
private val Cyan = Color(0xFF00C7FF)
private val White = Color(0xFFF5F7FF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SypApp() }
    }
}

@Composable
private fun SypApp() {
    var page by remember { mutableStateOf("home") }
    MaterialTheme(colorScheme = darkColorScheme(
        background = Night, surface = Panel, primary = Blue,
        secondary = Purple, onBackground = White, onSurface = White
    )) {
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF07152D), Night, Color(0xFF09051D)))
        )) {
            when (page) {
                "home" -> HomeScreen(
                    onAdd = { page = "add" },
                    onSearch = { page = "search" },
                    onBackup = { page = "backup" },
                    onSettings = { page = "settings" },
                    onDetail = { page = "detail" }
                )
                "add" -> SimplePage("إضافة عنصر جديد", listOf("حساب Google", "حساب آخر", "كلمة مرور", "رقم الهاتف", "ملاحظة سرية", "بطاقة بنكية", "أخرى")) { page = "home" }
                "search" -> SimplePage("البحث", listOf("Google   example@gmail.com", "Discord   discord.com", "Steam   steamcommunity.com", "YouTube   youtube.com")) { page = "home" }
                "backup" -> BackupScreen { page = "home" }
                "settings" -> SimplePage("الإعدادات", listOf("قفل التطبيق تلقائياً", "المصادقة البيومترية", "تشفير البيانات", "النسخ الاحتياطي المشفر", "تغيير كلمة المرور الرئيسية", "المظهر", "اللغة")) { page = "home" }
                else -> SimplePage("تفاصيل العنصر", listOf("Google", "example@gmail.com", "كلمة المرور", "رابط الدخول", "نسخ الكل", "فتح الرابط")) { page = "home" }
            }
        }
    }
}

@Composable
private fun Brand(modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.Shield, null, tint = Cyan, modifier = Modifier.size(54.dp))
        Text("SAVE YOUR", color = White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Text("PASSWORD", color = White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Text("━  SYP  ━", color = Color(0xFF398BFF), fontSize = 28.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun HomeScreen(
    onAdd: () -> Unit, onSearch: () -> Unit, onBackup: () -> Unit,
    onSettings: () -> Unit, onDetail: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 20.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, null, tint = White) }
            Icon(Icons.Default.WorkspacePremium, null, tint = Color(0xFFFFC83D))
        }
        Brand(Modifier.fillMaxWidth().padding(top = 4.dp))
        Spacer(Modifier.height(18.dp))
        Surface(color = Color(0xFF123B5C), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF36E98A), modifier = Modifier.size(42.dp))
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("خزنتك آمنة", color = White, fontWeight = FontWeight.Bold)
                    Text("كل بياناتك محفوظة محلياً", color = White.copy(alpha = .8f), fontSize = 12.sp)
                }
            }
        }
        Text("أقسامك", color = White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CategoryCard("حسابات الألعاب", "2", Icons.Default.SportsEsports, Modifier.weight(1f), onDetail)
            CategoryCard("الحسابات", "3", Icons.Default.Language, Modifier.weight(1f), onDetail)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) {
            CategoryCard("كلمات المرور", "4", Icons.Default.Key, Modifier.weight(1f), onDetail)
            CategoryCard("ملاحظات سرية", "1", Icons.Default.Description, Modifier.weight(1f), onDetail)
        }
        Spacer(Modifier.height(14.dp))
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(28.dp)) {
            Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text("إضافة عنصر جديد")
        }
        Spacer(Modifier.weight(1f))
        NavigationBar(containerColor = Color(0xFF0B1228)) {
            NavigationBarItem(selected = true, onClick = {}, icon = { Icon(Icons.Default.Home, null) }, label = { Text("الرئيسية") })
            NavigationBarItem(selected = false, onClick = onSearch, icon = { Icon(Icons.Default.Search, null) }, label = { Text("بحث") })
            NavigationBarItem(selected = false, onClick = onBackup, icon = { Icon(Icons.Default.CloudUpload, null) }, label = { Text("النسخ الاحتياطي") })
            NavigationBarItem(selected = false, onClick = onSettings, icon = { Icon(Icons.Default.MoreHoriz, null) }, label = { Text("المزيد") })
        }
    }
}

@Composable
private fun CategoryCard(title: String, count: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Panel, shape = RoundedCornerShape(20.dp), modifier = modifier.height(94.dp)) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, null, tint = Color(0xFF6AAEFF), modifier = Modifier.size(28.dp))
            Text(title, color = White, fontSize = 12.sp)
            Text("($count)", color = White.copy(alpha = .7f), fontSize = 11.sp)
        }
    }
}

@Composable
private fun SimplePage(title: String, rows: List<String>, back: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = back) { Icon(Icons.Default.ArrowBack, null, tint = White) }
            Text(title, color = White, fontWeight = FontWeight.Bold)
        }
        rows.forEach { item ->
            Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Text(item, color = White, modifier = Modifier.padding(17.dp))
            }
        }
    }
}

@Composable
private fun BackupScreen(back: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Default.CloudUpload, null, tint = Blue, modifier = Modifier.size(100.dp))
        Text("النسخ الاحتياطي", color = White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text("احفظ نسخة احتياطية مشفرة من بياناتك", color = White, modifier = Modifier.padding(16.dp))
        Button(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("إنشاء نسخة احتياطية") }
        OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("استعادة نسخة احتياطية") }
        TextButton(onClick = back) { Text("رجوع") }
    }
}
