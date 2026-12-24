package com.tronkong.bot

import android.content.Context
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TronKongApp() }
    }
}

// ---------- Colors ----------
val NeonBlack = Color(0xFF05060D)
val NeonPurple = Color(0xFFB44CFF)
val NeonBlue = Color(0xFF2E6CFF)
val NeonCyan = Color(0xFF00E5FF)
val NeonPink = Color(0xFFFF4CD8)
val NeonOrange = Color(0xFFFFA726)
val NeonYellow = Color(0xFFFFEB3B)

// ---------- Persistence ----------
class Store(context: Context) {
    val prefs = context.getSharedPreferences("tronkong", Context.MODE_PRIVATE)
    fun save(balance: Double, base: Double, stage: Int, tp: String, sl: String, target: String, history: List<Double>) {
        prefs.edit()
            .putString("balance", balance.toString())
            .putString("base", base.toString())
            .putInt("stage", stage)
            .putString("tp", tp)
            .putString("sl", sl)
            .putString("target", target)
            .putString("history", history.joinToString(","))
            .apply()
    }
    fun load(): List<String> {
        val h = prefs.getString("history", "") ?: ""
        return listOf(
            prefs.getString("balance", "100") ?: "100",
            prefs.getString("base", "0") ?: "0",
            prefs.getInt("stage", 0).toString(),
            prefs.getString("tp", "5") ?: "5",
            prefs.getString("sl", "10") ?: "10",
            prefs.getString("target", "2") ?: "2",
            h
        )
    }
}

// ---------- Animated neon background ----------
@Composable
fun NeonBackground() {
    val transition = rememberInfiniteTransition(label = "bg")
    val t by transition.animateFloat(
        initialValue = 0f, targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "t"
    )
    Canvas(Modifier.fillMaxSize()) {
        drawRect(NeonBlack)
        fun blob(cx: Float, cy: Float, r: Float, color: Color) {
            drawCircle(
                brush = Brush.radialGradient(
                    0f to color, 0.7f to color.copy(alpha = 0.35f), 1f to Color.Transparent,
                    center = Offset(cx, cy), radius = r
                ),
                radius = r, center = Offset(cx, cy)
            )
        }
        val w = size.width; val h = size.height
        blob(w * (0.5f + 0.35f * sin(t)), h * (0.3f + 0.2f * cos(t)), h * 0.75f, NeonPurple.copy(alpha = 0.5f))
        blob(w * (0.5f + 0.4f * cos(t * 0.8f + 2f)), h * (0.7f + 0.2f * sin(t * 0.8f)), h * 0.7f, NeonBlue.copy(alpha = 0.45f))
        blob(w * (0.5f + 0.45f * sin(t * 0.6f + 4f)), h * (0.5f + 0.35f * cos(t * 0.6f + 1f)), h * 0.6f, NeonPink.copy(alpha = 0.3f))
        blob(w * (0.5f + 0.3f * cos(t * 1.1f + 1f)), h * (0.2f + 0.5f * sin(t * 0.9f + 3f)), h * 0.5f, NeonCyan.copy(alpha = 0.25f))
    }
}

// ---------- Glass panel ----------
@Composable
fun GlassPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val borderBrush = Brush.linearGradient(listOf(NeonCyan.copy(alpha = 0.6f), NeonPurple.copy(alpha = 0.6f), NeonPink.copy(alpha = 0.5f)))
    Column(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, borderBrush, RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

// ---------- Splash screen ----------
@Composable
fun SplashScreen(onDone: () -> Unit) {
    val alpha by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(2500), label = "logo"
    )
    LaunchedEffect(Unit) { delay(5000); onDone() }
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color.Black, Color(0xFF14101F), Color.Black))
        ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "MECANOLIK",
                color = NeonYellow.copy(alpha = alpha),
                fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                style = androidx.compose.ui.text.TextStyle(
                    shadow = Shadow(color = NeonOrange, blurRadius = 30f)
                )
            )
            Spacer(Modifier.height(10.dp))
            Text("presents TRONKONG BOT", color = NeonOrange.copy(alpha = alpha * 0.8f), fontSize = 13.sp)
        }
    }
}

