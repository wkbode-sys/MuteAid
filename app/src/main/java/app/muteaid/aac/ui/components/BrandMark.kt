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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.muteaid.aac.ui.theme.MuteAidOceanEnd
import app.muteaid.aac.ui.theme.MuteAidTealMid
import app.muteaid.aac.ui.theme.MuteAidTealStart

/**
 * Renders the new MuteAid continuous-line heart -> mouth -> soundwave -> ear emblem.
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
        Canvas(modifier = Modifier.size(size * 0.82f)) {
            val w = this.size.width
            val h = this.size.height
            fun x(v: Float) = v / 100f * w
            fun y(v: Float) = v / 100f * h
            val stroke = Stroke(
                width = w * 0.055f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )

            // Outer heart
            val heart = Path().apply {
                moveTo(x(26f), y(66f))
                cubicTo(x(16f), y(57f), x(11f), y(47f), x(11f), y(38f))
                cubicTo(x(11f), y(24f), x(22f), y(15f), x(34f), y(15f))
                cubicTo(x(42f), y(15f), x(47f), y(19f), x(50f), y(25f))
                cubicTo(x(53f), y(19f), x(58f), y(15f), x(66f), y(15f))
                cubicTo(x(78f), y(15f), x(89f), y(24f), x(89f), y(38f))
                cubicTo(x(89f), y(52f), x(76f), y(65f), x(50f), y(86f))
                cubicTo(x(40f), y(79f), x(33f), y(73f), x(28f), y(68f))
            }
            drawPath(heart, color = Color(0xFFF3FFFE), style = stroke)

            // Speaking mouth -> soundwave -> ear
            val wave = Path().apply {
                moveTo(x(18f), y(70f))
                cubicTo(x(22f), y(63f), x(28f), y(62f), x(30f), y(57f))
                cubicTo(x(32f), y(53f), x(29f), y(50f), x(34f), y(48f))
                lineTo(x(39f), y(48f))
                lineTo(x(43f), y(39f))
                lineTo(x(46f), y(56f))
                lineTo(x(50f), y(32f))
                lineTo(x(54f), y(62f))
                lineTo(x(58f), y(42f))
                lineTo(x(62f), y(52f))
                lineTo(x(68f), y(49f))
            }
            drawPath(wave, color = Color(0xFFF3FFFE), style = stroke)

            // Ear loop inside right lobe
            val ear = Path().apply {
                moveTo(x(67f), y(40f))
                cubicTo(x(69f), y(33f), x(76f), y(31f), x(80f), y(35f))
                cubicTo(x(84f), y(39f), x(83f), y(48f), x(78f), y(55f))
                cubicTo(x(74f), y(60f), x(69f), y(59f), x(69f), y(54f))
                cubicTo(x(69f), y(50f), x(75f), y(48f), x(75f), y(42f))
            }
            drawPath(ear, color = Color(0xFFF3FFFE), style = stroke)
        }
    }
}
