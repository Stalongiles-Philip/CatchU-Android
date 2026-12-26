package com.catchu.app.feature.friends

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.catchu.app.R
import com.catchu.app.core.designsystem.component.CatchUTopAppBar
import com.catchu.app.core.designsystem.component.PlaceholderContent
import com.catchu.app.core.designsystem.theme.CatchUTheme

/** Placeholder until Day 13 adds the same-city friends list. */
@Composable
fun FriendsScreen(modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = { CatchUTopAppBar(title = stringResource(R.string.nav_friends)) }
    ) { innerPadding ->
        PlaceholderContent(
            title = stringResource(R.string.friends_heading),
            description = stringResource(R.string.friends_description),
            modifier = Modifier.padding(innerPadding)
        )
    }
}

@Preview
@Composable
private fun FriendsScreenPreview() {
    CatchUTheme { FriendsScreen() }
}