// ---------- Main app ----------
@Composable
fun TronKongApp() {
    var showSplash by remember { mutableStateOf(true) }
    if (showSplash) { SplashScreen { showSplash = false }; return }

    val ctx = androidx.compose.ui.platform.LocalContext.current
    val store = remember { Store(ctx) }

    var english by remember { mutableStateOf(false) }
    var balance by remember { mutableStateOf(100.0) }
    var target by remember { mutableStateOf("2") }
    var takeProfit by remember { mutableStateOf("5") }
    var stopLoss by remember { mutableStateOf("10") }
    var base by remember { mutableStateOf(0.0) }
    var stage by remember { mutableIntStateOf(0) }
    var stopped by remember { mutableStateOf(false) }
    var startBalance by remember { mutableStateOf(100.0) }
    val history = remember { mutableStateListOf<Double>() }
    var loaded by remember { mutableStateOf(false) }

    val multipliers = listOf(1, 1, 1, 1, 2, 2, 4, 4, 8, 8)

    LaunchedEffect(Unit) {
        val d = store.load()
        balance = d[0].toDoubleOrNull() ?: 100.0
        base = d[1].toDoubleOrNull() ?: balance * 0.005
        stage = d[2].toIntOrNull() ?: 0
        takeProfit = d[3]; stopLoss = d[4]; target = d[5]
        startBalance = balance
        d[6].split(",").forEach { it.toDoubleOrNull()?.let { v -> history.add(v) } }
        loaded = true
    }
    LaunchedEffect(balance, base, stage, takeProfit, stopLoss, target, loaded) {
        if (loaded) store.save(balance, base, stage, takeProfit, stopLoss, target, history.toList())
    }

    fun resetStrategy() {
        startBalance = balance
        base = balance * 0.005
        stage = 0
        stopped = false
        history.clear(); history.add(balance)
    }

    fun nextBet(): Double = base * multipliers[stage]
    fun slFloor(): Double = startBalance * (1.0 - (stopLoss.toDoubleOrNull() ?: 10.0) / 100.0)
    fun tpCeil(): Double = startBalance * (1.0 + (takeProfit.toDoubleOrNull() ?: 5.0) / 100.0)

    fun logWin() {
        if (stopped) return
        val bet = nextBet()
        val t = target.toDoubleOrNull() ?: 2.0
        balance += bet * (t - 1.0)
        base = balance * 0.005
        stage = 0
        history.add(balance)
        if (balance >= tpCeil()) stopped = true
    }
    fun logLoss() {
        if (stopped) return
        val bet = nextBet()
        balance -= bet
        history.add(balance)
        stage += 1
        if (stage >= 10) { stage = 0; base = balance * 0.005 }
        if (balance - nextBet() < slFloor()) stopped = true
    }

    val L = if (english)
        mapOf("dash" to "Dashboard", "bal" to "Balance", "target" to "Target multiplier", "tp" to "Take profit (%)",
            "sl" to "Stop loss (%)", "base" to "Base bet", "stage" to "Current stage", "next" to "Next bet",
            "reset" to "Reset strategy", "win" to "WIN", "loss" to "LOSS", "chart" to "Profit / Loss chart",
            "browser" to "Browser", "warn" to "Strategy preview + manual logging only. No real bets are placed.",
            "stopMsg" to "STOPPED: next bet would break the Stop Loss floor.", "tpMsg" to "TARGET REACHED: Take Profit.")
    else
        mapOf("dash" to "داشبورد", "bal" to "موجودی", "target" to "ضریب هدف", "tp" to "حد سود (%)",
            "sl" to "حد ضرر (%)", "base" to "مبلغ پایه", "stage" to "مرحله فعلی", "next" to "شرط بعدی",
            "reset" to "شروع مجدد استراتژی", "win" to "برد", "loss" to "باخت", "chart" to "نمودار سود و زیان",
            "browser" to "مرورگر", "warn" to "فقط پیش‌نمایش و ثبت دستی نتایج - شرط واقعی ثبت نمی‌شود.",
            "stopMsg" to "متوقف شد: شرط بعدی از کف حد ضرر پایین‌تر می‌رود.", "tpMsg" to "به حد سود رسیدید.")

    MaterialTheme(colorScheme = darkColorScheme(background = Color.Transparent, surface = Color.Transparent, primary = NeonCyan, secondary = NeonPurple)) {
        Box(Modifier.fillMaxSize()) {
            NeonBackground()
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("TRONKONG BOT", color = NeonCyan, fontSize = 22.sp, fontWeight = FontWeight.Black,
                        style = androidx.compose.ui.text.TextStyle(shadow = Shadow(color = NeonBlue, blurRadius = 18f)))
                    TextButton(onClick = { english = !english }) { Text(if (english) "فارسی" else "English", color = NeonPink) }
                }

                // Dashboard
                GlassPanel {
                    Text(L["dash"]!!, color = NeonPurple, fontWeight = FontWeight.Bold)
                    OutlinedTextField(balance.toString(), { v -> v.toDoubleOrNull()?.let { balance = it } },
                        label = { Text(L["bal"]!!) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(target, { target = it }, label = { Text(L["target"]!!) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(takeProfit, { takeProfit = it }, label = { Text(L["tp"]!!) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(stopLoss, { stopLoss = it }, label = { Text(L["sl"]!!) }, modifier = Modifier.fillMaxWidth())
                    Text("${L["base"]}: ${"%.6f".format(Locale.US, base)}", color = NeonCyan)
                    Text("${L["stage"]}: ${stage + 1} / 10", color = Color.White)
                    Text("${L["next"]}: ${"%.6f".format(Locale.US, nextBet())}", color = NeonPink)
                    Text("Multipliers: ${multipliers.joinToString(" - ")}", color = Color.LightGray, fontSize = 12.sp)
                    if (stopped) Text(if (balance >= tpCeil()) L["tpMsg"]!! else L["stopMsg"]!!, color = NeonOrange, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { logWin() }, enabled = !stopped, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)), modifier = Modifier.weight(1f)) { Text(L["win"]!!) }
                        Button(onClick = { logLoss() }, enabled = !stopped, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD50000)), modifier = Modifier.weight(1f)) { Text(L["loss"]!!) }
                    }
                    Button(onClick = { resetStrategy() }, modifier = Modifier.fillMaxWidth()) { Text(L["reset"]!!) }
                }
                Text(L["warn"]!!, color = NeonOrange, fontSize = 12.sp)

                // Chart
                GlassPanel {
                    Text(L["chart"]!!, color = NeonPurple, fontWeight = FontWeight.Bold)
                    ProfitChart(history.toList())
                }

                // Browser
                Text(L["browser"]!!, color = NeonPurple, fontWeight = FontWeight.Bold)
                Card(shape = RoundedCornerShape(24.dp)) {
                    AndroidView(
                        modifier = Modifier.fillMaxWidth().height(440.dp),
                        factory = { context ->
                            WebView(context).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                webViewClient = WebViewClient()
                                loadUrl("https://tronkong.live/")
                            }
                        }
                    )
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

// ---------- Neon line chart with pan & zoom ----------
@Composable
fun ProfitChart(data: List<Double>) {
    var scale by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    Box(Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(16.dp)).background(Color.Black.copy(alpha = 0.35f))
        .pointerInput(Unit) {
            detectTransformGestures { _, _, zoom, _ ->
                scale = (scale * zoom).coerceIn(1f, 8f)
            }
        }
        .pointerInput(Unit) {
            detectTransformGestures { change, _, _, _ ->
                panX += change.position.x - change.previousPosition.x
            }
        }
    ) {
        if (data.size < 2) {
            Text(if (Locale.getDefault().language == "fa") "با دکمه‌های برد و باخت، نتایج را ثبت کنید" else "Log results with WIN / LOSS buttons",
                color = Color.Gray, modifier = Modifier.align(Alignment.Center).padding(12.dp))
        } else {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width; val h = size.height
                val minV = data.min(); val maxV = data.max()
                val range = (maxV - minV).takeIf { it > 0.0 } ?: 1.0
                val step = w / (data.size - 1).coerceAtLeast(1) * scale
                val off = panX.coerceIn(-(data.size - 1) * step + w, 0f)
                drawLine(Color(0xFF334455), Offset(0f, h - 20f), Offset(w, h - 20f), 2f)
                val path = Path()
                data.forEachIndexed { i, v ->
                    val x = i * step + off
                    val y = (h - 30f) - ((v - minV) / range * (h - 60f)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, Brush.linearGradient(listOf(NeonCyan, NeonPurple, NeonPink)),
                    style = Stroke(width = 4f, cap = StrokeCap.Round))
            }
        }
    }
}
