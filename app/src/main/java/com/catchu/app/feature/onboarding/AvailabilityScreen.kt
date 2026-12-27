package com.catchu.app.feature.onboarding

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.catchu.app.R
import com.catchu.app.core.designsystem.component.FlowScaffold
import com.catchu.app.core.designsystem.component.PrimaryButton
import com.catchu.app.core.designsystem.theme.BrandOrange
import com.catchu.app.core.designsystem.theme.CatchUTheme
import com.catchu.app.core.designsystem.theme.Emerald

private const val SELECTED_ALPHA = 0.08f

/** Step 7 of the storyboard: Available, Busy, Away, or Custom hours. [onContinue] moves on. */
@Composable
fun AvailabilityScreen(onContinue: () -> Unit, viewModel: OnboardingViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    AvailabilityContent(
        uiState = uiState,
        onAvailabilityChange = { viewModel.onAvailabilityChange(it) },
        onCustomRangeChange = { viewModel.onCustomRangeChange(it) },
        onContinue = onContinue
    )
}

/** Stateless UI: renders whatever state it is given. Previews and UI tests use this directly. */
@Composable
fun AvailabilityContent(
    uiState: OnboardingUiState,
    onAvailabilityChange: (Availability) -> Unit,
    onCustomRangeChange: (TimeRange) -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    FlowScaffold(
        modifier = modifier,
        bottomBar = {
            PrimaryButton(
                text = stringResource(R.string.onboarding_availability_save),
                onClick = onContinue,
                enabled = uiState.canContinue
            )
        }
    ) {
        StepIcon(icon = R.drawable.ic_event_available) { CheckBadge(modifier = Modifier.align(Alignment.BottomEnd)) }
        Spacer(modifier = Modifier.height(24.dp))
        StepHeader(
            heading = R.string.onboarding_availability_heading,
            description = R.string.onboarding_availability_description
        )
        Spacer(modifier = Modifier.height(24.dp))
        AvailabilityOptions(selected = uiState.availability, onSelect = onAvailabilityChange)
        if (uiState.availability == Availability.Custom) {
            Spacer(modifier = Modifier.height(16.dp))
            CustomRangeFields(range = uiState.customRange, onChange = onCustomRangeChange)
        }
    }
}

/** The orange tick on the calendar, as in the storyboard. */
@Composable
private fun CheckBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(BrandOrange),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_check),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = Color.White
        )
    }
}

/** One choice at a time, read out as radio buttons. */
@Composable
private fun AvailabilityOptions(selected: Availability, onSelect: (Availability) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Availability.entries.forEach { option ->
            AvailabilityOption(option = option, selected = option == selected, onSelect = { onSelect(option) })
        }
    }
}

@Composable
private fun AvailabilityOption(option: Availability, selected: Boolean, onSelect: () -> Unit) {
    val look = option.look()
    val label = stringResource(look.label)
    val detail = stringResource(look.detail)
    val shape = MaterialTheme.shapes.medium
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) primary else MaterialTheme.colorScheme.outlineVariant,
                shape = shape
            )
            .background(if (selected) primary.copy(alpha = SELECTED_ALPHA) else Color.Transparent)
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painter = painterResource(look.icon), contentDescription = null, tint = look.tint)
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(label) }
                append(" – ")
                append(detail)
            },
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge
        )
        if (selected) Icon(painter = painterResource(R.drawable.ic_check), contentDescription = null, tint = primary)
    }
}

/** How a choice looks: its icon and colour, as in the storyboard, its name and what it means. */
private class OptionLook(
    @param:DrawableRes val icon: Int,
    val tint: Color,
    @param:StringRes val label: Int,
    @param:StringRes val detail: Int
)

@Composable
private fun Availability.look(): OptionLook = when (this) {
    Availability.Available -> OptionLook(
        R.drawable.ic_check_circle,
        Emerald,
        R.string.availability_available,
        R.string.availability_available_detail
    )
    Availability.Busy -> OptionLook(
        R.drawable.ic_do_not_disturb_on,
        BrandOrange,
        R.string.availability_busy,
        R.string.availability_busy_detail
    )
    Availability.Away -> OptionLook(
        R.drawable.ic_dark_mode,
        MaterialTheme.colorScheme.primary,
        R.string.availability_away,
        R.string.availability_away_detail
    )
    Availability.Custom -> OptionLook(
        R.drawable.ic_schedule,
        MaterialTheme.colorScheme.primary,
        R.string.availability_custom,
        R.string.availability_custom_detail
    )
}

@Preview
@Composable
private fun AvailabilityPreview() {
    CatchUTheme {
        AvailabilityContent(
            uiState = OnboardingUiState(),
            onAvailabilityChange = {},
            onCustomRangeChange = {},
            onContinue = {}
        )
    }
}

@Preview
@Composable
private fun AvailabilityCustomDarkPreview() {
    CatchUTheme(darkTheme = true) {
        AvailabilityContent(
            uiState = OnboardingUiState(availability = Availability.Custom),
            onAvailabilityChange = {},
            onCustomRangeChange = {},
            onContinue = {}
        )
    }
}
