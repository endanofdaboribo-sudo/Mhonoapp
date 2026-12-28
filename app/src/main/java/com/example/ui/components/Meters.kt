package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.ConsoleBgDeep
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LedClipRed
import com.example.ui.theme.LedSignalAmber
import com.example.ui.theme.LedSignalGreen
import com.example.ui.theme.LedSignalLime
import com.example.ui.theme.VuBezelDark
import com.example.ui.theme.VuFaceWarmBottom
import com.example.ui.theme.VuFaceWarmTop
import com.example.ui.theme.VuInkDark
import com.example.ui.theme.VuInkRed
import com.example.ui.theme.VuNeedleDark
import com.example.ui.theme.VuRimHighlight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin

/**
 * Crisp vertical LED peak ladder meter for individual channel strips.
 */
@Composable
fun LedLevelMeter(
    level: Float,
    modifier: Modifier = Modifier,
    segments: Int = 12,
    width: Dp = 10.dp,
) {
    val dbNorm = linearToMeterNorm(level)
    Canvas(
        modifier = modifier
            .width(width)
            .fillMaxHeight()
            .semantics { contentDescription = "Level meter ${(dbNorm * 100).toInt()} persen" }
    ) {
        val gap = 2.dp.toPx()
        val segH = ((size.height - gap * (segments - 1)) / segments).coerceAtLeast(2f)

        // Recessed channel strip meter background
        drawRoundRect(
            color = ConsoleBgDeep,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(3.dp.toPx()),
        )

        for (i in 0 until segments) {
            val frac = (i + 1) / segments.toFloat()
            val topY = size.height - (i + 1) * segH - i * gap
            val isLit = dbNorm >= (frac - 0.04f)
            val baseColor = when {
                i >= segments - 2 -> LedClipRed
                i >= segments - 4 -> LedSignalAmber
                i >= segments - 7 -> LedSignalLime
                else -> LedSignalGreen
            }
            drawRoundRect(
                color = if (isLit) baseColor else baseColor.copy(alpha = 0.14f),
                topLeft = Offset(1.5.dp.toPx(), topY),
                size = Size((size.width - 3.dp.toPx()).coerceAtLeast(2f), segH),
                cornerRadius = CornerRadius(1.dp.toPx()),
            )
        }
    }
}

/**
 * Authentic backlit incandescent amber Analog VU Needle Meter with curved dB scale
 * (-20 dB to +3 dB), red overload zone, clipping lamp, and glass sheen reflection.
 */
