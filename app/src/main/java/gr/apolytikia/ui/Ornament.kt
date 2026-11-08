package gr.apolytikia.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A thin rule with a small Greek cross in the middle, like the dividers of liturgical books. */
@Composable
fun Ornament(modifier: Modifier = Modifier, width: Dp = 220.dp, color: Color = MaterialTheme.colorScheme.primary) {
    Canvas(modifier.fillMaxWidth().height(16.dp)) {
        val cx = size.width / 2
        val cy = size.height / 2
        val arm = 5.dp.toPx()
        val bar = 1.6.dp.toPx()
        val gap = 10.dp.toPx()
        val half = minOf(width.toPx(), size.width) / 2
        val line = 0.8.dp.toPx()
        // Rules either side, fading towards the ends.
        drawLine(color.copy(alpha = 0.55f), Offset(cx - half, cy), Offset(cx - gap, cy), line)
        drawLine(color.copy(alpha = 0.55f), Offset(cx + gap, cy), Offset(cx + half, cy), line)
        drawCircle(color.copy(alpha = 0.55f), radius = 1.5.dp.toPx(), center = Offset(cx - half, cy))
        drawCircle(color.copy(alpha = 0.55f), radius = 1.5.dp.toPx(), center = Offset(cx + half, cy))
        // Greek cross.
        drawRect(color, Offset(cx - bar / 2, cy - arm), Size(bar, arm * 2))
        drawRect(color, Offset(cx - arm, cy - bar / 2), Size(arm * 2, bar))
    }
}
