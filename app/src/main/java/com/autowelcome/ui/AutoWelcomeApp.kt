package com.autowelcome.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autowelcome.data.AppSettings
import com.autowelcome.ui.components.HudTag
import com.autowelcome.ui.components.SoundPickerSheet
import com.autowelcome.ui.components.WaveBars
import com.autowelcome.ui.screens.DashboardScreen
import com.autowelcome.ui.screens.FeaturesScreen
import com.autowelcome.ui.screens.SettingsScreen
import com.autowelcome.ui.screens.SoundsScreen
import com.autowelcome.ui.theme.HudBackdrop
import com.autowelcome.ui.theme.HudBackground
import com.autowelcome.ui.theme.HudCyan
import com.autowelcome.ui.theme.HudGreen
import com.autowelcome.ui.theme.HudRed
import com.autowelcome.ui.theme.HudSurface
import com.autowelcome.ui.theme.HudSurfaceElevated
import com.autowelcome.ui.theme.HudTextPrimary
import com.autowelcome.ui.theme.HudTextSecondary

enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("หน้าหลัก", Icons.Rounded.Home),
    SOUNDS("เสียง", Icons.Rounded.LibraryMusic),
    FEATURES("ฟีเจอร์", Icons.Rounded.AutoAwesome),
    SETTINGS("ตั้งค่า", Icons.Rounded.Settings),
}

@Composable
fun AutoWelcomeApp(
    settings: AppSettings,
    status: StatusState,
    playback: PlaybackState,
    actions: AppActions,
    initialTab: AppTab = AppTab.HOME,
    initialPicker: PickerRequest? = null,
) {
    var tabIndex by rememberSaveable { mutableIntStateOf(initialTab.ordinal) }
    val tab = AppTab.entries[tabIndex]
    var picker by remember { mutableStateOf(initialPicker) }

    Scaffold(
        containerColor = HudBackground,
        topBar = { TopHudBar(status = status) },
        bottomBar = {
            Column {
                NowPlayingBar(playback = playback, onStop = actions::stopPlayback)
                NavigationBar(
                    containerColor = HudSurface,
                    tonalElevation = 0.dp,
                ) {
                    AppTab.entries.forEach { item ->
                        NavigationBarItem(
                            selected = tab == item,
                            onClick = { tabIndex = item.ordinal },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(item.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = HudGreen,
                                selectedTextColor = HudGreen,
                                indicatorColor = HudGreen.copy(alpha = 0.14f),
                                unselectedIconColor = HudTextSecondary,
                                unselectedTextColor = HudTextSecondary,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(HudBackdrop)
                .padding(innerPadding),
        ) {
            Crossfade(targetState = tab, label = "tab") { current ->
                ScreenColumn {
                    when (current) {
                        AppTab.HOME -> DashboardScreen(
                            settings = settings,
                            status = status,
                            playback = playback,
                            actions = actions,
                            onEditSounds = { tabIndex = AppTab.SOUNDS.ordinal },
                        )

                        AppTab.SOUNDS -> SoundsScreen(
                            settings = settings,
                            playback = playback,
                            actions = actions,
                            onOpenPicker = { picker = it },
                        )

                        AppTab.FEATURES -> FeaturesScreen(
                            settings = settings,
                            playback = playback,
                            actions = actions,
                            onOpenPicker = { picker = it },
                        )

                        AppTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            status = status,
                            actions = actions,
                        )
                    }
                }
            }
        }
    }

    picker?.let { request ->
        SoundPickerSheet(
            title = request.title,
            category = request.category,
            currentUri = request.currentUri,
            defaultSound = request.defaultSound,
            noneOptionLabel = request.noneOptionLabel,
            userSounds = settings.sounds,
            previewingUri = playback.previewingUri,
            onPreview = actions::togglePreview,
            onSelect = request.onSelect,
            onAddFiles = actions::addSoundFiles,
            onDismiss = {
                if (playback.previewingUri != null) actions.stopPlayback()
                picker = null
            },
        )
    }
}

@Composable
private fun ScreenColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = {
            content()
            Spacer(modifier = Modifier.height(8.dp))
        },
    )
}

@Composable
private fun TopHudBar(status: StatusState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(HudBackground)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = HudGreen.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, HudGreen.copy(alpha = 0.5f)),
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = HudGreen,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "AUTOWELCOME",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                letterSpacing = 2.sp,
                color = HudTextPrimary,
            )
            Text(
                text = "เสียงต้อนรับเมื่อต่อ Android Auto",
                style = MaterialTheme.typography.bodySmall,
                color = HudTextSecondary,
            )
        }
        HudTag(
            text = if (status.isOnline) "ONLINE" else "STANDBY",
            color = if (status.isOnline) HudGreen else HudTextSecondary,
        )
    }
}

@Composable
private fun NowPlayingBar(
    playback: PlaybackState,
    onStop: () -> Unit,
) {
    AnimatedVisibility(
        visible = playback.isBusy,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        Surface(
            color = HudSurfaceElevated,
            border = BorderStroke(1.dp, HudCyan.copy(alpha = 0.35f)),
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WaveBars(
                    isActive = true,
                    bars = 6,
                    maxHeight = 18f,
                    modifier = Modifier
                        .width(40.dp)
                        .height(22.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = playback.status ?: "กำลังเล่น…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HudTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onStop) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = null,
                        tint = HudRed,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("หยุด", color = HudRed)
                }
            }
        }
    }
}
