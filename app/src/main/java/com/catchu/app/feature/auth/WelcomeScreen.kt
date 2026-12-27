package com.catchu.app.feature.auth

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.catchu.app.R
import com.catchu.app.core.designsystem.component.CatchUWordmark
import com.catchu.app.core.designsystem.component.CitySkyline
import com.catchu.app.core.designsystem.component.FlowScaffold
import com.catchu.app.core.designsystem.component.MapPins
import com.catchu.app.core.designsystem.component.PrimaryButton
import com.catchu.app.core.designsystem.component.SkylinePalette
import com.catchu.app.core.designsystem.component.TravellerFigure
import com.catchu.app.core.designsystem.theme.BrandOrange
import com.catchu.app.core.designsystem.theme.CatchUTheme
import com.catchu.app.core.designsystem.theme.Coral

// The artwork is a little wider than tall, as in the storyboard, and the traveller fills most of its height.
private const val ART_ASPECT = 1.45f
private const val TRAVELLER_HEIGHT_FRACTION = 0.62f
private const val BENEFIT_TILE_ALPHA = 0.14f

/** Step 2 of the storyboard: what Catch U does, then "Get Started" leads to the sign-in methods. */
@Composable
fun WelcomeScreen(onGetStarted: () -> Unit, modifier: Modifier = Modifier) {
    FlowScaffold(
        modifier = modifier,
        bottomBar = {
            PrimaryButton(
                text = stringResource(R.string.welcome_get_started),
                onClick = onGetStarted,
                trailingIcon = R.drawable.ic_arrow_forward
            )
        }
    ) {
        Column(
            modifier = Modifier.semantics(mergeDescendants = true) { heading() },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.welcome_heading),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )
            CatchUWordmark(style = MaterialTheme.typography.displaySmall)
        }
        Text(
            text = stringResource(R.string.app_tagline),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        WelcomeArt(modifier = Modifier.fillMaxWidth().aspectRatio(ART_ASPECT))
        Spacer(modifier = Modifier.height(28.dp))
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Benefit(R.drawable.ic_group, MaterialTheme.colorScheme.primary, R.string.welcome_benefit_friends)
            Benefit(R.drawable.ic_hotel, Coral, R.string.welcome_benefit_places)
            Benefit(R.drawable.ic_notifications, BrandOrange, R.string.welcome_benefit_alerts)
        }
    }
}

/** The storyboard's picture: a traveller in front of the city, with friends and places pinned on it. */
@Composable
private fun WelcomeArt(modifier: Modifier = Modifier) {
    Box(modifier = modifier.clip(MaterialTheme.shapes.extraLarge)) {
        CitySkyline(modifier = Modifier.fillMaxSize(), palette = SkylinePalette.Day)
        MapPins(modifier = Modifier.fillMaxSize())
        TravellerFigure(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxHeight(TRAVELLER_HEIGHT_FRACTION)
        )
    }
}

@Composable
private fun Benefit(@DrawableRes icon: Int, tint: Color, @StringRes text: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(tint.copy(alpha = BENEFIT_TILE_ALPHA)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(text = stringResource(text), style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview
@Composable
private fun WelcomeScreenPreview() {
    CatchUTheme { WelcomeScreen(onGetStarted = {}) }
}

@Preview
@Composable
private fun WelcomeScreenDarkPreview() {
    CatchUTheme(darkTheme = true) { WelcomeScreen(onGetStarted = {}) }
}
