package com.wesam.blacknotch

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

private val Bg = Color(0xFF090B10)
private val Panel = Color(0xFF151922)
private val Accent = Color(0xFFB5F36B)

class MainActivity : ComponentActivity() {
    private val refreshHandler = Handler(Looper.getMainLooper())
    private var refreshRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Accent,
                    onPrimary = Color(0xFF15200C),
                    background = Bg,
                    surface = Panel,
                    onSurface = Color(0xFFF0F1F5)
                )
            ) { AppScreen() }
        }
    }

    private fun startOverlay() {
        if (!Settings.canDrawOverlays(this)) return
        val intent = Intent(this, NotchOverlayService::class.java)
        try { ContextCompat.startForegroundService(this, intent) }
        catch (_: Exception) { Prefs.setEnabled(this, false) }
    }

    private fun stopOverlay() {
        stopService(Intent(this, NotchOverlayService::class.java))
        Prefs.setEnabled(this, false)
        Prefs.setVisible(this, true)
    }

    private fun refreshOverlay() {
        if (!Prefs.enabled(this) || !Settings.canDrawOverlays(this)) return
        refreshRunnable?.let(refreshHandler::removeCallbacks)
        refreshRunnable = Runnable {
            try { startService(Intent(this, NotchOverlayService::class.java).setAction(NotchOverlayService.ACTION_REFRESH)) }
            catch (_: Exception) { startOverlay() }
        }
        refreshRunnable?.let { refreshHandler.postDelayed(it, 75L) }
    }

    private fun openBatterySettings() {
        try { startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
        catch (_: Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) }
    }

    @Composable private fun AppScreen() {
        var page by remember { mutableStateOf(false) }
        var enabled by remember { mutableStateOf(Prefs.enabled(this) && Settings.canDrawOverlays(this)) }
        var autoStart by remember { mutableStateOf(Prefs.autoStart(this)) }
        var permission by remember { mutableStateOf(Settings.canDrawOverlays(this)) }
        var pendingEnable by remember { mutableStateOf(false) }
        val lifecycleOwner = LocalLifecycleOwner.current

        BackHandler(page) { page = false }
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    val allowed = Settings.canDrawOverlays(this@MainActivity)
                    permission = allowed
                    autoStart = Prefs.autoStart(this@MainActivity)
                    if (!allowed) {
                        enabled = false
                        pendingEnable = false
                        if (Prefs.enabled(this@MainActivity)) stopOverlay()
                    } else if (pendingEnable) {
                        pendingEnable = false
                        Prefs.setEnabled(this@MainActivity, true)
                        enabled = true
                        startOverlay()
                    } else {
                        enabled = Prefs.enabled(this@MainActivity)
                        if (enabled) startOverlay()
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        Surface(Modifier.fillMaxSize(), color = Bg) {
            AnimatedContent(targetState = page, label = "screen") { customize ->
                if (customize) CustomizeScreen(onBack = { page = false }, onRefresh = { refreshOverlay() })
                else HomeScreen(
                    enabled = enabled,
                    permission = permission,
                    autoStart = autoStart,
                    onToggle = { value ->
                        permission = Settings.canDrawOverlays(this@MainActivity)
                        if (value && !permission) {
                            pendingEnable = true
                            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                        } else if (value) {
                            Prefs.setEnabled(this@MainActivity, true)
                            Prefs.setVisible(this@MainActivity, true)
                            enabled = true
                            startOverlay()
                        } else {
                            pendingEnable = false
                            stopOverlay()
                            enabled = false
                        }
                    },
                    onPermission = { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) },
                    onCustomize = { page = true },
                    onAutoStart = { autoStart = it; Prefs.setAutoStart(this@MainActivity, it) },
                    onBatterySettings = { openBatterySettings() },
                    onRefresh = { refreshOverlay() }
                )
            }
        }
    }

    @Composable private fun HomeScreen(
        enabled: Boolean,
        permission: Boolean,
        autoStart: Boolean,
        onToggle: (Boolean) -> Unit,
        onPermission: () -> Unit,
        onCustomize: () -> Unit,
        onAutoStart: (Boolean) -> Unit,
        onBatterySettings: () -> Unit,
        onRefresh: () -> Unit
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text("BLACK NOTCH", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.height(20.dp))
            Text("منطقة كاميرتك،\nبلمسة مختلفة.", color = Color.White, fontSize = 31.sp, fontWeight = FontWeight.Bold, lineHeight = 38.sp)
            Spacer(Modifier.height(9.dp))
            Text("تراكب قابل للضبط، يعمل فوق التطبيقات التي تسمح بعرض النوافذ العائمة.", color = Color(0xFF9BA2B1), fontSize = 14.sp, lineHeight = 20.sp)
            Spacer(Modifier.height(24.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).clip(CircleShape).background(if (enabled) Color(0xFF26361C) else Color(0xFF262A33)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.CheckCircle, null, tint = if (enabled) Accent else Color.Gray)
                        }
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)) {
                            Text("حالة النوتش", color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(if (enabled) "يعمل — ${if (Prefs.visible(this@MainActivity)) "ظاهر" else "مخفي مؤقتًا"}" else "متوقف", color = if (enabled) Accent else Color(0xFF9BA2B1), fontSize = 13.sp)
                        }
                        Switch(checked = enabled, onCheckedChange = onToggle)
                    }
                    Spacer(Modifier.height(16.dp))
                    Box(Modifier.fillMaxWidth().height(104.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF252A34)), contentAlignment = Alignment.TopCenter) {
                        Box(Modifier.padding(top = 10.dp).width(112.dp).height(28.dp).clip(RoundedCornerShape(20.dp)).background(Color.Black))
                        Text("معاينة", Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp), color = Color(0xFF828A98), fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (!permission) Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF272316)), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("يلزم إذن الظهور فوق التطبيقات", color = Color(0xFFFFD778), fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("افتح الإعداد الرسمي واسمح لـ Black Notch. سيعود التطبيق تلقائيًا لمزامنة الحالة.", color = Color(0xFFC9C0AA), fontSize = 13.sp)
                    TextButton(onClick = onPermission) { Text("فتح إعدادات الإذن") }
                }
            }
            Spacer(Modifier.height(12.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 17.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("البدء بعد إعادة التشغيل", color = Color.White, fontWeight = FontWeight.Medium)
                            Text("يتطلب بقاء إذن التراكب مفعّلًا", color = Color(0xFF9BA2B1), fontSize = 12.sp)
                        }
                        Switch(checked = autoStart, onCheckedChange = onAutoStart)
                    }
                    TextButton(onClick = onBatterySettings) { Text("فتح إعدادات تحسين البطارية") }
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = onCustomize, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(17.dp)) {
                Icon(Icons.Default.Tune, null); Spacer(Modifier.width(8.dp)); Text("المقاس والمظهر", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(9.dp))
            OutlinedButton(onClick = onRefresh, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(15.dp), enabled = enabled && permission) {
                Icon(Icons.Default.Refresh, null); Spacer(Modifier.width(8.dp)); Text("إعادة مزامنة التراكب")
            }
            Spacer(Modifier.height(16.dp))
            Text("التوافق: يظهر فوق معظم التطبيقات العادية. قد تمنع Android/One UI التراكبات فوق شاشة القفل، النوافذ الآمنة، أو بعض التطبيقات وأوضاع ملء الشاشة؛ لا يستطيع تطبيق عادي تجاوز هذا القيد.", color = Color(0xFF858C99), fontSize = 12.sp, lineHeight = 17.sp)
            Spacer(Modifier.height(6.dp))
            Text("على أجهزة Samsung قد تساعد إعدادات البطارية والسماح بالتشغيل التلقائي، لكنها لا تلغي قيود النظام.", color = Color(0xFF858C99), fontSize = 12.sp, lineHeight = 17.sp)
        }
    }

    @Composable private fun CustomizeScreen(onBack: () -> Unit, onRefresh: () -> Unit) {
        var width by remember { mutableFloatStateOf(Prefs.width(this).toFloat()) }
        var height by remember { mutableFloatStateOf(Prefs.height(this).toFloat()) }
        var corner by remember { mutableFloatStateOf(Prefs.corner(this).toFloat()) }
        var opacity by remember { mutableFloatStateOf(Prefs.opacity(this).toFloat()) }
        var x by remember { mutableFloatStateOf(Prefs.offsetX(this).toFloat()) }
        var y by remember { mutableFloatStateOf(Prefs.offsetY(this).toFloat()) }
        var shape by remember { mutableStateOf(Prefs.shape(this)) }

        fun storeAll() {
            Prefs.update(this@MainActivity, "width", width.toInt())
            Prefs.update(this@MainActivity, "height", height.toInt())
            Prefs.update(this@MainActivity, "corner", corner.toInt())
            Prefs.update(this@MainActivity, "opacity", opacity.toInt())
            Prefs.update(this@MainActivity, "offset_x", x.toInt())
            Prefs.update(this@MainActivity, "offset_y", y.toInt())
            Prefs.updateShape(this@MainActivity, shape)
            onRefresh()
        }

        fun preset(name: String) {
            when (name) {
                "مضغوط" -> { width = 116f; height = 30f; corner = 24f; x = 0f; y = 0f; shape = "حبّة" }
                "Galaxy A15" -> { width = 154f; height = 38f; corner = 28f; x = 0f; y = 0f; shape = "حبّة" }
                "عريض" -> { width = 210f; height = 46f; corner = 34f; x = 0f; y = 0f; shape = "حبّة" }
                else -> { Prefs.resetAppearance(this@MainActivity); width = 154f; height = 38f; corner = 28f; opacity = 100f; x = 0f; y = 0f; shape = "حبّة" }
            }
            storeAll()
        }

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع", tint = Color.White) }
                Text("المقاس والمظهر", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(138.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF252A34)), contentAlignment = Alignment.TopCenter) {
                val previewShape = when (shape) { "دائري" -> RoundedCornerShape(50); "مستطيل" -> RoundedCornerShape(2.dp); else -> RoundedCornerShape(corner.dp) }
                Box(Modifier.padding(top = (12 + y.coerceIn(-8f, 62f)).dp).offset(x = x.coerceIn(-45f, 45f).dp).width(width.coerceIn(40f, 285f).dp).height(height.coerceIn(12f, 90f).dp).clip(previewShape).background(Color.Black.copy(alpha = opacity / 100f)))
                Text("معاينة شكل النوتش", Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp), color = Color(0xFF9BA2B1), fontSize = 12.sp)
            }
            Spacer(Modifier.height(15.dp))
            Text("إعدادات جاهزة", color = Color.White, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                listOf("مضغوط", "Galaxy A15", "عريض").forEach { item ->
                    FilterChip(selected = false, onClick = { preset(item) }, label = { Text(item, fontSize = 11.sp) })
                }
            }
            TextButton(onClick = { preset("افتراضي") }) { Text("إعادة الإعدادات الافتراضية") }
            Text("الشكل", color = Color.White, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.padding(top = 6.dp)) {
                listOf("حبّة", "مستطيل", "دائري").forEach { item ->
                    FilterChip(selected = shape == item, onClick = { shape = item; Prefs.updateShape(this@MainActivity, item); onRefresh() }, label = { Text(item) })
                }
            }
            SettingSlider("العرض", width, 40f..360f, "${width.toInt()} dp") { width = it; Prefs.update(this@MainActivity, "width", it.toInt()); onRefresh() }
            SettingSlider("الارتفاع", height, 12f..180f, "${height.toInt()} dp") { height = it; Prefs.update(this@MainActivity, "height", it.toInt()); onRefresh() }
            SettingSlider("استدارة الحواف", corner, 0f..90f, "${corner.toInt()} dp") { corner = it; Prefs.update(this@MainActivity, "corner", it.toInt()); onRefresh() }
            SettingSlider("درجة السواد / العتامة", opacity, 0f..100f, "${opacity.toInt()}٪") { opacity = it; Prefs.update(this@MainActivity, "opacity", it.toInt()); onRefresh() }
            SettingSlider("الموقع الأفقي", x, -240f..240f, "${x.toInt()} dp") { x = it; Prefs.update(this@MainActivity, "offset_x", it.toInt()); onRefresh() }
            SettingSlider("الموقع الرأسي", y, -80f..260f, "${y.toInt()} dp") { y = it; Prefs.update(this@MainActivity, "offset_y", it.toInt()); onRefresh() }
            Spacer(Modifier.height(12.dp))
            Text("القيم بوحدات dp. يظهر النوتش فوق التطبيقات العادية عند منح إذن التراكب، لكن النظام قد يحجبه على شاشة القفل أو فوق واجهات محمية.", color = Color(0xFF828A98), fontSize = 12.sp, lineHeight = 17.sp)
        }
    }

    @Composable private fun SettingSlider(title: String, value: Float, range: ClosedFloatingPointRange<Float>, display: String, onChange: (Float) -> Unit) {
        Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), color = Color(0xFFE8EAF0), fontSize = 14.sp)
                Text(display, color = Accent, fontSize = 12.sp)
            }
            Slider(
                value = value.coerceIn(range),
                onValueChange = onChange,
                valueRange = range,
                colors = SliderDefaults.colors(thumbColor = Accent, activeTrackColor = Accent)
            )
        }
    }
}
