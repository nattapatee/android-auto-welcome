package com.autowelcome.ui.screens

import androidx.compose.runtime.Composable
import com.autowelcome.data.AppSettings
import com.autowelcome.ui.AppActions
import com.autowelcome.ui.PickerRequest
import com.autowelcome.ui.PlaybackState
import com.autowelcome.ui.components.SmartCarRulesCard
import com.autowelcome.ui.components.TimeOfDayCard
import com.autowelcome.ui.components.TtsBriefingCard

@Composable
fun FeaturesScreen(
    settings: AppSettings,
    playback: PlaybackState,
    actions: AppActions,
    onOpenPicker: (PickerRequest) -> Unit,
) {
    TimeOfDayCard(
        settings = settings,
        playback = playback,
        actions = actions,
        onOpenPicker = onOpenPicker,
    )
    TtsBriefingCard(settings = settings, actions = actions)
    SmartCarRulesCard(settings = settings, actions = actions)
}
