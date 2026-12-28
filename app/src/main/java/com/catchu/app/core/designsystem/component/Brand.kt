package com.catchu.app.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.catchu.app.R
import com.catchu.app.core.designsystem.theme.BrandOrange
import com.catchu.app.core.designsystem.theme.DaySkyHorizon
import com.catchu.app.core.designsystem.theme.DaySkyLow
import com.catchu.app.core.designsystem.theme.DaySkyMiddle
import com.catchu.app.core.designsystem.theme.DaySkyTop
import com.catchu.app.core.designsystem.theme.DaySkyline
import com.catchu.app.core.designsystem.theme.DayWindow
import com.catchu.app.core.designsystem.theme.Indigo40
import com.catchu.app.core.designsystem.theme.SkyHorizon
import com.catchu.app.core.designsystem.theme.SkyLow
import com.catchu.app.core.designsystem.theme.SkyMiddle
import com.catchu.app.core.designsystem.theme.SkyTop
import com.catchu.app.core.designsystem.theme.Skyline
import com.catchu.app.core.designsystem.theme.Traveller
import com.catchu.app.core.designsystem.theme.TravellerPack
import com.catchu.app.core.designsystem.theme.TravellerPocket
import com.catchu.app.core.designsystem.theme.WindowLight

// The launcher icon's proportions: corner radius and mark size relative to the tile.
private const val LOGO_CORNER_FRACTION = 0.28f

// The mark is drawn for a 108dp adaptive icon, of which a 72dp tile shows the middle.
private const val LOGO_MARK_SCALE = 108f / 72f

// Where the sky turns from its top colour to the middle one, and from there to the low one.
private const val SKY_MIDDLE_STOP = 0.5f
private const val SKY_LOW_STOP = 0.82f

// The traveller is drawn in a box of this size, then scaled to the canvas.
private const val TRAVELLER_WIDTH = 100f
private const val TRAVELLER_HEIGHT = 170f

// A map pin: its radius as a share of the canvas, the point this many radii below the centre, and the
// hole as a share of the radius.
private const val PIN_RADIUS = 0.06f
private const val PIN_TIP = 2.3f
private const val PIN_SHOULDER_X = 0.87f
private const val PIN_SHOULDER_Y = 0.5f
private const val PIN_HOLE = 0.42f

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

/** The name as the storyboard writes it: its "U" in the brand orange, the rest in [color]. */
@Composable
fun CatchUWordmark(
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineLarge,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val name = stringResource(R.string.app_name)
    val wordmark = remember(name) {
        buildAnnotatedString {
            append(name)
            // The first capital U, after the space: also right in "Catch U (mock)".
            val accent = name.indexOf('U')
            if (accent >= 0) addStyle(SpanStyle(color = BrandOrange), accent, accent + 1)
        }
    }
    Text(text = wordmark, modifier = modifier, color = color, style = style, fontWeight = FontWeight.Bold)
}

/** The colours of [CitySkyline]: a dusk sky behind the splash, a daylight one on the Welcome screen. */
enum class SkylinePalette(val sky: List<Color>, val buildings: Color, val windows: Color) {
    Dusk(listOf(SkyTop, SkyMiddle, SkyLow, SkyHorizon), Skyline, WindowLight.copy(alpha = 0.85f)),
    Day(listOf(DaySkyTop, DaySkyMiddle, DaySkyLow, DaySkyHorizon), DaySkyline, DayWindow.copy(alpha = 0.8f))
}

/** A sky over a city skyline. Decorative. */
@Composable
fun CitySkyline(modifier: Modifier = Modifier, palette: SkylinePalette = SkylinePalette.Dusk) {
    Canvas(modifier = modifier) {
        val (top, middle, low, horizon) = palette.sky
        drawRect(Brush.verticalGradient(0f to top, SKY_MIDDLE_STOP to middle, SKY_LOW_STOP to low, 1f to horizon))
        val ground = size.height
        val unit = size.width / BUILDINGS.sumOf { it.first.toDouble() }.toFloat()
        var x = 0f
        BUILDINGS.forEach { (width, height) ->
            val buildingTop = ground - height * size.height
            val w = width * unit
            drawRect(palette.buildings, topLeft = Offset(x, buildingTop), size = Size(w + 1f, ground - buildingTop))
            drawWindows(x, buildingTop, w, ground, palette.windows)
            x += w
        }
    }
}

