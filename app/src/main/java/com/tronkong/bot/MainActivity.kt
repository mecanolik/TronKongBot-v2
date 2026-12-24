package com.tronkong.bot

import android.content.Context
import android.os.Bundle
import android.webkit.JavascriptInterface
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
        p.getString("bal", "100") ?: "100",
        p.getString("base", "0") ?: "0",
        p.getInt("st", 0).toString(),
        p.getString("tp", "105") ?: "105",
        p.getString("sl", "90") ?: "90",
        p.getString("tg", "2") ?: "2",
        p.getString("h", "") ?: ""
    )
}

@Composable
fun NeonBackground() {
    val tr = rememberInfiniteTransition(label = "bg")
    val t by tr.animateFloat(
        0f, (2 * Math.PI).toFloat(),
        infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "t"
    )
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Bg)
        fun blob(cx: Float, cy: Float, r: Float, c: Color) = drawCircle(
            Brush.radialGradient(
                listOf(c, c.copy(alpha = 0.3f), Color.Transparent),
                center = Offset(cx, cy), radius = r
            ),
            radius = r, center = Offset(cx, cy)
        )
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
    Column(
        mod.clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Cyan.copy(alpha = 0.6f), Purple.copy(alpha = 0.6f), Pink.copy(alpha = 0.5f))
                ),
                RoundedCornerShape(24.dp)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
fun Splash(onDone: () -> Unit) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        a.animateTo(1f, tween(2500))
        delay(2500)
        onDone()
    }
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color.Black, Color(0xFF14101F), Color.Black))
        ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "MECANOLIK",
                color = Yellow.copy(alpha = a.value),
                fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                style = TextStyle(shadow = Shadow(Orange, blurRadius = 40f))
            )
            Spacer(Modifier.height(8.dp))
            Text("TRONKONG BOT", color = Orange.copy(alpha = a.value * 0.8f), fontSize = 14.sp)
        }
    }
}

