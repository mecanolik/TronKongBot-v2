package com.tronkong.bot

import android.content.Context
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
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
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)),
        label = "t"
    )
    Canvas(Modifier.fillMaxSize()) {
        drawRect(NeonBlack)
        fun blob(cx: Float, cy: Float, r: Float, color: Color) {
            drawCircle(
                brush = Brush.radialGradient(
                    0f to color,
                    0.7f to color.copy(alpha = 0.35f),
                    1f to Color.Transparent,
                    center = Offset(cx, cy),
                    radius = r
                ),
                radius = r,
                center = Offset(cx, cy)
            )
        }
        val w = size.width
        val h = size.height
        blob(w * (0.5f + 0.35f * sin(t)), h * (0.3f + 0.2f * cos(t)), h * 0.75f, NeonPurple.copy(alpha = 0.5f))
        blob(w * (0.5f + 0.4f * cos(t * 0.8f + 2f)), h * (0.7f + 0.2f * sin(t * 0.8f)), h * 0.7f, NeonBlue.copy(alpha = 0.45f))
        blob(w * (0.5f + 0.45f * sin(t * 0.6f + 4f)), h * (0.5f + 0.35f * cos(t * 0.6f + 1f)), h * 0.6f, NeonPink.copy(alpha = 0.3f))
        blob(w * (0.5f + 0.3f * cos(t * 1.1f + 1f)), h * (0.2f + 0.5f * sin(t * 0.9f + 3f)), h * 0.5f, NeonCyan.copy(alpha = 0.25f))
    }
}

// ---------- Glass panel ----------
@Composable
fun GlassPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val borderBrush = Brush.linearGradient(
        listOf(
            NeonCyan.copy(alpha = 0.6f),
            NeonPurple.copy(alpha = 0.6f),
            NeonPink.copy(alpha = 0.5f)
        )
    )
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
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        alpha.animateTo(1f, tween(2500))
        delay(5000)
        onDone()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.Black, Color(0xFF14101F), Color.Black))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "MECANOLIK",
                color = NeonYellow.copy(alpha = alpha.value),
                fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                style = TextStyle(shadow = Shadow(color = NeonOrange, blurRadius = 30f))
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "presents TRONKONG BOT",
                color = NeonOrange.copy(alpha = alpha.value * 0.8f),
                fontSize = 13.sp
            )
        }
    }
}

// ---------- Profit / Loss chart with pan and zoom ----------
@Composable
fun ProfitChart(history: List<Double>, startBalance: Double, english: Boolean) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    Box(
        Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.35f))
    ) {
        if (history.size < 2) {
            Text(
                if (english) "Record at least 2 results to see the chart."
                else "برای دیدن نمودار حداقل دو نتیجه ثبت کن.",
                color = Color.LightGray,
                modifier = Modifier.align(Alignment.Center).padding(12.dp)
            )
        } else {
            val minV = history.minOrNull() ?: 0.0
            val maxV = history.maxOrNull() ?: 1.0
            val range = max(1e-9, maxV - minV)
            Canvas(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 10f)
                            offsetX += pan.x
                        }
                    }
            ) {
                val n = history.size
                val w = size.width
                val fullW = w * scale
                val stepX = if (n > 1) fullW / (n - 1) else fullW
                val minOff = 0f.coerceAtMost(w - fullW)
                val off = offsetX.coerceIn(minOff, 0f)
                fun y(v: Double): Float {
                    val frac = ((v - minV) / range).toFloat()
                    return size.height * 0.95f - frac * size.height * 0.9f
                }
                val zeroY = y(startBalance)
                drawLine(Color.Gray.copy(alpha = 0.5f), Offset(0f, zeroY), Offset(w, zeroY), 1f)
                val path = Path()
                for (i in 0 until n) {
                    val x = i * stepX + off
                    val yy = y(history[i])
                    if (i == 0) path.moveTo(x, yy) else path.lineTo(x, yy)
                }
                drawPath(path, NeonCyan, style = Stroke(width = 6f, cap = StrokeCap.Round))
            }
        }
    }
}

// ---------- Main app ----------
@Composable
fun TronKongApp() {
    var showSplash by remember { mutableStateOf(true) }
    if (showSplash) {
        SplashScreen(onDone = { showSplash = false })
    } else {
        MainScreen()
    }
}

