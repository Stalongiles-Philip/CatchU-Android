package com.catchu.app.feature.meetings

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

/** Placeholder until Days 15–17 add creating, listing and responding to meetings. */
@Composable
fun MeetingsScreen(modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = { CatchUTopAppBar(title = stringResource(R.string.nav_meetings)) }
    ) { innerPadding ->
        PlaceholderContent(
            title = stringResource(R.string.meetings_heading),
            description = stringResource(R.string.meetings_description),
            modifier = Modifier.padding(innerPadding)
        )
    }
}

@Preview
@Composable
private fun MeetingsScreenPreview() {
    CatchUTheme { MeetingsScreen() }
}
