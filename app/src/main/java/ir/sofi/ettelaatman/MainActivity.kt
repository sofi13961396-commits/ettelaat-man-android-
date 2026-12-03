package ir.sofi.ettelaatman

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val Ink = Color(0xFF17243A)
private val Gold = Color(0xFFC49A55)
private val Canvas = Color(0xFFF5F3EF)
private val Muted = Color(0xFF737B88)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { EttelaatManTheme { HomeScreen() } }
    }
}

@Composable
private fun EttelaatManTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = androidx.compose.material3.lightColorScheme(
            primary = Ink,
            secondary = Gold,
            background = Canvas,
            surface = Color.White,
            onPrimary = Color.White,
            onBackground = Ink,
            onSurface = Ink
        ),
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen() {
    val context = LocalContext.current
    var selected by remember { mutableStateOf("خانه") }
    var dialog by remember { mutableStateOf<String?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            containerColor = Canvas,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("اطلاعات من", fontWeight = FontWeight.Bold, color = Ink)
                            Text(
                                "همه‌کاره؛ دفتر مدیریت زندگی و اطلاعات شخصی",
                                style = MaterialTheme.typography.labelSmall,
                                color = Muted
                            )
                        }
                    },
                    actions = {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFF0E8DA),
                            modifier = Modifier.padding(end = 16.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Shield,
                                contentDescription = "امنیت",
                                tint = Gold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Canvas)
                )
            },
            bottomBar = {
                Surface(color = Color.White, shadowElevation = 8.dp) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("خانه", "مدارک", "حساب‌ها", "یادآورها").forEach { item ->
                            Text(
                                item,
                                color = if (selected == item) Gold else Muted,
                                fontWeight = if (selected == item) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.clickable {
                                    selected = item
                                    if (item == "مدارک") context.startActivity(Intent(context, DocumentsActivity::class.java))\n                                    else if (item != "خانه") dialog = item
                                }.padding(8.dp)
                            )
                        }
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Ink),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(20.dp)) {
                            Text(
                                "مدیریت هوشمند زندگی",
                                color = Color.White.copy(alpha = .8f),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "همه چیز، مرتب و\nدر دسترس شما",
                                color = Color.White,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = Gold,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    "حریم خصوصی، اولویت ماست",
                                    color = Color.White.copy(alpha = .85f),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                        }
                    }
                }
                item {
                    SectionHeader("مدارک من", "مرتب‌سازی و نگهداری اسناد")
                    FeatureCard(
                        "بایگانی مدارک و تصاویر",
                        "کارت ملی، شناسنامه، تحصیلی، کاری و پوشه‌های دلخواه",
                        Icons.Rounded.Archive,
                        onClick = { context.startActivity(Intent(context, DocumentsActivity::class.java)) }
                    )
                }
                item {
                    SectionHeader("مدیریت مالی", "حساب‌های شخصی و نسیه")
                    FeatureCard(
                        "حساب‌ها و دریافتنی‌ها",
                        "ثبت اشخاص، بدهی، پرداخت، مانده و موعد تسویه",
                        Icons.Rounded.AccountBalanceWallet,
                        onClick = { dialog = "حساب‌ها" }
                    )
                }
                item {
                    SectionHeader("برنامه‌ریزی", "چیزی را فراموش نکنید")
                    FeatureCard(
                        "یادآورها",
                        "اقساط، بیمه، چک، دکتر و کارهای مهم",
                        Icons.Rounded.NotificationsActive,
                        onClick = { dialog = "یادآورها" }
                    )
                }
                item {
                    FeatureCard(
                        "مدیریت رمزهای عبور",
                        "قابلیت ویژه نسخه پولی؛ هنوز در این نسخه فعال نیست",
                        Icons.Rounded.Lock,
                        onClick = { dialog = "رمزهای عبور" }
                    )
                }
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF0E8DA)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = Color(0xFF9A654D),
                                modifier = Modifier.size(30.dp)
                            )
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text("مهربانی و همراهی", fontWeight = FontWeight.Bold, color = Ink)
                                Text(
                                    "بخش حمایت و برنامه‌های خیرخواهانه",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Muted
                                )
                            }
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = Gold)
                        }
                    }
                }
                item {
                    Text(
                        "نسخه آغازین ۰.۱.۰  •  سازنده: حسین صوفی",
                        color = Muted,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    )
                }
            }
        }

        if (dialog != null) {
            AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text(dialog ?: "") },
                text = {
                    Text("این بخش در نسخه‌های بعدی تکمیل می‌شود. در حال حاضر اطلاعاتی ذخیره نمی‌شود.")
                },
                confirmButton = {
                    TextButton(onClick = { dialog = null }) { Text("متوجه شدم") }
                }
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(Modifier.padding(top = 4.dp, bottom = 2.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Ink)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Muted)
    }
}

@Composable
private fun FeatureCard(
    title: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFF2EBDD)) {
                Icon(icon, contentDescription = null, tint = Gold, modifier = Modifier.padding(12.dp).size(25.dp))
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold, color = Ink)
                Spacer(Modifier.height(4.dp))
                Text(description, style = MaterialTheme.typography.bodySmall, color = Muted)
            }
            Icon(Icons.Rounded.Add, contentDescription = "باز کردن $title", tint = Gold)
        }
    }
}