@Composable
fun TronKongApp() {
    var splash by remember { mutableStateOf(true) }
    if (splash) {
        Splash { splash = false }
        return
    }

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
    var scanResult by remember { mutableStateOf("") }

    val history = remember { mutableStateListOf<Double>() }

    LaunchedEffect(Unit) {
        l[6].split(",").filter { it.isNotBlank() }
            .forEach { it.toDoubleOrNull()?.let { v -> history.add(v) } }
        if (history.isEmpty()) history.add(balance)
        if (base <= 0.0) base = balance * 0.005
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, primary = Cyan, secondary = Purple
    )) {
        Box(Modifier.fillMaxSize()) {
            NeonBackground()
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("TRONKONG BOT", style = MaterialTheme.typography.headlineSmall, color = Cyan)
                    TextButton(onClick = { en = !en }) { Text(if (en) "فارسی" else "English") }
                }

                GlassPanel {
                    Text(
                        if (en) "Strategy Settings" else "تنظیمات استراتژی",
                        color = Purple, style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedTextField(
                        balTxt, { balTxt = it },
                        label = { Text(if (en) "Balance" else "موجودی") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        tgTxt, { tgTxt = it },
                        label = { Text(if (en) "Target Multiplier" else "ضریب هدف") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        tpTxt, { tpTxt = it },
                        label = { Text(if (en) "Take Profit (%)" else "حد سود (%)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        slTxt, { slTxt = it },
                        label = { Text(if (en) "Stop Loss (%)" else "حد ضرر (%)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "${if (en) "Base bet" else "مبلغ پایه"}: ${"%.6f".format(Locale.US, base)}",
                        color = Cyan
                    )
                    Text(
                        "${if (en) "Current stage" else "مرحله فعلی"}: ${stage + 1} / 10",
                        color = Color.White
                    )
                    Text("Multipliers: ${Mults.joinToString(" - ")}", color = Color.LightGray)
                    Button(
                        onClick = {
                            balance = balTxt.toDoubleOrNull() ?: 0.0
                            base = balance * 0.005
                            stage = 0
                            history.clear()
                            history.add(balance)
                            store.save(balance, base, stage, tpTxt, slTxt, tgTxt, history.joinToString(","))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (en) "Reset Strategy" else "شروع مجدد استراتژی") }
                }

                GlassPanel {
                    Text(
                        if (en) "Element Scanner" else "اسکنر عناصر صفحه",
                        color = Pink, style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        if (en) "Open Limbo page, then tap Scan."
                        else "صفحه Limbo را باز کن، سپس اسکن را بزن.",
                        color = Color.LightGray, fontSize = 12.sp
                    )
                    Button(
                        onClick = { scanResult = "" },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (en) "Clear Report" else "پاک کردن گزارش") }
                    if (scanResult.isNotEmpty()) {
                        Text(scanResult, color = Cyan, fontSize = 10.sp)
                    }
                }

                GlassPanel {
                    Text(
                        if (en) "Browser" else "مرورگر",
                        color = Purple, style = MaterialTheme.typography.titleMedium
                    )
                    val webRef = remember { mutableStateOf<WebView?>(null) }
                    AndroidView(
                        modifier = Modifier.fillMaxWidth().height(420.dp),
                        factory = { c ->
                            WebView(c).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                webViewClient = object : WebViewClient() {
                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        val script = """
                                            (function() {
                                                const r = { buttons: [], inputs: [], texts: [] };
                                                document.querySelectorAll('button, [role="button"]').forEach(function(b) {
                                                    r.buttons.push({ text: (b.innerText||'').trim().substring(0,30), id: b.id||'', cls: b.className||'', disabled: !!b.disabled });
                                                });
                                                document.querySelectorAll('input').forEach(function(i) {
                                                    r.inputs.push({ type: i.type||'', id: i.id||'', cls: i.className||'', value: i.value||'', ph: i.placeholder||'' });
                                                });
                                                document.querySelectorAll('[class*="balance"],[class*="result"],[class*="multiplier"]').forEach(function(t) {
                                                    r.texts.push({ text: (t.innerText||'').trim().substring(0,40), cls: t.className||'' });
                                                });
                                                Android.reportElements(JSON.stringify(r));
                                            })();
                                        """.trimIndent()
                                        view?.evaluateJavascript(script, null)
                                    }
                                }
                                addJavascriptInterface(object {
                                    @JavascriptInterface
                                    fun reportElements(json: String) {
                                        scanResult = json
                                    }
                                }, "Android")
                                loadUrl("https://tronkong.live/limbo")
                                webRef.value = this
                            }
                        }
                    )
                }

                Text(
                    if (en) "Prototype only - no real bets are placed."
                    else "این نسخه پیش‌نمایش است و شرط واقعی ثبت نمی‌کند.",
                    color = Orange, fontSize = 11.sp
                )
            }
        }
    }
}                                      texts: []
                                                };
                                                
                                                // اسکن دکمه‌ها
                                                document.querySelectorAll('button').forEach(b => {
                                                    result.buttons.push({
                                                        text: b.innerText.trim().substring(0, 30),
                                                        id: b.id || '',
                                                        className: b.className || '',
                                                        disabled: b.disabled || false
                                                    });
                                                });
                                                
                                                // اسکن فیلدهای ورودی
                                                document.querySelectorAll('input').forEach(i => {
                                                    result.inputs.push({
                                                        type: i.type || '',
                                                        id: i.id || '',
                                                        className: i.className || '',
                                                        value: i.value || '',
                                                        placeholder: i.placeholder || ''
                                                    });
                                                });
                                                
                                                // اسکن متن‌های مهم
                                                document.querySelectorAll('div, span, p').forEach(t => {
                                                    if (t.className.includes('balance') || t.className.includes('result') || t.className.includes('multiplier')) {
                                                        result.texts.push({
                                                            text: t.innerText.trim().substring(0, 50),
                                                            className: t.className || ''
                                                        });
                                                    }
                                                });
                                                
                                                Android.reportElements(JSON.stringify(result));
                                            })();
                                        """.trimIndent()
                                        evaluateJavascript(scanScript, null)
                                    }
                                }
                                addJavascriptInterface(object {
                                    @android.webkit.JavascriptInterface
                                    fun reportElements(json: String) {
                                        runOnUiThread {
                                            scanResult = json
                                        }
                                    }
                                }, "Android")
                                loadUrl("https://tronkong.live/limbo")
                            }
                        }
                    )
                }
                
                Text(if (en) "Experimental version - Scanning only" else "نسخه آزمایشی - فقط اسکن عناصر", 
                    color = Orange, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