private fun DrawScope.drawWindows(x: Float, top: Float, w: Float, ground: Float, color: Color) {
    val window = 3.dp.toPx()
    val gap = 6.dp.toPx()
    var row = 0
    var y = top + gap
    while (y + window < ground - gap) {
        var column = 0
        var wx = x + gap
        while (wx + window < x + w - gap) {
            if (isLit(row, column)) {
                drawRect(color, topLeft = Offset(wx, y), size = Size(window, window))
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

/** A traveller with a backpack, seen from behind, looking at the city. Decorative. */
@Composable
fun TravellerFigure(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.aspectRatio(TRAVELLER_WIDTH / TRAVELLER_HEIGHT)) {
        val scale = size.width / TRAVELLER_WIDTH
        TRAVELLER_PARTS.forEach { (part, color) -> part.draw(this, scale, color) }
    }
}

/** One rounded rectangle of the traveller, in the 100 × 170 box. A radius of half the width makes a circle. */
private class Part(val left: Float, val top: Float, val right: Float, val bottom: Float, val radius: Float) {
    fun draw(scope: DrawScope, scale: Float, color: Color) = scope.drawRoundRect(
        color = color,
        topLeft = Offset(left * scale, top * scale),
        size = Size((right - left) * scale, (bottom - top) * scale),
        cornerRadius = CornerRadius(radius * scale)
    )
}

/** Back to front: legs and shoes, arms, body, head, then the backpack over the body. */
@Suppress("MagicNumber")
private val TRAVELLER_PARTS = listOf(
    Part(31f, 100f, 48f, 164f, 7f) to Traveller,
    Part(52f, 100f, 69f, 164f, 7f) to Traveller,
    Part(28f, 158f, 49f, 170f, 5f) to Traveller,
    Part(51f, 158f, 72f, 170f, 5f) to Traveller,
    Part(15f, 40f, 27f, 104f, 6f) to Traveller,
    Part(73f, 40f, 85f, 104f, 6f) to Traveller,
    Part(24f, 34f, 76f, 108f, 16f) to Traveller,
    Part(44f, 26f, 56f, 38f, 4f) to Traveller,
    Part(37f, 2f, 63f, 30f, 13f) to Traveller,
    Part(43f, 33f, 57f, 42f, 4f) to TravellerPack,
    Part(29f, 40f, 71f, 100f, 12f) to TravellerPack,
    Part(35f, 68f, 65f, 94f, 8f) to TravellerPocket
)

/** Map pins over the city, as on the Welcome screen: where friends and places are. Decorative. */
@Composable
fun MapPins(
    modifier: Modifier = Modifier,
    colors: List<Color> = listOf(MaterialTheme.colorScheme.primary, BrandOrange)
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension * PIN_RADIUS
        PIN_SPOTS.forEachIndexed { index, (x, y) ->
            drawPin(Offset(x * size.width, y * size.height), radius, colors[index % colors.size])
        }
    }
}

/** Where the pins stand, as shares of the width and height. */
@Suppress("MagicNumber")
private val PIN_SPOTS = listOf(0.18f to 0.42f, 0.36f to 0.18f, 0.66f to 0.24f, 0.84f to 0.48f)

/** A map pin whose round head has its middle at [center]. Its point is [radius] × 2.3 below that. */
internal fun DrawScope.drawPin(center: Offset, radius: Float, color: Color) {
    val point = Path().apply {
        moveTo(center.x, center.y + radius * PIN_TIP)
        lineTo(center.x - radius * PIN_SHOULDER_X, center.y + radius * PIN_SHOULDER_Y)
        lineTo(center.x + radius * PIN_SHOULDER_X, center.y + radius * PIN_SHOULDER_Y)
        close()
    }
    drawPath(point, color)
    drawCircle(color, radius, center)
    drawCircle(Color.White, radius * PIN_HOLE, center)
}

/** Brand colours for text on the splash artwork. */
internal val OnSky = Color.White
