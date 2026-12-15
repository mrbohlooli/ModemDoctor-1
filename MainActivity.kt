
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

private val Background = Color(0xFF0B1220)
private val Panel = Color(0xFF172338)
private val Accent = Color(0xFF20C6B7)
private val Muted = Color(0xFF9BAAC0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Accent,
                background = Background,
                surface = Panel
            )) {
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var username by remember {
        mutableStateOf(SecureStore.username(context).ifBlank { "admin" })
    }
    var password by remember {
        mutableStateOf("")
    }
    var status by remember {
        mutableStateOf("برای شروع به Wi-Fi مودم متصل شو.")
    }
    var connected by remember {
        mutableStateOf(false)
    }
    var loading by remember {
        mutableStateOf(false)
    }
    var metrics by remember {
        mutableStateOf(DslMetrics())
    }
    var suggestions by remember {
        mutableStateOf(listOf("پس از اتصال، عیب‌یابی انجام می‌شود."))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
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
        Text("D-Link DSL-2700U", color = Muted)

        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.padding(17.dp)) {
                Text("وضعیت اتصال", color = Muted)
                Text(
                    if (connected) "متصل به مودم" else "متصل نشده",
                    color = if (connected) Accent else Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(status, color = Muted, fontSize = 13.sp)
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                Modifier.padding(17.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Text(
                    "ورود به مودم",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = "http://192.168.1.1",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("آدرس مودم") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("نام کاربری") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("رمز عبور") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        if (loading) return@Button

                        loading = true
                        status = "در حال ارتباط با مودم..."

                        scope.launch {
                            try {
                                val result = RouterRepository.connect(
                                    username.trim(),
                                    password
                                )

                                connected = result.success
                                status = result.message

                                if (result.success) {
                                    SecureStore.save(
                                        context,
                                        username.trim(),
                                        password
                                    )

                                    metrics = Diagnostics.parse(
                                        result.infoHtml
                                    )
                                    suggestions = Diagnostics.suggestions(
                                        metrics
                                    )

                                    password = ""

                                    val request =
                                        PeriodicWorkRequestBuilder<MonitorWorker>(
                                            15, TimeUnit.MINUTES
                                        ).build()

                                    WorkManager.getInstance(context)
                                        .enqueueUniquePeriodicWork(
                                            "modem_doctor_monitor",
                                            ExistingPeriodicWorkPolicy.KEEP,
                                            request
                                        )
                                }
                            } catch (e: Exception) {
                                connected = false
                                status = "خطا: ${e.localizedMessage ?: "نامشخص"}"
                            } finally {
                                loading = false
                            }
                        }
                    },
                    enabled = !loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(if (loading) "در حال بررسی..." else "اتصال و بررسی مودم")
                }

                Text(
                    "رمز فقط پس از اتصال موفق، به‌صورت محلی ذخیره می‌شود.",
                    color = Muted,
                    fontSize = 11.sp
                )
            }
        }

        Text(
            "اطلاعات خط DSL",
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
            MetricCard("تضعیف دانلود", metrics.attenuationDown, "dB", Modifier.weight(1f))
            MetricCard("تضعیف آپلود", metrics.attenuationUp, "dB", Modifier.weight(1f))
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                Modifier.padding(17.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    "عیب‌یابی و پیشنهادها",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                suggestions.forEach {
                    Text("• $it", color = Muted, fontSize = 13.sp)
                }
            }
        }

        Text(
            "حالت امن: هیچ تنظیمی بدون اجازه شما تغییر نمی‌کند.",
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
        shape = RoundedCornerShape(16.dp)
    ) {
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
