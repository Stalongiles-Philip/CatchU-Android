package com.catchu.app.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.catchu.app.R
import com.catchu.app.core.designsystem.theme.CatchUTheme

/**
 * The main action of a screen: full width, as in the storyboard. While [busy] it shows a spinner next to
 * the text and ignores taps.
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false,
    @DrawableRes trailingIcon: Int? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled && !busy,
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = LocalContentColor.current,
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Text(text = text, style = MaterialTheme.typography.titleMedium)
        if (trailingIcon != null && !busy) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(painter = painterResource(trailingIcon), contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

@Preview
@Composable
private fun PrimaryButtonPreview() {
    CatchUTheme { PrimaryButton(text = "Get Started", onClick = {}, trailingIcon = R.drawable.ic_arrow_forward) }
}

@Preview
@Composable
private fun PrimaryButtonBusyPreview() {
    CatchUTheme(darkTheme = true) { PrimaryButton(text = "Sending…", onClick = {}, busy = true) }
}
