package com.tronkong.bot

import android.content.Context
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Paint as NativePaint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import kotlinx.coroutines.delay
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

private val stageFactors = listOf(1, 1, 1, 1, 2, 2, 4, 4, 8, 8)
private val chartFrames = listOf(1, 5, 15, 50, 100, 500, 1500, 3000)
private const val ALL_FRAMES = -1
private const val INITIAL_DEMO_BANKROLL = 100.0
private const val HOUSE_EDGE = 0.01

private data class Palette(
    val background: Color,
    val card: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val secondary: Color,
    val win: Color,
    val loss: Color,
    val grid: Color
)

private val darkPalette = Palette(
    background = Color(0xFF080B14),
    card = Color(0xE8171D2D),
    text = Color(0xFFF3F5FF),
    muted = Color(0xFFA8B0C7),
    accent = Color(0xFF00E5FF),
    secondary = Color(0xFFB44CFF),
    win = Color(0xFF42E6A4),
    loss = Color(0xFFFF5C7A),
    grid = Color(0xFF354054)
)

private val lightPalette = Palette(
    background = Color(0xFFF3F5FB),
    card = Color(0xF9FFFFFF),
    text = Color(0xFF1A2030),
    muted = Color(0xFF697386),
    accent = Color(0xFF087FCE),
    secondary = Color(0xFF7541C8),
    win = Color(0xFF11865B),
    loss = Color(0xFFD23B59),
    grid = Color(0xFFD9DFEA)
)

private data class BetRecord(
    val nonce: Long,
    val timeMillis: Long,
    val stage: Int,
    val wager: Double,
    val target: Double,
    val resultMultiplier: Double,
    val profit: Double,
    val balanceBefore: Double,
    val balanceAfter: Double,
    val won: Boolean,
    val recharged: Boolean
)

private class DemoStore(context: Context) {
    private val prefs = context.getSharedPreferences("tronkong_demo_limbo", Context.MODE_PRIVATE)
    private val historyDb = BetHistoryDb(context)

    fun seed(): String = prefs.getString("seed", null) ?: createSeed().also {
        prefs.edit().putString("seed", it).apply()
    }

    fun loadBalance() = prefs.getString("balance", "100")?.toDoubleOrNull() ?: 100.0
    fun loadBase() = prefs.getString("base", "0.5")?.toDoubleOrNull() ?: 0.5
    fun loadStage() = prefs.getInt("stage", 0).coerceIn(0, 9)
    fun loadNonce() = prefs.getLong("nonce", 0L).coerceAtLeast(0L)
    fun loadTarget() = prefs.getString("target", "2") ?: "2"
    fun loadTakeProfit() = prefs.getString("take_profit", "105") ?: "105"
    fun loadStopLoss() = prefs.getString("stop_loss", "90") ?: "90"
    fun loadLightTheme() = prefs.getBoolean("light_theme", false)

    fun saveSettings(target: String, takeProfit: String, stopLoss: String, lightTheme: Boolean) {
        prefs.edit()
            .putString("target", target)
            .putString("take_profit", takeProfit)
            .putString("stop_loss", stopLoss)
            .putBoolean("light_theme", lightTheme)
            .apply()
    }

    fun saveGame(balance: Double, base: Double, stage: Int, nonce: Long) {
        prefs.edit()
            .putString("balance", balance.toString())
            .putString("base", base.toString())
            .putInt("stage", stage)
            .putLong("nonce", nonce)
            .apply()
    }

    fun saveBet(record: BetRecord) = historyDb.insert(record)
    fun loadHistory(): List<BetRecord> = historyDb.readAll()

    fun resetDemo() {
        prefs.edit()
            .putString("balance", INITIAL_DEMO_BANKROLL.toString())
            .putString("base", (INITIAL_DEMO_BANKROLL * 0.005).toString())
            .putInt("stage", 0)
            .apply()
    }

    fun commitment(seed: String): String = sha256(seed)

    companion object {
        fun createSeed(): String {
            val bytes = ByteArray(32)
            SecureRandom().nextBytes(bytes)
            return bytes.joinToString("") { "%02x".format(Locale.US, it) }
        }

        private fun sha256(value: String): String =
            MessageDigest.getInstance("SHA-256")
                .digest(value.toByteArray(StandardCharsets.UTF_8))
                .joinToString("") { "%02x".format(Locale.US, it) }
    }
}