@Composable
fun MainScreen() {
    val context = LocalContext.current
    val store = remember { Store(context) }
    val loaded = remember { store.load() }

    var english by remember { mutableStateOf(false) }
    var balanceText by remember { mutableStateOf(loaded[0]) }
    var balance by remember { mutableStateOf(loaded[0].toDoubleOrNull() ?: 100.0) }
    var base by remember { mutableStateOf(loaded[1].toDoubleOrNull() ?: 0.0) }
    var stage by remember { mutableIntStateOf(loaded[2].toIntOrNull() ?: 0) }
    var tp by remember { mutableStateOf(loaded[3]) }
    var sl by remember { mutableStateOf(loaded[4]) }
    var target by remember { mutableStateOf(loaded[5]) }
    var stoppedMsg by remember { mutableStateOf<String?>(null) }

    val history = remember {
        mutableStateListOf<Double>().apply {
            val h = loaded[6]
            if (h.isNotEmpty()) h.split(",").forEach { it.toDoubleOrNull()?.let { v -> add(v) } }
            if (isEmpty()) add(loaded[0].toDoubleOrNull() ?: 100.0)
        }
    }
    val startBalance = history.firstOrNull() ?: balance
    val multipliers = listOf(1, 1, 1, 1, 2, 2, 4, 4, 8, 8)
    val bet = base * multipliers[stage]
    val floor = startBalance * (1.0 - (sl.toDoubleOrNull() ?: 0.0) / 100.0)

    LaunchedEffect(balance, base, stage, tp, sl, target, history.size) {
        store.save(balance, base, stage, tp, sl, target, history.toList())
    }

    val labels = if (english)
        listOf("Dashboard", "Initial balance", "Target multiplier", "Take profit (%)", "Stop loss (%)",
            "Base bet", "Current stage", "Next bet", "Reset strategy", "Browser", "WIN", "LOSS",
            "Profit / Loss chart", "Strategy preview only - no real bets are placed.",
            "Strategy stopped", "Floor balance")
    else
        listOf("داشبورد", "موجودی اولیه", "ضریب هدف", "حد سود (%)", "حد ضرر (%)",
            "مبلغ پایه", "مرحله فعلی", "شرط بعدی", "شروع مجدد استراتژی", "مرورگر", "برد", "باخت",
            "نمودار سود و زیان", "این نسخه صرفاً شبیه‌ساز است و شرط واقعی ثبت نمی‌کند.",
            "استراتژی متوقف شد", "کف موجودی")

    val onWin: () -> Unit = {
        val t = target.toDoubleOrNull()
        if (t != null && t > 1.0) {
            val b = base * multipliers[stage]
            balance += b * (t - 1.0)
            balanceText = String.format(Locale.US, "%.6f", balance)
            stage = 0
            base = balance * 0.005
            history.add(balance)
            val tpV = tp.toDoubleOrNull() ?: 0.0
            if (tpV > 0 && balance >= startBalance * (1 + tpV / 100)) {
                stoppedMsg = if (english) "Take profit reached - strategy stopped."
                else "حد سود رسید - استراتژی متوقف شد."
            }
        }
    }

    val onLoss: () -> Unit = {
        val b = base * multipliers[stage]
        if (balance - b < floor) {
            stoppedMsg = if (english) "Stop loss: next bet would break the floor - stopped."
            else "حد ضرر: شرط بعدی موجودی را از کف پایین می‌برد - متوقف شد."
        } else {
            balance -= b
            balanceText = String.format(Locale.US, "%.6f", balance)
            if (stage >= 9) {
                stage = 0
                base = balance * 0.005
            } else {
                stage += 1
            }
            history.add(balance)
        }
    }

    val onReset: () -> Unit = {
        base = balance * 0.005
        stage = 0
        history.clear()
        history.add(balance)
        stoppedMsg = null
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = NeonBlack,
            surface = NeonBlack,
            primary = NeonCyan,
            secondary = NeonPurple
        )
    ) {
        Box(Modifier.fillMaxSize()) {
            NeonBackground()
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
Text(
    "TRONKONG BOT",
    style = MaterialTheme.typography.headlineSmall,
    color = NeonCyan
)
                    )
                    TextButton(onClick = { english = !english }) {
                        Text(if (english) "فارسی" else "English", color = NeonPink)
                    }
                }

                // Strategy settings - glass panel
                GlassPanel {
                    Text(labels[0], color = NeonPurple, style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        balanceText,
                        { balanceText = it; it.toDoubleOrNull()?.let { v -> balance = v } },
                        label = { Text(labels[1]) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(target, { target = it }, label = { Text(labels[2]) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(tp, { tp = it }, label = { Text(labels[3]) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(sl، { sl = it }، label = { Text(labels[4]) }، modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = onReset,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                    ) { Text(labels[8], color = Color.White) }
                }

                // Live status - glass panel
                GlassPanel {
                    Text("${labels[5]}: ${String.format(Locale.US, "%.6f", base)}", color = NeonCyan)
                    Text("${labels[6]}: ${stage + 1} / 10", color = Color.White)
                    Text("${labels[7]}: ${String.format(Locale.US, "%.6f", bet)}", color = NeonYellow)
                    Text("Multipliers: ${multipliers.joinToString(" - ")}", color = Color.LightGray)
                    Text("${labels[15]}: ${String.format(Locale.US, "%.6f", floor)}", color = NeonPink)
                    if (stoppedMsg != null) {
                        Text(stoppedMsg!!, color = NeonPink, fontWeight = FontWeight.Bold)
                    }
                }

                // Manual result buttons
                GlassPanel {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onWin,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20))
                        ) { Text(labels[10], color = Color.White) }
                        Button(
                            onClick = onLoss,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7F1D1D))
                        ) { Text(labels[11], color = Color.White) }
                    }
                }

                // Profit / Loss chart
                GlassPanel {
                    Text(labels[12], color = NeonPurple, style = MaterialTheme.typography.titleMedium)
                    ProfitChart(history.toList(), startBalance, english)
                }

                // Browser
                Text(labels[9], color = NeonPurple, style = MaterialTheme.typography.titleMedium)
                GlassPanel {
                    AndroidView(
                        modifier = Modifier.fillMaxWidth().height(440.dp),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                webViewClient = WebViewClient()
                                loadUrl("https://tronkong.live/")
                            }
                        }
                    )
                }

                Text(labels[13], color = NeonOrange)
            }
        }
    }
}
