package ir.modemdoctor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.launch

private val Background = Color(0xFF0B1220)
private val Panel = Color(0xFF172338)
private val Accent = Color(0xFF20C6B7)
private val Muted = Color(0xFF9BAAC0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Accent,
                    background = Background,
                    surface = Panel
                )
            ) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl
                ) {
                    ModemDoctorScreen()
                }
            }
        }
    }
}

@Composable
fun ModemDoctorScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()

    var username by remember {
        mutableStateOf(SecureStore.username(context).ifBlank { "admin" })
    }
    var password by remember {
        mutableStateOf(SecureStore.password(context))
    }
    var connected by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var message by remember {
        mutableStateOf("نام کاربری و رمز مودم را وارد کنید.")
    }

    var metrics by remember { mutableStateOf(DslMetrics()) }
    var suggestions by remember { mutableStateOf(emptyList<String>()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text(
                "MODEM DOCTOR",
                color = Accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "دستیار هوشمند مودم",
                color = Color.White,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "D-Link DSL-2700U",
                color = Muted,
                fontSize = 14.sp
            )
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(18.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("وضعیت اتصال", color = Muted)
                    Text(
                        if (connected) "متصل به مودم" else "قطع / بررسی‌نشده",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    if (connected) "●" else "○",
                    color = if (connected) Accent else Color.Gray,
                    fontSize = 28.sp
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "اتصال به مودم",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = "http://192.168.1.1",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("آدرس مودم") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("نام کاربری مودم") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("رمز عبور مودم") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation()
                )

                Button(
                    onClick = {
                        if (!loading) {
                            loading = true
                            connected = false
                            message = "در حال ارتباط با مودم…"

                            scope.launch {
                                try {
                                    val result = RouterRepository.connect(
                                        username.trim(),
                                        password
                                    )

                                    connected = result.success
                                    message = result.message

                                    if (result.success) {
                                        SecureStore.save(
                                            context,
                                            username.trim(),
                                            password
                                        )

                                        metrics = Diagnostics.parse(
                                            result.infoHtml
                                        )

                                        suggestions =
                                            Diagnostics.suggestions(metrics)
                                    } else {
                                        suggestions = emptyList()
                                    }
                                } catch (e: Exception) {
                                    connected = false
                                    message =
                                        "خطای برنامه: ${e.localizedMessage ?: "نامشخص"}"
                                } finally {
                                    loading = false
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    enabled = !loading
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("اتصال و بررسی مودم")
                    }
                }

                Text(
                    message,
                    color = if (connected) Accent else Muted,
                    fontSize = 13.sp
                )
            }
        }

        Text(
            "وضعیت خط DSL",
            color = Color.White,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("دانلود", metrics.download, "kbps", Modifier.weight(1f))
            MetricCard("آپلود", metrics.upload, "kbps", Modifier.weight(1f))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("SNR دانلود", metrics.snrDown, "dB", Modifier.weight(1f))
            MetricCard("SNR آپلود", metrics.snrUp, "dB", Modifier.weight(1f))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard(
                "تضعیف دانلود",
                metrics.attenuationDown,
                "dB",
                Modifier.weight(1f)
            )
            MetricCard(
                "تضعیف آپلود",
                metrics.attenuationUp,
                "dB",
                Modifier.weight(1f)
            )
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "عیب‌یابی و پیشنهادها",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                if (suggestions.isEmpty()) {
                    Text(
                        "پس از اتصال موفق، پیشنهادها بر اساس اطلاعات مودم نمایش داده می‌شوند.",
                        color = Muted,
                        fontSize = 14.sp
                    )
                } else {
                    suggestions.forEach {
                        Text("• $it", color = Muted, fontSize = 14.sp)
                    }
                }
            }
        }

        Text(
            "حالت امن: برنامه فقط اطلاعات را می‌خواند و هیچ تنظیمی را تغییر نمی‌دهد.",
            color = Accent,
            fontSize = 12.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, color = Muted, fontSize = 12.sp)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    value,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(5.dp))
                Text(unit, color = Muted, fontSize = 11.sp)
            }
        }
    }
}
Column(
            Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, color = Muted, fontSize = 11.sp)
            Text(
                value,
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
            Text(unit, color = Muted, fontSize = 10.sp)
        }
    }
}
