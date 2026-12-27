package com.catchu.app.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.catchu.app.R
import com.catchu.app.core.designsystem.theme.BrandOrange
import com.catchu.app.core.designsystem.theme.CatchUTheme
import com.catchu.app.core.designsystem.theme.Coral
import com.catchu.app.core.designsystem.theme.DaySkyline
import com.catchu.app.core.designsystem.theme.MapLand
import com.catchu.app.core.designsystem.theme.MapPark
import com.catchu.app.core.designsystem.theme.MapRoad
import com.catchu.app.core.designsystem.theme.MapWater

// Pictures for the onboarding steps. All are decorative: the text next to them must say what they show.

private const val MAP_ASPECT = 1.7f

/** Where the streets run on [MapArt], as shares of the width (avenues) and of the height (streets). */
private val MAP_AVENUES = listOf(0.3f, 0.56f, 0.82f)
private val MAP_STREETS = listOf(0.3f, 0.66f)

/**
 * A street map with a pin in the middle, as on the storyboard's location step. The map keeps its daylight
 * colours in the dark theme too: it is a picture.
 */
@Suppress("MagicNumber") // The proportions of the drawing.
@Composable
fun MapArt(modifier: Modifier = Modifier, pinColor: Color = MaterialTheme.colorScheme.primary) {
    Canvas(modifier = modifier.aspectRatio(MAP_ASPECT).clip(MaterialTheme.shapes.extraLarge)) {
        val w = size.width
        val h = size.height
        drawRect(MapLand)
        drawCircle(MapWater, radius = w * 0.3f, center = Offset(w * 0.98f, h * 1.08f))
        val corner = CornerRadius(8.dp.toPx())
        drawRoundRect(MapPark, Offset(w * 0.06f, h * 0.06f), Size(w * 0.19f, h * 0.18f), corner)
        drawRoundRect(MapPark, Offset(w * 0.62f, h * 0.38f), Size(w * 0.16f, h * 0.22f), corner)
        val street = 5.dp.toPx()
        MAP_AVENUES.forEach { x -> drawLine(Color.White, Offset(x * w, 0f), Offset(x * w, h), street) }
        MAP_STREETS.forEach { y -> drawLine(Color.White, Offset(0f, y * h), Offset(w, y * h), street) }
        drawLine(MapRoad, Offset(0f, h * 0.92f), Offset(w, h * 0.12f), street * 1.6f, StrokeCap.Round)

        val radius = size.minDimension * 0.13f
        val head = Offset(w / 2, h / 2 - radius)
        val tip = head.y + radius * 2.3f
        drawOval(
            Color.Black.copy(alpha = 0.14f),
            topLeft = Offset(head.x - radius * 0.7f, tip - radius * 0.2f),
            size = Size(radius * 1.4f, radius * 0.4f)
        )
        drawPin(head, radius, pinColor)
    }
}

/** One piece of confetti on [CelebrationArt]: where it is (shares of the size), its angle and shape. */
private class Confetti(val x: Float, val y: Float, val degrees: Float, val square: Boolean)

@Suppress("MagicNumber")
private val CONFETTI = listOf(
    Confetti(0.2f, 0.16f, 30f, square = false),
    Confetti(0.4f, 0.06f, -20f, square = true),
    Confetti(0.62f, 0.1f, 50f, square = false),
    Confetti(0.82f, 0.18f, 15f, square = true),
    Confetti(0.92f, 0.4f, -35f, square = false),
    Confetti(0.08f, 0.38f, 60f, square = true),
    Confetti(0.1f, 0.6f, -15f, square = false),
    Confetti(0.9f, 0.62f, 25f, square = true)
)

/**
 * The Catch U mark, a pin with friends beside it, standing on soft ground with confetti around it: the
 * storyboard's "You're all set" picture.
 */
@Suppress("MagicNumber") // The proportions of the drawing.
@Composable
fun CelebrationArt(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    val confettiColors = listOf(BrandOrange, color, Coral, DaySkyline)
    Box(modifier = modifier.aspectRatio(1f)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Soft ground under the pin and the friends.
            drawOval(color.copy(alpha = 0.12f), Offset(w * 0.14f, h * 0.62f), Size(w * 0.72f, h * 0.15f))
            val long = 12.dp.toPx()
            val short = 6.dp.toPx()
            CONFETTI.forEachIndexed { index, piece ->
                val spot = Offset(piece.x * w, piece.y * h)
                val pieceSize = if (piece.square) Size(short * 1.4f, short * 1.4f) else Size(long, short)
                rotate(piece.degrees, pivot = spot) {
                    drawRoundRect(
                        confettiColors[index % confettiColors.size],
                        topLeft = spot - Offset(pieceSize.width / 2, pieceSize.height / 2),
                        size = pieceSize,
                        cornerRadius = CornerRadius(2.dp.toPx())
                    )
                }
            }
        }
        // The launcher icon's mark is white; tinted, its cut-out person shows the background.
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            colorFilter = ColorFilter.tint(color)
        )
    }
}

@Preview
@Composable
private fun MapArtPreview() {
    CatchUTheme { Surface { MapArt(modifier = Modifier.fillMaxWidth()) } }
}

@Preview
@Composable
private fun CelebrationArtPreview() {
    CatchUTheme(darkTheme = true) { Surface { CelebrationArt(modifier = Modifier.size(200.dp)) } }
}