@Composable
fun AnalogVuMeter(
    levelRms: Float,
    channelLabel: String,
    clipping: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 104.dp,
) {
    val textMeasurer = rememberTextMeasurer()
    // Map RMS into VU scale (-20..+3 dB -> 0..1)
    val db = if (levelRms <= 0.0008f) -35f else (20f * log10(levelRms * 2.2f)).coerceIn(-35f, 4f)
    val norm = ((db + 22f) / 25f).coerceIn(0f, 1.03f)

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(8.dp))
            .background(VuBezelDark)
            .border(1.5.dp, VuRimHighlight, RoundedCornerShape(8.dp))
            .padding(4.dp)
            .semantics {
                contentDescription = "VU Meter $channelLabel ${if (clipping) "Clip" else "Normal"}"
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Warm backlit ivory-amber dial face
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(VuFaceWarmTop, VuFaceWarmBottom),
                ),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(5.dp.toPx()),
            )

            // Warm incandescent top glow
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFD97D).copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.08f),
                    radius = size.width * 0.65f,
                ),
                size = size,
            )

            val pivot = Offset(size.width * 0.5f, size.height * 1.18f)
            val arcRadius = size.height * 0.90f
            val minDeg = -132f
            val maxDeg = -48f
            val spanDeg = maxDeg - minDeg // 84 deg

            // Black scale arc (-20 to 0 dB = ~78% of sweep)
            val redSplitNorm = 0.78f
            val arcTopLeft = Offset(pivot.x - arcRadius, pivot.y - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

            drawArc(
                color = VuInkDark,
                startAngle = minDeg,
                sweepAngle = spanDeg * redSplitNorm,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 1.6.dp.toPx()),
            )

            // Red overload arc (0 to +3 dB)
            drawArc(
                color = VuInkRed,
                startAngle = minDeg + spanDeg * redSplitNorm,
                sweepAngle = spanDeg * (1f - redSplitNorm),
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 3.2.dp.toPx()),
            )

            // Tick marks and labels
            val ticks = listOf(
                0.00f to "-20",
                0.28f to "-10",
                0.48f to "-7",
                0.66f to "-3",
                0.78f to "0",
                0.90f to "+1",
                1.00f to "+3",
            )
            ticks.forEach { (pos, lbl) ->
                val deg = minDeg + pos * spanDeg
                val rad = deg * (PI / 180.0)
                val isRed = pos > 0.79f
                val inner = arcRadius - 6.dp.toPx()
                val outer = arcRadius + if (pos == 0.78f || pos == 0f || pos == 1f) 5.dp.toPx() else 3.dp.toPx()
                drawLine(
                    color = if (isRed) VuInkRed else VuInkDark,
                    start = Offset(pivot.x + (cos(rad) * inner).toFloat(), pivot.y + (sin(rad) * inner).toFloat()),
                    end = Offset(pivot.x + (cos(rad) * outer).toFloat(), pivot.y + (sin(rad) * outer).toFloat()),
                    strokeWidth = if (pos == 0.78f) 1.8.dp.toPx() else 1.1.dp.toPx(),
                )
                val labelDist = arcRadius - 14.dp.toPx()
                val measured = textMeasurer.measure(
                    text = lbl,
                    style = TextStyle(
                        fontFamily = JetBrainsMono,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isRed) VuInkRed else VuInkDark,
                    ),
                )
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        pivot.x + (cos(rad) * labelDist).toFloat() - measured.size.width / 2f,
                        pivot.y + (sin(rad) * labelDist).toFloat() - measured.size.height / 2f,
                    ),
                )
            }

            // "VU" & L/R silkscreen label centered on dial
            val vuText = textMeasurer.measure(
                text = "VU  $channelLabel",
                style = TextStyle(
                    fontFamily = BarlowCondensed,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    color = VuInkDark.copy(alpha = 0.85f),
                ),
            )
            drawText(
                textLayoutResult = vuText,
                topLeft = Offset((size.width - vuText.size.width) / 2f, size.height * 0.56f),
            )

            // Peak Clip LED corner jewel
            val ledCenter = Offset(size.width - 11.dp.toPx(), 11.dp.toPx())
            drawCircle(
                color = if (clipping) LedClipRed else VuInkRed.copy(alpha = 0.25f),
                radius = 4.dp.toPx(),
                center = ledCenter,
            )
            if (clipping) {
                drawCircle(
                    color = LedClipRed.copy(alpha = 0.45f),
                    radius = 7.dp.toPx(),
                    center = ledCenter,
                )
            }

            // Physical needle with soft shadow
            val needleDeg = minDeg + norm * spanDeg
            val needleRad = needleDeg * (PI / 180.0)
            val needleLen = arcRadius + 6.dp.toPx()
            val needleTip = Offset(
                pivot.x + (cos(needleRad) * needleLen).toFloat(),
                pivot.y + (sin(needleRad) * needleLen).toFloat(),
            )
            drawLine(
                color = Color.Black.copy(alpha = 0.22f),
                start = pivot.copy(x = pivot.x + 2.dp.toPx()),
                end = needleTip.copy(x = needleTip.x + 2.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = VuNeedleDark,
                start = pivot,
                end = needleTip,
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round,
            )

            // Subtle glass reflection diagonal gloss
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                    start = Offset(0f, 0f),
                    end = Offset(size.width * 0.4f, size.height * 0.8f),
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height * 0.25f),
                strokeWidth = 16.dp.toPx(),
            )
        }
    }
}

private fun linearToMeterNorm(linear: Float): Float {
    if (linear <= 0.0015f) return 0f
    val db = 20f * log10(linear)
    return ((db + 42f) / 45f).coerceIn(0f, 1f)
}
