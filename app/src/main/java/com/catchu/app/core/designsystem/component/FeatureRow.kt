package com.catchu.app.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.catchu.app.R
import com.catchu.app.core.designsystem.theme.BrandOrange
import com.catchu.app.core.designsystem.theme.CatchUTheme

private const val TILE_ALPHA = 0.14f

/**
 * One point of a list, as on the Welcome and onboarding screens: an icon on a tile of its own colour,
 * then the text. The icon is decorative, so the text must say it all.
 */
@Composable
fun FeatureRow(@DrawableRes icon: Int, tint: Color, text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(tint.copy(alpha = TILE_ALPHA)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = tint
            )
        }
        Text(text = text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview
@Composable
private fun FeatureRowPreview() {
    CatchUTheme {
        Surface {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                FeatureRow(R.drawable.ic_friends, MaterialTheme.colorScheme.primary, "Find nearby friends & people")
                FeatureRow(R.drawable.ic_notifications, BrandOrange, "Get notified when friends are nearby")
            }
        }
    }
}
