package com.wesam.blacknotch

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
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

private val Bg = Color(0xFF090B10)
private val Panel = Color(0xFF151922)
private val Accent = Color(0xFFB5F36B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Accent, onPrimary = Color(0xFF15200C), background = Bg, surface = Panel, onSurface = Color(0xFFF0F1F5))) { AppScreen() } }
    }

    override fun onResume() { super.onResume(); setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Accent, onPrimary = Color(0xFF15200C), background = Bg, surface = Panel, onSurface = Color(0xFFF0F1F5))) { AppScreen() } } }

    private fun startOverlay() {
        val intent = Intent(this, NotchOverlayService::class.java)
        try { ContextCompat.startForegroundService(this, intent) } catch (_: Exception) { Prefs.setEnabled(this, false) }
    }
    private fun stopOverlay() { stopService(Intent(this, NotchOverlayService::class.java)); Prefs.setEnabled(this, false) }
    private fun refreshOverlay() { if (Prefs.enabled(this) && Settings.canDrawOverlays(this)) startOverlay() }

    @Composable private fun AppScreen() {
        var page by remember { mutableStateOf(false) }
        var enabled by remember { mutableStateOf(Prefs.enabled(this) && Settings.canDrawOverlays(this)) }
        var autoStart by remember { mutableStateOf(Prefs.autoStart(this)) }
        var permission by remember { mutableStateOf(Settings.canDrawOverlays(this)) }
        BackHandler(page) { page = false }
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
                            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                        } else if (value) { Prefs.setEnabled(this@MainActivity, true); enabled = true; startOverlay() }
                        else { stopOverlay(); enabled = false }
                    },
                    onPermission = { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) },
                    onCustomize = { page = true },
                    onAutoStart = { autoStart = it; Prefs.setAutoStart(this@MainActivity, it) }
                )
            }
        }
        LaunchedEffect(Unit) {
            permission = Settings.canDrawOverlays(this@MainActivity)
            if (permission && Prefs.enabled(this@MainActivity)) { enabled = true; startOverlay() }
            else if (!permission) { enabled = false; Prefs.setEnabled(this@MainActivity, false) }
        }
    }

    @Composable private fun HomeScreen(enabled: Boolean, permission: Boolean, autoStart: Boolean, onToggle: (Boolean)->Unit, onPermission: ()->Unit, onCustomize: ()->Unit, onAutoStart: (Boolean)->Unit) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 28.dp), horizontalAlignment = Alignment.Start) {
            Text("BLACK NOTCH", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.height(24.dp))
            Text("منطقة كاميرتك،\nبلمسة مختلفة.", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold, lineHeight = 39.sp)
            Spacer(Modifier.height(10.dp))
            Text("أنشئ حافة سوداء أنيقة حول الكاميرا الأمامية.", color = Color(0xFF9BA2B1), fontSize = 15.sp)
            Spacer(Modifier.height(28.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).clip(CircleShape).background(if (enabled) Color(0xFF26361C) else Color(0xFF262A33)), contentAlignment = Alignment.Center) { Icon(Icons.Default.CheckCircle, null, tint = if (enabled) Accent else Color.Gray) }
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)) { Text("حالة النوتش", color = Color.White, fontWeight = FontWeight.SemiBold); Text(if (enabled) "يعمل الآن" else "متوقف", color = if (enabled) Accent else Color(0xFF9BA2B1), fontSize = 13.sp) }
                        Switch(checked = enabled, onCheckedChange = onToggle)
                    }
                    Spacer(Modifier.height(17.dp))
                    Box(Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF252A34)), contentAlignment = Alignment.TopCenter) {
                        Box(Modifier.padding(top = 11.dp).width(112.dp).height(28.dp).clip(RoundedCornerShape(20.dp)).background(Color.Black))
                        Text("معاينة شكل الشاشة", Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp), color = Color(0xFF828A98), fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            if (!permission) Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF272316)), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(17.dp)) { Text("يلزم إذن الظهور فوق التطبيقات", color = Color(0xFFFFD778), fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(5.dp)); Text("سيأخذك Android إلى صفحة الإذن الرسمية. يمكنك سحبه في أي وقت.", color = Color(0xFFC9C0AA), fontSize = 13.sp); TextButton(onClick = onPermission) { Text("فتح إعدادات الإذن") } }
            }
            Spacer(Modifier.height(14.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 18.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text("التشغيل بعد إعادة التشغيل", color = Color.White, fontWeight = FontWeight.Medium); Text("يعمل عند تفعيل الإذن والنوتش", color = Color(0xFF9BA2B1), fontSize = 12.sp) }
                    Switch(checked = autoStart, onCheckedChange = onAutoStart)
                }
            }
            Spacer(Modifier.height(14.dp))
            Button(onClick = onCustomize, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(18.dp)) { Icon(Icons.Default.Tune, null); Spacer(Modifier.width(8.dp)); Text("تخصيص النوتش", fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(17.dp))
            Text("ملاحظة: قد يخفي Android التراكبات في شاشة القفل أو بعض أوضاع ملء الشاشة. يعتمد العرض أيضًا على إعدادات One UI.", color = Color(0xFF747C8B), fontSize = 12.sp, lineHeight = 17.sp)
        }
    }

    @Composable private fun CustomizeScreen(onBack: ()->Unit, onRefresh: ()->Unit) {
        var width by remember { mutableFloatStateOf(Prefs.width(this).toFloat()) }
        var height by remember { mutableFloatStateOf(Prefs.height(this).toFloat()) }
        var corner by remember { mutableFloatStateOf(Prefs.corner(this).toFloat()) }
        var opacity by remember { mutableFloatStateOf(Prefs.opacity(this).toFloat()) }
        var x by remember { mutableFloatStateOf(Prefs.offsetX(this).toFloat()) }
        var y by remember { mutableFloatStateOf(Prefs.offsetY(this).toFloat()) }
        var shape by remember { mutableStateOf(Prefs.shape(this)) }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "رجوع", tint = Color.White) }; Text("تخصيص النوتش", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(15.dp))
            Box(Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF252A34)), contentAlignment = Alignment.TopCenter) {
                val previewShape = when (shape) { "دائري" -> RoundedCornerShape(50); "مستطيل" -> RoundedCornerShape(2.dp); else -> RoundedCornerShape(corner.dp) }
                Box(Modifier.padding(top = (12 + y).dp).offset(x = x.dp).width(width.dp).height(height.dp).clip(previewShape).background(Color.Black.copy(alpha = opacity / 100f)))
                Text("معاينة مباشرة", Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp), color = Color(0xFF9BA2B1), fontSize = 12.sp)
            }
            Spacer(Modifier.height(16.dp))
            Text("الشكل", color = Color.White, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) { listOf("حبّة", "مستطيل", "دائري").forEach { item -> FilterChip(selected = shape == item, onClick = { shape = item; Prefs.updateShape(this@MainActivity, item); onRefresh() }, label = { Text(item) }) } }
            SettingSlider("العرض", width, 70f..260f, "${width.toInt()} dp") { width = it; Prefs.update(this@MainActivity, "width", it.toInt()); onRefresh() }
            SettingSlider("الارتفاع", height, 16f..100f, "${height.toInt()} dp") { height = it; Prefs.update(this@MainActivity, "height", it.toInt()); onRefresh() }
            SettingSlider("استدارة الحواف", corner, 0f..50f, "${corner.toInt()} dp") { corner = it; Prefs.update(this@MainActivity, "corner", it.toInt()); onRefresh() }
            SettingSlider("درجة السواد / العتامة", opacity, 10f..100f, "${opacity.toInt()}٪") { opacity = it; Prefs.update(this@MainActivity, "opacity", it.toInt()); onRefresh() }
            SettingSlider("الموقع الأفقي", x, -100f..100f, "${x.toInt()} dp") { x = it; Prefs.update(this@MainActivity, "offset_x", it.toInt()); onRefresh() }
            SettingSlider("الموقع الرأسي", y, -10f..120f, "${y.toInt()} dp") { y = it; Prefs.update(this@MainActivity, "offset_y", it.toInt()); onRefresh() }
            Spacer(Modifier.height(12.dp))
            Text("تُحفظ التغييرات تلقائيًا على هذا الجهاز. قد تختلف المحاذاة قليلًا حسب دقة الشاشة وحواف الكاميرا.", color = Color(0xFF828A98), fontSize = 12.sp, lineHeight = 17.sp)
        }
    }

    @Composable private fun SettingSlider(title: String, value: Float, range: ClosedFloatingPointRange<Float>, display: String, onChange: (Float)->Unit) {
        Column(Modifier.fillMaxWidth().padding(top = 15.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Text(title, Modifier.weight(1f), color = Color(0xFFE8EAF0), fontSize = 14.sp); Text(display, color = Accent, fontSize = 12.sp) }
            Slider(value = value.coerceIn(range), onValueChange = onChange, valueRange = range, colors = SliderDefaults.colors(thumbColor = Accent, activeTrackColor = Accent))
        }
    }
}
