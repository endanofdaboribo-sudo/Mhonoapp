package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AnalogMixerEngine
import com.example.audio.BiquadFilter
import com.example.audio.ChannelEqState
import com.example.ui.theme.ConsoleBgDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleHairline
import com.example.ui.theme.EqHighCyan
import com.example.ui.theme.EqLowCoral
import com.example.ui.theme.EqMidAmber
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SilkscreenMuted
import com.example.ui.theme.SilkscreenPrimary
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

/**
 * Interactive real-time 3-Band EQ Frequency Response Curve Canvas (20 Hz - 20 kHz, -18 dB - +18 dB).
 * Computes the EXACT magnitude transfer function |H(e^jw)| of the Low Shelf (100Hz),
 * Peaking Mid (1.2kHz), and High Shelf (10kHz) RBJ biquad filters.
 *
 * When [interactive] is true, users can directly drag the Low, Mid, and High nodes up/down on the graph!
 */
@Composable
fun EqCurveCanvas(
    eq: ChannelEqState,
    modifier: Modifier = Modifier,
    height: Dp = 188.dp,
    interactive: Boolean = true,
    onLowChange: ((Float) -> Unit)? = null,
    onMidChange: ((Float) -> Unit)? = null,
    onHighChange: ((Float) -> Unit)? = null,
    testTag: String? = "eq_curve_canvas",
) {
    val textMeasurer = rememberTextMeasurer()
    val sampleRate = AnalogMixerEngine.SAMPLE_RATE.toDouble()

    val currentEq by rememberUpdatedState(eq)
    val currentOnLow by rememberUpdatedState(onLowChange)
    val currentOnMid by rememberUpdatedState(onMidChange)
    val currentOnHigh by rememberUpdatedState(onHighChange)
    var activeBand by remember { mutableIntStateOf(-1) } // 0=Low, 1=Mid, 2=High

    val lowCoeffs = remember(eq.lowDb) {
        BiquadFilter.computeCoefficients(BiquadFilter.Type.LOW_SHELF, BiquadFilter.LOW_FREQ_HZ, BiquadFilter.LOW_Q, eq.lowDb.toDouble(), sampleRate)
    }
    val midCoeffs = remember(eq.midDb) {
        BiquadFilter.computeCoefficients(BiquadFilter.Type.PEAKING, BiquadFilter.MID_FREQ_HZ, BiquadFilter.MID_Q, eq.midDb.toDouble(), sampleRate)
    }
    val highCoeffs = remember(eq.highDb) {
        BiquadFilter.computeCoefficients(BiquadFilter.Type.HIGH_SHELF, BiquadFilter.HIGH_FREQ_HZ, BiquadFilter.HIGH_Q, eq.highDb.toDouble(), sampleRate)
    }

    val minFreq = 20.0
    val maxFreq = 20000.0
    val logRange = ln(maxFreq / minFreq)
    val minDbDisplay = -18.0
    val maxDbDisplay = 18.0

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(10.dp))
            .background(ConsoleBgDeep)
            .border(1.dp, ConsoleBorder, RoundedCornerShape(10.dp))
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .semantics {
                contentDescription = "Kurva EQ 3-Band. Low ${eq.lowDb.toInt()} dB, Mid ${eq.midDb.toInt()} dB, High ${eq.highDb.toInt()} dB"
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (interactive) {
                        Modifier.pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { startPos ->
                                    val padL = 32.dp.toPx()
                                    val padR = 14.dp.toPx()
                                    val plotW = (size.width - padL - padR).coerceAtLeast(1f)
                                    val xLow = padL + (ln(BiquadFilter.LOW_FREQ_HZ / minFreq) / logRange).toFloat() * plotW
                                    val xMid = padL + (ln(BiquadFilter.MID_FREQ_HZ / minFreq) / logRange).toFloat() * plotW
                                    val xHigh = padL + (ln(BiquadFilter.HIGH_FREQ_HZ / minFreq) / logRange).toFloat() * plotW
                                    val dLow = abs(startPos.x - xLow)
                                    val dMid = abs(startPos.x - xMid)
                                    val dHigh = abs(startPos.x - xHigh)
                                    activeBand = when {
                                        dLow <= dMid && dLow <= dHigh -> 0
                                        dMid <= dHigh -> 1
                                        else -> 2
                                    }
                                },
                                onDragEnd = { activeBand = -1 },
                                onDragCancel = { activeBand = -1 },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val padT = 14.dp.toPx()
                                    val padB = 22.dp.toPx()
                                    val plotH = (size.height - padT - padB).coerceAtLeast(1f)
                                    val dbDelta = (-dragAmount.y / plotH) * (maxDbDisplay - minDbDisplay).toFloat()
                                    when (activeBand) {
                                        0 -> currentOnLow?.invoke(
                                            (currentEq.lowDb + dbDelta).coerceIn(ChannelEqState.MIN_DB, ChannelEqState.MAX_DB)
                                        )
                                        1 -> currentOnMid?.invoke(
                                            (currentEq.midDb + dbDelta).coerceIn(ChannelEqState.MIN_DB, ChannelEqState.MAX_DB)
                                        )
                                        2 -> currentOnHigh?.invoke(
                                            (currentEq.highDb + dbDelta).coerceIn(ChannelEqState.MIN_DB, ChannelEqState.MAX_DB)
                                        )
                                    }
                                }
                            )
                        }
                    } else Modifier
                )
        ) {
            val padL = 32.dp.toPx()
            val padR = 14.dp.toPx()
            val padT = 14.dp.toPx()
            val padB = 22.dp.toPx()
            val plotW = (size.width - padL - padR).coerceAtLeast(1f)
            val plotH = (size.height - padT - padB).coerceAtLeast(1f)

            fun freqToX(freq: Double): Float = padL + (ln(freq / minFreq) / logRange).toFloat() * plotW
            fun dbToY(db: Double): Float {
                val frac = (maxDbDisplay - db) / (maxDbDisplay - minDbDisplay)
                return padT + frac.toFloat().coerceIn(0f, 1f) * plotH
            }

            // Horizontal dB grid lines
            val dbLines = listOf(-15.0, -9.0, -3.0, 0.0, 3.0, 9.0, 15.0)
            dbLines.forEach { db ->
                val y = dbToY(db)
                val isZero = db == 0.0
                drawLine(
                    color = if (isZero) SilkscreenMuted.copy(alpha = 0.55f) else ConsoleHairline,
                    start = Offset(padL, y),
                    end = Offset(size.width - padR, y),
                    strokeWidth = if (isZero) 1.4.dp.toPx() else 0.8.dp.toPx(),
                )
                if (db == -15.0 || db == 0.0 || db == 15.0 || db == -9.0 || db == 9.0) {
                    val label = if (db > 0) "+${db.toInt()}" else "${db.toInt()}"
                    val measured = textMeasurer.measure(
                        text = label,
                        style = TextStyle(fontFamily = JetBrainsMono, fontSize = 8.sp, color = SilkscreenMuted),
                    )
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(padL - measured.size.width - 4.dp.toPx(), y - measured.size.height / 2f),
                    )
                }
            }

            // Logarithmic vertical frequency grid lines
            val freqMarks = listOf(
                50.0 to "50",
                100.0 to "100",
                250.0 to "250",
                500.0 to "500",
                1200.0 to "1.2k",
                3000.0 to "3k",
                6000.0 to "6k",
                10000.0 to "10k",
            )
            freqMarks.forEach { (freq, lbl) ->
                val x = freqToX(freq)
                val isBandCenter = freq == BiquadFilter.LOW_FREQ_HZ ||
                    freq == BiquadFilter.MID_FREQ_HZ ||
                    freq == BiquadFilter.HIGH_FREQ_HZ
                drawLine(
                    color = if (isBandCenter) ConsoleBorder else ConsoleHairline.copy(alpha = 0.7f),
                    start = Offset(x, padT),
                    end = Offset(x, size.height - padB),
                    strokeWidth = if (isBandCenter) 1.dp.toPx() else 0.7.dp.toPx(),
                )
                val measured = textMeasurer.measure(
                    text = lbl,
                    style = TextStyle(
                        fontFamily = JetBrainsMono,
                        fontSize = 8.sp,
                        fontWeight = if (isBandCenter) FontWeight.Bold else FontWeight.Normal,
                        color = when (freq) {
                            BiquadFilter.LOW_FREQ_HZ -> EqLowCoral.copy(alpha = 0.9f)
                            BiquadFilter.MID_FREQ_HZ -> EqMidAmber.copy(alpha = 0.9f)
                            BiquadFilter.HIGH_FREQ_HZ -> EqHighCyan.copy(alpha = 0.9f)
                            else -> SilkscreenMuted
                        },
                    ),
                )
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(x - measured.size.width / 2f, size.height - padB + 4.dp.toPx()),
                )
            }

            // Compute individual & combined frequency response curves
            val steps = 110
            val zeroY = dbToY(0.0)
            val combinedPath = Path()
            val fillPath = Path()
            val lowPath = Path()
            val midPath = Path()
            val highPath = Path()

            for (i in 0..steps) {
                val frac = i / steps.toDouble()
                val freq = minFreq * (maxFreq / minFreq).pow(frac)
                val x = padL + frac.toFloat() * plotW

                val lDb = lowCoeffs.magnitudeDbAt(freq, sampleRate)
                val mDb = midCoeffs.magnitudeDbAt(freq, sampleRate)
                val hDb = highCoeffs.magnitudeDbAt(freq, sampleRate)
                val totalDb = (lDb + mDb + hDb).coerceIn(minDbDisplay, maxDbDisplay)

                val ly = dbToY(lDb)
                val my = dbToY(mDb)
                val hy = dbToY(hDb)
                val ty = dbToY(totalDb)

                if (i == 0) {
                    lowPath.moveTo(x, ly)
                    midPath.moveTo(x, my)
                    highPath.moveTo(x, hy)
                    combinedPath.moveTo(x, ty)
                    fillPath.moveTo(x, zeroY)
                    fillPath.lineTo(x, ty)
                } else {
                    lowPath.lineTo(x, ly)
                    midPath.lineTo(x, my)
                    highPath.lineTo(x, hy)
                    combinedPath.lineTo(x, ty)
                    fillPath.lineTo(x, ty)
                }
            }
            fillPath.lineTo(padL + plotW, zeroY)
            fillPath.close()

            val bypassAlpha = if (eq.bypassed) 0.25f else 1f

            // Subtle translucent individual band curves
            if (!eq.bypassed) {
                drawPath(
                    path = lowPath,
                    color = EqLowCoral.copy(alpha = 0.32f),
                    style = Stroke(width = 1.2.dp.toPx()),
                )
                drawPath(
                    path = midPath,
                    color = EqMidAmber.copy(alpha = 0.32f),
                    style = Stroke(width = 1.2.dp.toPx()),
                )
                drawPath(
                    path = highPath,
                    color = EqHighCyan.copy(alpha = 0.32f),
                    style = Stroke(width = 1.2.dp.toPx()),
                )
            }

            // Filled gradient under combined curve
            drawPath(
                path = fillPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        EqLowCoral.copy(alpha = 0.22f * bypassAlpha),
                        EqMidAmber.copy(alpha = 0.22f * bypassAlpha),
                        EqHighCyan.copy(alpha = 0.22f * bypassAlpha),
                    ),
                    startX = padL,
                    endX = padL + plotW,
                ),
            )

            // Crisp combined EQ response stroke
            drawPath(
                path = combinedPath,
                brush = Brush.horizontalGradient(
                    colors = if (eq.bypassed) {
                        listOf(SilkscreenMuted.copy(alpha = 0.55f), SilkscreenMuted.copy(alpha = 0.55f))
                    } else {
                        listOf(EqLowCoral, EqMidAmber, EqHighCyan)
                    },
                    startX = padL,
                    endX = padL + plotW,
                ),
                style = Stroke(
                    width = if (eq.bypassed) 1.5.dp.toPx() else 2.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = if (eq.bypassed) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null,
                ),
            )

            // Draggable band handle nodes
            val handles = listOf(
                Triple(BiquadFilter.LOW_FREQ_HZ, eq.lowDb.toDouble(), EqLowCoral),
                Triple(BiquadFilter.MID_FREQ_HZ, eq.midDb.toDouble(), EqMidAmber),
                Triple(BiquadFilter.HIGH_FREQ_HZ, eq.highDb.toDouble(), EqHighCyan),
            )
            handles.forEachIndexed { idx, (freq, gainDb, color) ->
                val cx = freqToX(freq)
                val cy = dbToY(gainDb)
                val isSelected = activeBand == idx
                val r = if (isSelected) 9.dp.toPx() else 6.5.dp.toPx()
                drawCircle(
                    color = color.copy(alpha = (if (isSelected) 0.42f else 0.22f) * bypassAlpha),
                    radius = r + 5.dp.toPx(),
                    center = Offset(cx, cy),
                )
                drawCircle(
                    color = if (eq.bypassed) SilkscreenMuted else color,
                    radius = r,
                    center = Offset(cx, cy),
                )
                drawCircle(
                    color = SilkscreenPrimary,
                    radius = r * 0.42f,
                    center = Offset(cx, cy),
                )
            }
        }
    }
}
