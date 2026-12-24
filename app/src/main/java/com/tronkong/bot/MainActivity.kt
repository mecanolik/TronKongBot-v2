package com.tronkong.bot

import android.content.Context
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TronKongApp() }
    }
}

val Bg = Color(0xFF05060D)
val Cyan = Color(0xFF00E5FF)
val Purple = Color(0xFFB44CFF)
val Pink = Color(0xFFFF4CD8)
val Blue = Color(0xFF2E6CFF)
val Orange = Color(0xFFFFA726)
val Yellow = Color(0xFFFFEB3B)
val Mults = listOf(1, 1, 1, 1, 2, 2, 4, 4, 8, 8)

class Store(c: Context) {
    val p = c.getSharedPreferences("tronkong", Context.MODE_PRIVATE)
    fun save(bal: Double, base: Double, st: Int, tp: String, sl: String, tg: String, h: String) {
        p.edit().putString("bal", bal.toString()).putString("base", base.toString())
            .putInt("st", st).putString("tp", tp).putString("sl", sl)
            .putString("tg", tg).putString("h", h).apply()
    }
    fun load(): List<String> = listOf(
        p.getString("bal", "100") ?: "100", p.getString("base", "0") ?: "0",
        p.getInt("st", 0).toString(), p.getString("tp", "105") ?: "105",
        p.getString("sl", "90") ?: "90", p.getString("tg", "2") ?: "2",
        p.getString("h", "") ?: ""
    )
}

@Composable
fun NeonBackground() {
    val tr = rememberInfiniteTransition(label = "bg")
    val t by tr.animateFloat(0f, (2 * Math.PI).toFloat(),
        infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "t")
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Bg)
        fun blob(cx: Float, cy: Float, r: Float, c: Color) = drawCircle(
            Brush.radialGradient(listOf(c, c.copy(alpha = 0.3f), Color.Transparent),
                center = Offset(cx, cy), radius = r), radius = r, center = Offset(cx, cy))
        val w = size.width
        val h = size.height
        blob(w * (0.5f + 0.35f * sin(t)), h * (0.3f + 0.2f * cos(t)), h * 0.8f, Purple.copy(alpha = 0.45f))
        blob(w * (0.5f + 0.4f * cos(t * 0.8f + 2f)), h * (0.7f + 0.2f * sin(t * 0.8f)), h * 0.7f, Blue.copy(alpha = 0.4f))
        blob(w * (0.5f + 0.45f * sin(t * 0.6f + 4f)), h * (0.5f + 0.35f * cos(t * 0.6f)), h * 0.6f, Pink.copy(alpha = 0.3f))
        blob(w * (0.5f + 0.3f * cos(t * 1.1f)), h * (0.2f + 0.5f * sin(t * 0.9f + 3f)), h * 0.5f, Cyan.copy(alpha = 0.25f))
    }
}

@Composable
fun GlassPanel(mod: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(mod.clip(RoundedCornerShape(24.dp))
        .background(Color.White.copy(alpha = 0.07f))
        .border(1.dp, Brush.linearGradient(listOf(
            Cyan.copy(alpha = 0.6f), Purple.copy(alpha = 0.6f), Pink.copy(alpha = 0.5f))),
            RoundedCornerShape(24.dp))
        .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable
fun Splash(onDone: () -> Unit) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        a.animateTo(1f, tween(2500))
        delay(2500)
        onDone()
    }
    Box(Modifier.fillMaxSize()
        .background(Brush.verticalGradient(listOf(Color.Black, Color(0xFF14101F), Color.Black))),
        contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("MECANOLIK", color = Yellow.copy(alpha = a.value), fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                style = TextStyle(shadow = Shadow(Orange, blurRadius = 40f)))
            Spacer(Modifier.height(8.dp))
            Text("TRONKONG BOT", color = Orange.copy(alpha = a.value * 0.8f), fontSize = 14.sp)
        }
    }
}

@Composable
fun ProfitChart(history: List<Double>) {
    var scale by remember { mutableFloatStateOf(1f) }
    var off by remember { mutableStateOf(Offset.Zero) }
    Box(Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(16.dp))
        .background(Color.Black.copy(alpha = 0.35f))
        .pointerInput(Unit) {
            detectTransformGestures { _, pan, zoom, _ ->
                scale = (scale * zoom).coerceIn(1f, 8f)
                off = Offset(off.x + pan.x, off.y)
            }
        }) {
        Canvas(Modifier.fillMaxSize()) {
            if (history.size < 2) {
                drawLine(Cyan, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 2f)
                return@Canvas
            }
            val mn = history.min()
            val mx = history.max()
            val range = if (mx - mn < 1e-9) 1.0 else mx - mn
            val stepX = size.width / (history.size - 1) * scale
            val path = Path()
            history.forEachIndexed { i, v ->
                val x = i * stepX + off.x
                val y = size.height * (1f - ((v - mn) / range).toFloat() * 0.85f - 0.075f)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, Brush.horizontalGradient(listOf(Cyan, Purple, Pink)),
                style = Stroke(3f, cap = StrokeCap.Round))
        }
    }
}

