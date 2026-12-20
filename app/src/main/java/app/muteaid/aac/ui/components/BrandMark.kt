package app.muteaid.aac.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.muteaid.aac.ui.theme.MuteAidOceanEnd
import app.muteaid.aac.ui.theme.MuteAidTealMid
import app.muteaid.aac.ui.theme.MuteAidTealStart

/**
 * Renders the MuteAid Phone-to-Ear Heart emblem:
 * a tilted smartphone with keyboard emitting a soundwave into a listening ear, united inside a heart.
 */
@Composable
fun MuteAidBrandIcon(
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.26f))
            .background(
                Brush.linearGradient(
                    colors = listOf(MuteAidTealStart, MuteAidTealMid, MuteAidOceanEnd)
                )
            )
    ) {
        Canvas(modifier = Modifier.size(size * 0.84f)) {
            val w = this.size.width
            val h = this.size.height
            fun x(v: Float) = v / 100f * w
            fun y(v: Float) = v / 100f * h
            val stroke = Stroke(
                width = w * 0.055f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            val ink = Color(0xFFF3FFFE)

            // Outer heart opening smoothly around the tilted phone
            val heart = Path().apply {
                moveTo(x(14f), y(37f))
                cubicTo(x(15f), y(24f), x(24f), y(15f), x(35f), y(15f))
                cubicTo(x(43f), y(15f), x(47f), y(19f), x(50f), y(25f))
                cubicTo(x(53f), y(19f), x(57f), y(15f), x(65f), y(15f))
                cubicTo(x(78f), y(15f), x(89f), y(24f), x(89f), y(38f))
                cubicTo(x(89f), y(52f), x(76f), y(65f), x(50f), y(86f))
                cubicTo(x(41f), y(80f), x(35f), y(75f), x(30f), y(70f))
            }
            drawPath(heart, color = ink, style = stroke)

            // Tilted smartphone on the left with compact keyboard bars
            rotate(degrees = -16f, pivot = Offset(x(24f), y(52f))) {
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(x(14f), y(35f)),
                    size = Size(x(20f), y(34f)),
                    cornerRadius = CornerRadius(x(4f), x(4f)),
                    style = Stroke(width = w * 0.048f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Keyboard lines inside bottom of phone
                drawLine(ink, Offset(x(18f), y(58f)), Offset(x(30f), y(58f)), strokeWidth = w * 0.036f, cap = StrokeCap.Round)
                drawLine(ink, Offset(x(19f), y(63f)), Offset(x(29f), y(63f)), strokeWidth = w * 0.036f, cap = StrokeCap.Round)
            }

            // Soundwave from phone to ear
            val wave = Path().apply {
                moveTo(x(34f), y(50f))
                lineTo(x(39f), y(50f))
                lineTo(x(43f), y(40f))
                lineTo(x(46f), y(57f))
                lineTo(x(50f), y(32f))
                lineTo(x(54f), y(63f))
                lineTo(x(58f), y(43f))
                lineTo(x(62f), y(53f))
                lineTo(x(68f), y(50f))
            }
            drawPath(wave, color = ink, style = stroke)

            // Listening ear contour inside right lobe
            val ear = Path().apply {
                moveTo(x(67f), y(40f))
                cubicTo(x(69f), y(33f), x(76f), y(31f), x(80f), y(35f))
                cubicTo(x(84f), y(39f), x(83f), y(48f), x(78f), y(55f))
                cubicTo(x(74f), y(60f), x(69f), y(59f), x(69f), y(54f))
                cubicTo(x(69f), y(50f), x(75f), y(48f), x(75f), y(42f))
            }
            drawPath(ear, color = ink, style = stroke)
        }
    }
}