private class BetHistoryDb(context: Context) :
    SQLiteOpenHelper(context, "tronkong_demo_history.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE bets (
                nonce INTEGER PRIMARY KEY,
                timeMillis INTEGER NOT NULL,
                stage INTEGER NOT NULL,
                wager REAL NOT NULL,
                target REAL NOT NULL,
                resultMultiplier REAL NOT NULL,
                profit REAL NOT NULL,
                balanceBefore REAL NOT NULL,
                balanceAfter REAL NOT NULL,
                won INTEGER NOT NULL,
                recharged INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun insert(record: BetRecord) {
        val values = ContentValues().apply {
            put("nonce", record.nonce)
            put("timeMillis", record.timeMillis)
            put("stage", record.stage)
            put("wager", record.wager)
            put("target", record.target)
            put("resultMultiplier", record.resultMultiplier)
            put("profit", record.profit)
            put("balanceBefore", record.balanceBefore)
            put("balanceAfter", record.balanceAfter)
            put("won", if (record.won) 1 else 0)
            put("recharged", if (record.recharged) 1 else 0)
        }
        writableDatabase.insertWithOnConflict("bets", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun readAll(): List<BetRecord> {
        val result = mutableListOf<BetRecord>()
        readableDatabase.query("bets", null, null, null, null, null, "nonce ASC").use { cursor ->
            while (cursor.moveToNext()) {
                result += BetRecord(
                    nonce = cursor.getLong(cursor.getColumnIndexOrThrow("nonce")),
                    timeMillis = cursor.getLong(cursor.getColumnIndexOrThrow("timeMillis")),
                    stage = cursor.getInt(cursor.getColumnIndexOrThrow("stage")),
                    wager = cursor.getDouble(cursor.getColumnIndexOrThrow("wager")),
                    target = cursor.getDouble(cursor.getColumnIndexOrThrow("target")),
                    resultMultiplier = cursor.getDouble(cursor.getColumnIndexOrThrow("resultMultiplier")),
                    profit = cursor.getDouble(cursor.getColumnIndexOrThrow("profit")),
                    balanceBefore = cursor.getDouble(cursor.getColumnIndexOrThrow("balanceBefore")),
                    balanceAfter = cursor.getDouble(cursor.getColumnIndexOrThrow("balanceAfter")),
                    won = cursor.getInt(cursor.getColumnIndexOrThrow("won")) != 0,
                    recharged = cursor.getInt(cursor.getColumnIndexOrThrow("recharged")) != 0
                )
            }
        }
        return result
    }
}

private fun limboResult(seed: String, nonce: Long): Double {
    val key = seed.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    val hmac = Mac.getInstance("HmacSHA256")
    hmac.init(SecretKeySpec(key, "HmacSHA256"))
    val digest = hmac.doFinal("tronkong-demo-limbo:$nonce".toByteArray(StandardCharsets.UTF_8))
    val random53 = ByteBuffer.wrap(digest, 0, 8).long.ushr(11)
    val randomUnit = random53.toDouble() / 9_007_199_254_740_992.0
    val raw = (1.0 - HOUSE_EDGE) / (1.0 - randomUnit)
    return max(1.0, floor(min(raw, 100_000.0) * 100.0) / 100.0)
}

@Composable
fun DemoLimboApp() {
    val context = LocalContext.current
    val store = remember { DemoStore(context) }
    val seed = remember { store.seed() }
    val paletteState = remember { mutableStateOf(if (store.loadLightTheme()) lightPalette else darkPalette) }
    val palette = paletteState.value
    val english = remember { mutableStateOf(false) }
    val targetText = remember { mutableStateOf(store.loadTarget()) }
    val takeProfitText = remember { mutableStateOf(store.loadTakeProfit()) }
    val stopLossText = remember { mutableStateOf(store.loadStopLoss()) }
    val balance = remember { mutableStateOf(store.loadBalance()) }
    val baseBet = remember { mutableStateOf(store.loadBase()) }
    val stage = remember { mutableIntStateOf(store.loadStage()) }
    val nonce = remember { mutableStateOf(store.loadNonce()) }
    val history = remember { mutableStateListOf<BetRecord>().apply { addAll(store.loadHistory()) } }
    val autoRunning = remember { mutableStateOf(false) }
    val lineChart = remember { mutableStateOf(true) }
    val selectedFrame = remember { mutableIntStateOf(100) }
    val chartOffset = remember { mutableIntStateOf(0) }
    val statusText = remember { mutableStateOf("") }
    val showResetDialog = remember { mutableStateOf(false) }

    val en = english.value
    val light = palette == lightPalette

    fun saveState() {
        store.saveSettings(targetText.value, takeProfitText.value, stopLossText.value, light)
        store.saveGame(balance.value, baseBet.value, stage.intValue, nonce.value)
    }

    fun stopFor(message: String): Boolean {
        statusText.value = message
        autoRunning.value = false
        return true
    }

    fun placeDemoBet(): Boolean {
        val target = targetText.value.toDoubleOrNull()
        val takeProfit = takeProfitText.value.toDoubleOrNull()
        val stopLoss = stopLossText.value.toDoubleOrNull()
        if (target == null || !target.isFinite() || target < 1.01) {
            return stopFor(if (en) "Target must be at least 1.01x." else "ضریب هدف باید حداقل ۱٫۰۱ باشد.")
        }
        if (takeProfit == null || !takeProfit.isFinite() || takeProfit < 0.0 ||
            stopLoss == null || !stopLoss.isFinite() || stopLoss < 0.0
        ) {
            return stopFor(if (en) "Enter valid non-negative balance limits." else "حدهای موجودی را به‌درستی وارد کن.")
        }
        if (takeProfit > 0.0 && balance.value >= takeProfit) {
            return stopFor(if (en) "Take-profit balance reached; auto mode stopped." else "حد سود موجودی رسیده؛ اجرای خودکار متوقف شد.")
        }
        if (stopLoss > 0.0 && balance.value <= stopLoss) {
            return stopFor(if (en) "Stop-loss balance reached; auto mode stopped." else "حد ضرر موجودی رسیده؛ اجرای خودکار متوقف شد.")
        }

        val originalStage = stage.intValue
        val balanceBefore = balance.value
        val factor = stageFactors[originalStage]
        val requestedWager = baseBet.value * factor
        if (!requestedWager.isFinite() || requestedWager <= 0.0 || balance.value <= 0.0) {
            return stopFor(if (en) "Invalid stake or empty demo balance." else "مبلغ شرط نامعتبر است یا موجودی دمو تمام شده.")
        }
        val wager = min(requestedWager, balance.value)
        if (stopLoss > 0.0 && balance.value - wager < stopLoss) {
            return stopFor(if (en) "Next losing bet could cross stop loss; no bet was made." else "باخت شرط بعدی از حد ضرر عبور می‌کند؛ شرط ثبت نشد.")
        }

        val betNonce = nonce.value + 1L
        val roll = limboResult(seed, betNonce)
        val won = roll >= target
        val profit = if (won) wager * (target - 1.0) else -wager
        var newBalance = balance.value + profit
        var recharged = false
        var nextStage = stage.intValue
        var nextBase = baseBet.value
        if (won) {
            nextStage = 0
            nextBase = newBalance * 0.005
        } else if (originalStage == stageFactors.lastIndex) {
            nextStage = 0
            nextBase = newBalance * 0.005
        } else {
            nextStage++
        }

        if (newBalance <= 0.0) {
            newBalance = INITIAL_DEMO_BANKROLL
            nextStage = 0
            nextBase = INITIAL_DEMO_BANKROLL * 0.005
            recharged = true
        }

        nonce.value = betNonce
        balance.value = newBalance
        stage.intValue = nextStage
        baseBet.value = nextBase
        history.add(
            BetRecord(
                nonce = betNonce,
                timeMillis = System.currentTimeMillis(),
                stage = originalStage,
                wager = wager,
                target = target,
                resultMultiplier = roll,
                profit = profit,
                balanceBefore = balanceBefore,
                balanceAfter = newBalance,
                won = won,
                recharged = recharged
            )
        )
        store.saveBet(history.last())
        statusText.value = when {
            recharged -> if (en) "Demo bankroll depleted — recharged to \$100." else "سرمایهٔ دمو تمام شد؛ ۱۰۰ دلار دمو شارژ شد."
            won -> if (en) "Win at ${formatMultiplier(roll)}x — cycle restarted." else "برد با ضریب ${formatMultiplier(roll)}؛ چرخه از نو شروع شد."
            else -> if (en) "Loss at ${formatMultiplier(roll)}x." else "باخت با ضریب ${formatMultiplier(roll)}."
        }
        saveState()

        if (takeProfit > 0.0 && balance.value >= takeProfit) {
            return stopFor(if (en) "Take-profit balance reached; auto mode stopped." else "حد سود موجودی رسیده؛ اجرای خودکار متوقف شد.")
        }
        if (stopLoss > 0.0 && balance.value <= stopLoss) {
            return stopFor(if (en) "Stop-loss balance reached; auto mode stopped." else "حد ضرر موجودی رسیده؛ اجرای خودکار متوقف شد.")
        }
        return false
    }

    LaunchedEffect(autoRunning.value) {
        while (autoRunning.value) {
            if (placeDemoBet()) break
            delay(700)
        }
    }

    val colorScheme = if (light) {
        lightColorScheme(
            primary = palette.accent,
            secondary = palette.secondary,
            background = palette.background,
            surface = palette.card,
            onBackground = palette.text,
            onSurface = palette.text
        )
    } else {
        darkColorScheme(
            primary = palette.accent,
            secondary = palette.secondary,
            background = palette.background,
            surface = palette.card,
            onBackground = palette.text,
            onSurface = palette.text
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides if (en) LayoutDirection.Ltr else LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography(
                headlineSmall = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.2.sp
                ),
                titleMedium = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.15.sp
                ),
                bodyMedium = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.SansSerif,
                    letterSpacing = 0.1.sp
                )
            )
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(palette.background, palette.secondary.copy(alpha = if (light) 0.08f else 0.16f), palette.background)
                        )
                    )
            ) {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("TRONKONG LIMBO", color = palette.accent, style = MaterialTheme.typography.headlineSmall)
                            Text(if (en) "OFFLINE DEMO • NO REAL MONEY" else "شبیه‌ساز آفلاین • بدون پول واقعی", color = palette.muted, fontSize = 11.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { english.value = !en }) {
                                Text(if (en) "فارسی" else "EN", color = palette.accent)
                            }
                            TextButton(onClick = {
                                paletteState.value = if (light) darkPalette else lightPalette
                                store.saveSettings(targetText.value, takeProfitText.value, stopLossText.value, !light)
                            }) {
                                Text(if (light) "☾" else "☼", color = palette.secondary, fontSize = 20.sp)
                            }
                        }
                    }

                    GlassCard(palette) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(if (en) "Demo bankroll" else "سرمایهٔ دمو", color = palette.muted, fontSize = 13.sp)
                                Text("\$" + formatMoney(balance.value), color = palette.text, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(if (en) "GLOBAL NONCE" else "نانس کل", color = palette.muted, fontSize = 11.sp)
                                Text("#${nonce.value}", color = palette.accent, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Divider(color = palette.grid)
                        Text(
                            "${if (en) "Current stage" else "مرحلهٔ فعلی"}: ${stage.intValue + 1}/10   •   ${if (en) "Base" else "پایه"} \$${formatMoney(baseBet.value)}   •   ×${stageFactors[stage.intValue]}",
                            color = palette.secondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    GlassCard(palette) {
                        SectionTitle(if (en) "Strategy & limits" else "استراتژی و حدها", palette)
                        NumberInput(
                            value = targetText.value,
                            onValueChange = { targetText.value = it; saveState() },
                            label = if (en) "Target multiplier (x)" else "ضریب هدف (×)"
                        )
                        NumberInput(
                            value = takeProfitText.value,
                            onValueChange = { takeProfitText.value = it; saveState() },
                            label = if (en) "Take-profit balance (\$, 0 = off)" else "موجودی حد سود (\$، صفر = خاموش)"
                        )
                        NumberInput(
                            value = stopLossText.value,
                            onValueChange = { stopLossText.value = it; saveState() },
                            label = if (en) "Stop-loss balance (\$, 0 = off)" else "موجودی حد ضرر (\$، صفر = خاموش)"
                        )
                        Text(
                            if (en) "Stake schedule: ${stageFactors.joinToString(" / ") { "${it}x" }}"
                            else "ضرایب مراحل: ${stageFactors.joinToString(" / ") { "${it}×" }}",
                            color = palette.muted,
                            fontSize = 12.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    statusText.value = ""
                                    autoRunning.value = !autoRunning.value
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (autoRunning.value) palette.loss else palette.accent,
                                    contentColor = if (autoRunning.value) Color.White else if (light) Color.White else Color(0xFF071018)
                                )
                            ) {
                                Text(
                                    if (autoRunning.value) {
                                        if (en) "Stop auto" else "توقف خودکار"
                                    } else {
                                        if (en) "Start auto demo" else "شروع شرط خودکار دمو"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            TextButton(onClick = { showResetDialog.value = true }) {
                                Text(if (en) "Reset" else "بازنشانی", color = palette.secondary)
                            }
                        }
                        if (statusText.value.isNotBlank()) {
                            Text(statusText.value, color = palette.secondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    GlassCard(palette) {
                        SectionTitle(if (en) "Balance chart" else "نمودار سرمایه", palette)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = lineChart.value,
                                onClick = { lineChart.value = true },
                                label = { Text(if (en) "Line" else "خطی") }
                            )
                            FilterChip(
                                selected = !lineChart.value,
                                onClick = { lineChart.value = false },
                                label = { Text(if (en) "Candles" else "کندل") }
                            )
                        }
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            (chartFrames + ALL_FRAMES).forEach { frame ->
                                FilterChip(
                                    selected = selectedFrame.intValue == frame,
                                    onClick = { selectedFrame.intValue = frame; chartOffset.intValue = 0 },
                                    label = { Text(if (frame == ALL_FRAMES) "All" else frame.toString(), fontSize = 11.sp) }
                                )
                            }
                        }
                        Text(
                            if (en) "Drag horizontally to inspect earlier bets." else "برای دیدن شرط‌های قدیمی‌تر، نمودار را افقی بکش.",
                            color = palette.muted,
                            fontSize = 11.sp
                        )
                        BalanceChart(
                            records = history,
                            frame = selectedFrame.intValue,
                            offset = chartOffset.intValue,
                            onOffsetChange = { chartOffset.intValue = it },
                            lineMode = lineChart.value,
                            palette = palette
                        )
                        Text(
                            if (en) "Vertical axis: demo balance • Horizontal axis: global bet nonce"
                            else "محور عمودی: سرمایهٔ دمو • محور افقی: نانس کل شرط",
                            color = palette.muted,
                            fontSize = 11.sp
                        )
                    }

                    GlassCard(palette) {
                        SectionTitle(if (en) "Bet history" else "تاریخچهٔ شرط‌ها", palette)
                        if (history.isEmpty()) {
                            Text(if (en) "No demo bets yet." else "هنوز شرط دمو ثبت نشده است.", color = palette.muted)
                        } else {
                            history.asReversed().take(100).forEach { record ->
                                HistoryRow(record, en, palette)
                                Divider(color = palette.grid.copy(alpha = 0.6f))
                            }
                            if (history.size > 100) {
                                Text(
                                    if (en) "Showing the latest 100 of ${history.size} records." else "۱۰۰ مورد آخر از ${history.size} شرط نمایش داده شده.",
                                    color = palette.muted,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    GlassCard(palette) {
                        SectionTitle(if (en) "Demo fairness seed" else "Seed بازی دمو", palette)
                        Text(if (en) "Local demo seed" else "Seed محلی دمو", color = palette.muted, fontSize = 12.sp)
                        Text(seed.chunked(8).joinToString(" "), color = palette.accent, fontSize = 10.sp, lineHeight = 15.sp)
                        Text(if (en) "SHA-256 commitment" else "هش تعهد SHA-256", color = palette.muted, fontSize = 12.sp)
                        Text(store.commitment(seed).chunked(8).joinToString(" "), color = palette.accent, fontSize = 10.sp, lineHeight = 15.sp)
                        Text(
                            if (en) "This offline demo uses a locally generated seed and HMAC-SHA256. It is not connected to any website and has no real-money betting."
                            else "این شبیه‌ساز آفلاین از seed محلی و HMAC-SHA256 استفاده می‌کند؛ به هیچ سایتی وصل نیست و شرط واقعی ندارد.",
                            color = palette.muted,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }

    if (showResetDialog.value) {
        AlertDialog(
            onDismissRequest = { showResetDialog.value = false },
            title = { Text(if (en) "Reset demo" else "بازنشانی دمو") },
            text = { Text(if (en) "Reset the demo balance and strategy stage to \$100? Bet history and global nonce will be kept." else "موجودی دمو و مرحلهٔ استراتژی به ۱۰۰ دلار بازنشانی شود؟ تاریخچه و نانس کل حفظ می‌شوند.") },
            confirmButton = {
                TextButton(onClick = {
                    autoRunning.value = false
                    balance.value = INITIAL_DEMO_BANKROLL
                    baseBet.value = INITIAL_DEMO_BANKROLL * 0.005
                    stage.intValue = 0
                    store.resetDemo()
                    saveState()
                    statusText.value = if (en) "Demo game reset." else "بازی دمو بازنشانی شد."
                    showResetDialog.value = false
                }) { Text(if (en) "Reset" else "بازنشانی", color = palette.loss) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog.value = false }) {
                    Text(if (en) "Cancel" else "انصراف")
                }
            },
            containerColor = palette.card,
            titleContentColor = palette.text,
            textContentColor = palette.muted
        )
    }
}

@Composable
private fun GlassCard(palette: Palette, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.card)
            .border(
                1.dp,
                Brush.linearGradient(listOf(palette.accent.copy(alpha = 0.55f), palette.secondary.copy(alpha = 0.55f))),
                RoundedCornerShape(22.dp)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
private fun SectionTitle(text: String, palette: Palette) {
    Text(text, color = palette.secondary, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun NumberInput(value: String, onValueChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = { incoming ->
            if (incoming.length <= 16 && incoming.all { it.isDigit() || it == '.' || it == ',' }) {
                onValueChange(incoming.replace(',', '.'))
            }
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun HistoryRow(record: BetRecord, english: Boolean, palette: Palette) {
    val formatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("#${record.nonce} • ${if (english) "Stage" else "مرحله"} ${record.stage + 1}", color = palette.text, fontWeight = FontWeight.Bold)
            Text(
                if (record.won) if (english) "WIN" else "برد" else if (english) "LOSS" else "باخت",
                color = if (record.won) palette.win else palette.loss,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            "${if (english) "Bet" else "شرط"} \$${formatMoney(record.wager)}  •  ${if (english) "Target" else "هدف"} ${formatMultiplier(record.target)}x  •  ${if (english) "Result" else "نتیجه"} ${formatMultiplier(record.resultMultiplier)}x",
            color = palette.muted,
            fontSize = 12.sp
        )
        Text(
            "${if (english) "P/L" else "سود/زیان"} ${if (record.profit >= 0.0) "+" else ""}\$${formatMoney(record.profit)}  •  ${if (english) "Balance" else "موجودی"} \$${formatMoney(record.balanceAfter)}",
            color = if (record.profit >= 0.0) palette.win else palette.loss,
            fontSize = 12.sp
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatter.format(Date(record.timeMillis)), color = palette.muted, fontSize = 10.sp)
            if (record.recharged) {
                Text(if (english) "Demo recharged" else "شارژ مجدد دمو", color = palette.secondary, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun BalanceChart(
    records: List<BetRecord>,
    frame: Int,
    offset: Int,
    onOffsetChange: (Int) -> Unit,
    lineMode: Boolean,
    palette: Palette
) {
    val stableRecords = records.toList()
    Canvas(
        Modifier.fillMaxWidth().height(250.dp)
            .pointerInput(frame, stableRecords.size) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val delta = (dragAmount.x / 14f).toInt()
                    if (delta != 0) {
                        val maxOffset = max(0, stableRecords.size - 1)
                        onOffsetChange((offset + delta).coerceIn(0, maxOffset))
                    }
                }
            }
    ) {
        val left = 64f
        val right = size.width - 12f
        val top = 14f
        val bottom = size.height - 28f
        val plotWidth = right - left
        val plotHeight = bottom - top
        drawRect(palette.card.copy(alpha = 0.5f))

        val visibleCount = if (frame == ALL_FRAMES) stableRecords.size else min(frame, stableRecords.size)
        val end = (stableRecords.size - offset).coerceAtLeast(0)
        val start = (end - visibleCount).coerceAtLeast(0)
        val visible = if (end > start) stableRecords.subList(start, end) else emptyList()

        if (visible.isEmpty()) {
            val paint = NativePaint().apply {
                color = palette.muted.toArgb()
                textSize = 13.sp.toPx()
                isAntiAlias = true
            }
            drawContext.canvas.nativeCanvas.drawText("No demo bets", left, size.height / 2f, paint)
            return@Canvas
        }

        val values = buildList {
            visible.forEach {
                add(it.balanceAfter)
                add(it.balanceBefore)
            }
        }
        val rawMin = values.minOrNull() ?: 0.0
        val rawMax = values.maxOrNull() ?: 1.0
        val span = max(rawMax - rawMin, 0.01)
        val minValue = max(0.0, rawMin - span * 0.12)
        val maxValue = rawMax + span * 0.12
        val range = max(maxValue - minValue, 0.01)
        fun y(value: Double) = bottom - ((value - minValue) / range * plotHeight).toFloat()

        val labelPaint = NativePaint().apply {
            color = palette.muted.toArgb()
            textSize = 10.sp.toPx()
            isAntiAlias = true
        }
        for (line in 0..4) {
            val fraction = line / 4f
            val yLine = top + plotHeight * fraction
            drawLine(palette.grid.copy(alpha = 0.65f), Offset(left, yLine), Offset(right, yLine), 1f)
            val value = maxValue - range * fraction
            drawContext.canvas.nativeCanvas.drawText(
                String.format(Locale.US, "%.2f", value),
                2f,
                yLine + labelPaint.textSize / 3f,
                labelPaint
            )
        }

        val perItem = plotWidth / visible.size.coerceAtLeast(1)
        if (lineMode) {
            val path = Path()
            visible.forEachIndexed { index, item ->
                val x = left + perItem * (index + 0.5f)
                val py = y(item.balanceAfter)
                if (index == 0) path.moveTo(x, py) else path.lineTo(x, py)
            }
            drawPath(path, palette.accent, style = Stroke(width = 3f))
            visible.forEachIndexed { index, item ->
                val x = left + perItem * (index + 0.5f)
                drawCircle(if (item.won) palette.win else palette.loss, radius = 3.2f, center = Offset(x, y(item.balanceAfter)))
            }
        } else {
            val candleWidth = min(12f, perItem * 0.65f).coerceAtLeast(2f)
            visible.forEachIndexed { index, item ->
                val x = left + perItem * (index + 0.5f)
                val open = if (item.recharged) 0.0 else item.balanceBefore
                val close = item.balanceAfter
                val color = if (item.won) palette.win else palette.loss
                drawLine(color, Offset(x, y(max(open, close))), Offset(x, y(min(open, close))), 2f)
                val bodyTop = min(y(open), y(close))
                val bodyBottom = max(y(open), y(close))
                drawRect(
                    color,
                    topLeft = Offset(x - candleWidth / 2f, bodyTop),
                    size = androidx.compose.ui.geometry.Size(candleWidth, max(bodyBottom - bodyTop, 2f))
                )
            }
        }

        val firstNonce = visible.first().nonce
        val lastNonce = visible.last().nonce
        drawContext.canvas.nativeCanvas.drawText("#$firstNonce", left, size.height - 5f, labelPaint)
        val lastLabel = "#$lastNonce"
        val labelWidth = labelPaint.measureText(lastLabel)
        drawContext.canvas.nativeCanvas.drawText(lastLabel, right - labelWidth, size.height - 5f, labelPaint)
    }
}

private fun formatMoney(value: Double): String = String.format(Locale.US, "%.2f", value)
private fun formatMultiplier(value: Double): String = String.format(Locale.US, "%.2f", value)