@Composable
fun TronKongApp() {
    var splash by remember { mutableStateOf(true) }
    if (splash) { Splash { splash = false }; return }
    val ctx = LocalContext.current
    val store = remember { Store(ctx) }
    val l = remember { store.load() }
    var en by remember { mutableStateOf(false) }
    var balTxt by remember { mutableStateOf(l[0]) }
    var tgTxt by remember { mutableStateOf(l[5]) }
    var tpTxt by remember { mutableStateOf(l[3]) }
    var slTxt by remember { mutableStateOf(l[4]) }
    var balance by remember { mutableStateOf(l[0].toDoubleOrNull() ?: 100.0) }
    var base by remember { mutableStateOf(l[1].toDoubleOrNull() ?: 0.0) }
    var stage by remember { mutableIntStateOf(l[2].toIntOrNull() ?: 0) }
    var stopped by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }
    val history = remember { mutableStateListOf<Double>() }
    LaunchedEffect(Unit) {
        l[6].split(",").filter { it.isNotBlank() }
            .forEach { it.toDoubleOrNull()?.let { v -> history.add(v) } }
        if (history.isEmpty()) history.add(balance)
        if (base <= 0.0) base = balance * 0.005
    }
    val webView = remember {
        WebView(ctx).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            loadUrl("https://tronkong.live/")
        }
    }
    fun saveAll() = store.save(balance, base, stage, tpTxt, slTxt, tgTxt, history.joinToString(","))
    fun newCycle(b: Double) { base = b * 0.005; stage = 0 }
    fun checkStop() {
        val sl = slTxt.toDoubleOrNull()
        val tp = tpTxt.toDoubleOrNull()
        if (sl != null && balance <= sl) {
            stopped = true; msg = if (en) "STOP LOSS hit" else "حد ضرر فعال شد"
        }
        if (tp != null && balance >= tp) {
            stopped = true; msg = if (en) "TAKE PROFIT hit" else "حد سود فعال شد"
        }
    }
    fun tryPlay(win: Boolean) {
        if (stopped) return
        val next = base * Mults[stage]
        val sl = slTxt.toDoubleOrNull()
        if (sl != null && balance - next < sl) {
            stopped = true
            msg = if (en) "Stopped: next bet breaks Stop Loss" else "توقف: شرط بعدی از حد ضرر رد می‌شود"
            return
        }
        if (win) {
            val profit = next * ((tgTxt.toDoubleOrNull() ?: 2.0) - 1.0)
            balance += profit
            newCycle(balance)
            msg = if (en) "WIN +${String.format(Locale.US, "%.4f", profit)}"
                else "برد +${String.format(Locale.US, "%.4f", profit)}"
        } else {
            balance -= next
            stage += 1
            if (stage >= 10) newCycle(balance)
            msg = if (en) "LOSS" else "باخت"
        }
        history.add(balance)
        saveAll()
        checkStop()
    }
    val labels = if (en) listOf("Dashboard", "Balance", "Target multiplier",
        "Take profit (balance)", "Stop loss (floor)", "Base bet", "Current stage",
        "Reset strategy", "Browser", "Simulation only - no real bets are placed.",
        "Profit / Loss chart", "WIN", "LOSS")
    else listOf("داشبورد", "موجودی", "ضریب هدف", "حد سود (موجودی)", "حد ضرر (کف موجودی)",
        "مبلغ پایه", "مرحله فعلی", "شروع مجدد استراتژی", "مرورگر",
        "این نسخه صرفاً شبیه‌سازی است و شرط واقعی ثبت نمی‌کند.",
        "نمودار سود و زیان", "برد", "باخت")
    MaterialTheme(colorScheme = darkColorScheme(background = Bg, primary = Cyan, secondary = Purple)) {
        Box(Modifier.fillMaxSize()) {
            NeonBackground()
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("TRONKONG BOT", color = Cyan, fontSize = 22.sp, fontWeight = FontWeight.Black,
                        style = TextStyle(shadow = Shadow(Cyan, blurRadius = 18f)))
                    TextButton(onClick = { en = !en }) {
                        Text(if (en) "فارسی" else "English", color = Pink)
                    }
                }
                Text(labels[0], color = Purple, fontWeight = FontWeight.Bold)
                GlassPanel {
                    OutlinedTextField(balTxt, { balTxt = it }, label = { Text(labels[1]) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(tgTxt, { tgTxt = it }, label = { Text(labels[2]) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(tpTxt, { tpTxt = it }, label = { Text(labels[3]) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(slTxt, { slTxt = it }, label = { Text(labels[4]) }, modifier = Modifier.fillMaxWidth())
                    Text("${labels[5]}: ${String.format(Locale.US, "%.6f", base)}", color = Cyan)
                    Text("${labels[6]}: ${min(stage + 1, 10)} / 10", color = Color.White)
                    Text("x ${Mults.joinToString(", ")}", color = Color.LightGray, fontSize = 12.sp)
                    if (msg.isNotEmpty()) Text(msg, color = Orange)
                    if (stopped) Text(if (en) "STRATEGY STOPPED" else "استراتژی متوقف شد",
                        color = Pink, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { tryPlay(true) }, modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20))) {
                            Text(labels[11])
                        }
                        Button(onClick = { tryPlay(false) }, modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7F1D1D))) {
                            Text(labels[12])
                        }
                    }
                    Button(onClick = {
                        balance = balTxt.toDoubleOrNull() ?: balance
                        newCycle(balance)
                        stopped = false
                        msg = ""
                        if (history.isEmpty()) history.add(balance)
                        saveAll()
                    }, modifier = Modifier.fillMaxWidth()) { Text(labels[7]) }
                }
                GlassPanel {
                    Text(labels[10], color = Purple, fontWeight = FontWeight.Bold)
                    Text(if (en) "Pinch to zoom, drag to pan" else "دو انگشت برای بزرگ‌نمایی، کشیدن برای جابه‌جایی",
                        color = Color.LightGray, fontSize = 12.sp)
                    ProfitChart(history.toList())
                }
                GlassPanel {
                    Text(labels[8], color = Purple, fontWeight = FontWeight.Bold)
                    AndroidView(factory = { webView }, modifier = Modifier.fillMaxWidth().height(420.dp))
                }
                Text(labels[9], color = Yellow, fontSize = 12.sp)
                Spacer(Modifier.height(30.dp))
            }
        }
    }
}
