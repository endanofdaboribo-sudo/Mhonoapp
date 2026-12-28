package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.example.audio.ChannelState
import com.example.ui.theme.ConsoleBgDeep
import com.example.ui.theme.FaderCapBottom
import com.example.ui.theme.FaderCapMid
import com.example.ui.theme.FaderCapTop
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SilkscreenMuted
import com.example.ui.theme.SilkscreenPrimary
import kotlin.math.abs

/**
 * Long-throw tactile analog mixer vertical fader.
 * - Drag vertically anywhere on track to slide smoothly
 * - Double-tap to snap to unity gain (0 dB / 0.78)
 * - Silkscreen dB scale ticks (+6, 0, -5, -15, -30, -∞)
 */
@Composable
fun VerticalFader(
    value: Float,
    onValueChange: (Float) -> Unit,
    accentColor: Color,
    contentDescriptionText: String,
    modifier: Modifier = Modifier,
    width: Dp = 54.dp,
    unityValue: Float = ChannelState.UNITY_FADER,
    testTag: String? = null,
) {
    val haptics = LocalHapticFeedback.current
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val textMeasurer = rememberTextMeasurer()

    val scaleMarks = listOf(
        1.00f to "+6",
        unityValue to "0",
        0.56f to "-6",
        0.38f to "-15",
        0.20f to "-30",
        0.00f to "∞",
    )

    Canvas(
        modifier = modifier
            .width(maxOf(width, 48.dp))
            .fillMaxHeight()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .semantics { contentDescription = contentDescriptionText }
            .pointerInput(unityValue) {
                detectTapGestures(
                    onDoubleTap = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        currentOnValueChange(unityValue)
                    }
                )
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        val capHalf = 19.dp.toPx()
                        val usableHeight = (size.height - capHalf * 2f).coerceAtLeast(40f)
                        val next = (currentValue - dragAmount / usableHeight).coerceIn(0f, 1f)
                        val snapped = if (abs(next - unityValue) < 0.018f) {
                            if (abs(currentValue - unityValue) >= 0.018f) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            unityValue
                        } else {
                            next
                        }
                        currentOnValueChange(snapped)
                    }
                )
            }
    ) {
        val capW = 30.dp.toPx().coerceAtMost(size.width * 0.72f)
        val capH = 36.dp.toPx()
        val trackX = size.width * 0.60f
        val topPad = capH / 2f + 4.dp.toPx()
        val bottomPad = capH / 2f + 4.dp.toPx()
        val usableH = (size.height - topPad - bottomPad).coerceAtLeast(30f)

        // Draw dB silkscreen tick marks & labels on the left of the slot
        scaleMarks.forEach { (normPos, label) ->
            val y = topPad + (1f - normPos) * usableH
            val isUnity = abs(normPos - unityValue) < 0.01f
            drawLine(
                color = if (isUnity) SilkscreenPrimary else SilkscreenMuted.copy(alpha = 0.6f),
                start = Offset(trackX - 18.dp.toPx(), y),
                end = Offset(trackX - 6.dp.toPx(), y),
                strokeWidth = if (isUnity) 1.8.dp.toPx() else 1.dp.toPx(),
            )
            drawLine(
                color = if (isUnity) SilkscreenPrimary else SilkscreenMuted.copy(alpha = 0.45f),
                start = Offset(trackX + 6.dp.toPx(), y),
                end = Offset(trackX + 14.dp.toPx(), y),
                strokeWidth = if (isUnity) 1.8.dp.toPx() else 1.dp.toPx(),
            )
            val measured = textMeasurer.measure(
                text = label,
                style = TextStyle(
                    fontFamily = JetBrainsMono,
                    fontSize = 8.sp,
                    fontWeight = if (isUnity) FontWeight.Bold else FontWeight.Normal,
                    color = if (isUnity) SilkscreenPrimary else SilkscreenMuted,
                ),
            )
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    (trackX - 20.dp.toPx() - measured.size.width).coerceAtLeast(0f),
                    y - measured.size.height / 2f,
                ),
            )
        }

        // Recessed dark fader track slot
        val slotW = 6.dp.toPx()
        drawRoundRect(
            color = ConsoleBgDeep,
            topLeft = Offset(trackX - slotW / 2f, topPad),
            size = Size(slotW, usableH),
            cornerRadius = CornerRadius(slotW / 2f),
        )
        // Subtle active glow under fader cap
        val thumbY = topPad + (1f - value.coerceIn(0f, 1f)) * usableH
        drawRoundRect(
            color = accentColor.copy(alpha = 0.55f),
            topLeft = Offset(trackX - slotW / 4f, thumbY),
            size = Size(slotW / 2f, (topPad + usableH - thumbY).coerceAtLeast(0f)),
            cornerRadius = CornerRadius(slotW / 4f),
        )

        // 3D metallic ribbed fader cap
        val capLeft = trackX - capW / 2f
        val capTop = thumbY - capH / 2f

        // Drop shadow under cap
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.58f),
            topLeft = Offset(capLeft, capTop + 3.dp.toPx()),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(4.dp.toPx()),
        )

        // Brushed aluminum body
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(FaderCapTop, FaderCapMid, FaderCapBottom, FaderCapMid, FaderCapTop),
                startY = capTop,
                endY = capTop + capH,
            ),
            topLeft = Offset(capLeft, capTop),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(4.dp.toPx()),
        )

        // Tactile cap grip grooves
        val grooveOffsets = listOf(-10f, -6f, 6f, 10f)
        grooveOffsets.forEach { offsetDp ->
            val gy = thumbY + offsetDp.dp.toPx()
            drawLine(
                color = Color.Black.copy(alpha = 0.35f),
                start = Offset(capLeft + 4.dp.toPx(), gy),
                end = Offset(capLeft + capW - 4.dp.toPx(), gy),
                strokeWidth = 1.dp.toPx(),
            )
        }

        // Illuminated center pointer strip on cap
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(capLeft + 2.dp.toPx(), thumbY - 1.6.dp.toPx()),
            size = Size(capW - 4.dp.toPx(), 3.2.dp.toPx()),
            cornerRadius = CornerRadius(1.5.dp.toPx()),
        )

        // Crisp bevel border
        drawRoundRect(
            color = Color.White.copy(alpha = 0.25f),
            topLeft = Offset(capLeft, capTop),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(4.dp.toPx()),
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}
