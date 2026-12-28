package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.KnobBodyMid
import com.example.ui.theme.KnobBodyOuter
import com.example.ui.theme.KnobBodyTop
import com.example.ui.theme.SilkscreenMuted
import com.example.ui.theme.SilkscreenPrimary
import com.example.ui.theme.SilkscreenSecondary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tactile brushed-metal studio rotary potentiometer knob.
 * - Drag vertically to adjust value smoothly
 * - Double-tap to snap back to [defaultValue] (e.g., 0 dB or Center)
 * - Haptic tick when crossing center detent (when [bipolar] is true)
 * - Always reserves >= 48.dp touch target via [size] default and Modifier sizing
 */
@Composable
fun RotaryKnob(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    label: String,
    valueText: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    knobSize: Dp = 48.dp,
    defaultValue: Float = 0f,
    bipolar: Boolean = true,
    dimmed: Boolean = false,
    showValue: Boolean = true,
    testTag: String? = null,
) {
    val haptics = LocalHapticFeedback.current
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    var dragNormalized by remember { mutableFloatStateOf(0f) }

    val min = valueRange.start
    val max = valueRange.endInclusive
    val span = (max - min).coerceAtLeast(0.0001f)
    val normalized = ((value - min) / span).coerceIn(0f, 1f)
    val effectiveAccent = if (dimmed) SilkscreenMuted else accentColor

    val touchSize = maxOf(knobSize, 48.dp)

    Column(
        modifier = modifier
            .widthIn(min = touchSize)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .semantics {
                contentDescription = "$label $valueText"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                fontFamily = BarlowCondensed,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                letterSpacing = 0.9.sp,
                color = if (dimmed) SilkscreenMuted else SilkscreenSecondary,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }

        Canvas(
            modifier = Modifier
                .size(touchSize)
                .pointerInput(min, max, defaultValue) {
                    detectTapGestures(
                        onDoubleTap = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentOnValueChange(defaultValue.coerceIn(min, max))
                        }
                    )
                }
                .pointerInput(min, max, bipolar) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            dragNormalized = ((currentValue - min) / span).coerceIn(0f, 1f)
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val prevNorm = dragNormalized
                            val sensitivity = 1f / 160f
                            val nextNorm = (prevNorm - dragAmount * sensitivity).coerceIn(0f, 1f)
                            dragNormalized = nextNorm
                            val nextVal = min + nextNorm * span

                            // Snap softly near center detent for bipolar EQ/Pan knobs
                            val finalVal = if (bipolar) {
                                val mid = (min + max) * 0.5f
                                if (abs(nextVal - mid) < span * 0.022f) {
                                    if (abs(currentValue - mid) >= span * 0.022f) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    mid
                                } else {
                                    nextVal
                                }
                            } else {
                                nextVal
                            }
                            currentOnValueChange(finalVal)
                        },
                    )
                },
        ) {
            val visualDiameter = minOf(knobSize.toPx(), size.minDimension)
            val center = Offset(size.width / 2f, size.height / 2f)
            val arcRadius = visualDiameter * 0.44f
            val bodyRadius = visualDiameter * 0.34f
            val startAngle = 135f
            val sweepTotal = 270f
            val strokePx = (visualDiameter * 0.068f).coerceAtLeast(2.5.dp.toPx())

            // Outer tick marks around potentiometer
            val tickCount = 11
            for (i in 0 until tickCount) {
                val frac = i / (tickCount - 1f)
                val deg = startAngle + frac * sweepTotal
                val rad = deg * (PI / 180.0)
                val isMajor = (i == 0 || i == 5 || i == 10)
                val innerR = arcRadius + strokePx * 0.55f
                val outerR = innerR + if (isMajor) 4.dp.toPx() else 2.2.dp.toPx()
                drawLine(
                    color = if (isMajor && i == 5 && bipolar) effectiveAccent.copy(alpha = 0.85f) else ConsoleBorder,
                    start = Offset(
                        center.x + (cos(rad) * innerR).toFloat(),
                        center.y + (sin(rad) * innerR).toFloat(),
                    ),
                    end = Offset(
                        center.x + (cos(rad) * outerR).toFloat(),
                        center.y + (sin(rad) * outerR).toFloat(),
                    ),
                    strokeWidth = if (isMajor) 1.6.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Track background arc
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
            drawArc(
                color = Color(0xFF0A0C0F),
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            // Active glowing LED value arc
            if (bipolar) {
                val centerAngle = 270f
                val currentAngle = startAngle + normalized * sweepTotal
                val deltaSweep = currentAngle - centerAngle
                if (abs(deltaSweep) > 0.5f) {
                    drawArc(
                        color = effectiveAccent.copy(alpha = if (dimmed) 0.4f else 0.95f),
                        startAngle = centerAngle,
                        sweepAngle = deltaSweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }
            } else {
                val activeSweep = normalized * sweepTotal
                if (activeSweep > 0.5f) {
                    drawArc(
                        color = effectiveAccent.copy(alpha = if (dimmed) 0.4f else 0.95f),
                        startAngle = startAngle,
                        sweepAngle = activeSweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }
            }

            // Recessed skirt / knurled shadow ring
            drawCircle(
                color = KnobBodyOuter,
                radius = bodyRadius + 2.dp.toPx(),
                center = center.copy(y = center.y + 1.2.dp.toPx()),
            )

            // Metallic anodized rotary cap
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(KnobBodyTop, KnobBodyMid, KnobBodyOuter),
                    start = Offset(center.x - bodyRadius, center.y - bodyRadius),
                    end = Offset(center.x + bodyRadius, center.y + bodyRadius),
                ),
                radius = bodyRadius,
                center = center,
            )

            // Subtle inner bevel ring
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = bodyRadius * 0.88f,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )

            // Indicator line on knob cap
            val pointerDeg = startAngle + normalized * sweepTotal
            val pointerRad = pointerDeg * (PI / 180.0)
            val pStart = Offset(
                center.x + (cos(pointerRad) * bodyRadius * 0.22f).toFloat(),
                center.y + (sin(pointerRad) * bodyRadius * 0.22f).toFloat(),
            )
            val pEnd = Offset(
                center.x + (cos(pointerRad) * bodyRadius * 0.84f).toFloat(),
                center.y + (sin(pointerRad) * bodyRadius * 0.84f).toFloat(),
            )
            drawLine(
                color = effectiveAccent,
                start = pStart,
                end = pEnd,
                strokeWidth = (visualDiameter * 0.062f).coerceAtLeast(2.2.dp.toPx()),
                cap = StrokeCap.Round,
            )
        }

        if (showValue) {
            Text(
                text = valueText,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp,
                color = if (dimmed) SilkscreenMuted else SilkscreenPrimary,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}
