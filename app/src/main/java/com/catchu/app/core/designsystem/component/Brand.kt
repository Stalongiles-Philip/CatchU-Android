package com.catchu.app.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.catchu.app.R
import com.catchu.app.core.designsystem.theme.Indigo40
import com.catchu.app.core.designsystem.theme.SkyHorizon
import com.catchu.app.core.designsystem.theme.SkyLow
import com.catchu.app.core.designsystem.theme.SkyMiddle
import com.catchu.app.core.designsystem.theme.SkyTop
import com.catchu.app.core.designsystem.theme.Skyline
import com.catchu.app.core.designsystem.theme.WindowLight

// The launcher icon's proportions: corner radius and mark size relative to the tile.
private const val LOGO_CORNER_FRACTION = 0.28f

// The mark is drawn for a 108dp adaptive icon, of which a 72dp tile shows the middle.
private const val LOGO_MARK_SCALE = 108f / 72f

// Where the sky turns from deep indigo to violet, and from violet to the sunset at the horizon.
private const val SKY_MIDDLE_STOP = 0.5f
private const val SKY_LOW_STOP = 0.82f

private val LitWindow = WindowLight.copy(alpha = 0.85f)

/** The app icon: the CatchU mark on the brand gradient. Decorative; put the name in text next to it. */
@Composable
fun CatchULogo(modifier: Modifier = Modifier, size: Dp = 88.dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * LOGO_CORNER_FRACTION))
            .background(Brush.linearGradient(listOf(Indigo40, SkyLow))),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.size(size * LOGO_MARK_SCALE)
        )
    }
}

/** Dusk sky over a city skyline, behind the splash screen. */
@Composable
fun CitySkyline(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(
            Brush.verticalGradient(
                0f to SkyTop,
                SKY_MIDDLE_STOP to SkyMiddle,
                SKY_LOW_STOP to SkyLow,
                1f to SkyHorizon
            )
        )
        val ground = size.height
        val unit = size.width / BUILDINGS.sumOf { it.first.toDouble() }.toFloat()
        var x = 0f
        BUILDINGS.forEach { (width, height) ->
            val top = ground - height * size.height
            val w = width * unit
            drawRect(Skyline, topLeft = Offset(x, top), size = Size(w + 1f, ground - top))
            drawWindows(x, top, w, ground)
            x += w
        }
    }
}

private fun DrawScope.drawWindows(x: Float, top: Float, w: Float, ground: Float) {
    val window = 3.dp.toPx()
    val gap = 6.dp.toPx()
    var row = 0
    var y = top + gap
    while (y + window < ground - gap) {
        var column = 0
        var wx = x + gap
        while (wx + window < x + w - gap) {
            if (isLit(row, column)) {
                drawRect(LitWindow, topLeft = Offset(wx, y), size = Size(window, window))
            }
            wx += window + gap
            column++
        }
        y += window + gap
        row++
    }
}

/** About one window in five, in a fixed pattern, so the skyline looks the same on every launch. */
@Suppress("MagicNumber")
private fun isLit(row: Int, column: Int) = (row * 7 + column * 3) % 5 == 0

/** Relative width and height (as a share of the canvas height) of each building, left to right. */
@Suppress("MagicNumber")
private val BUILDINGS = listOf(
    3f to 0.16f, 2f to 0.24f, 4f to 0.12f, 2f to 0.30f, 3f to 0.20f, 1.5f to 0.36f,
    3f to 0.14f, 2.5f to 0.26f, 4f to 0.10f, 2f to 0.22f, 3f to 0.18f, 2f to 0.28f
)

/** Brand colours for text on the splash artwork. */
internal val OnSky = Color.White
