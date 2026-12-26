package com.udevel.flow.options.sample

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AltRoute
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DensitySmall
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udevel.flow.options.lib.FlowOptionExpandedWidth
import com.udevel.flow.options.lib.FlowOptions
import com.udevel.flow.options.lib.FlowOptionsDefaults
import com.udevel.flow.options.lib.FlowOptionsExpansionMode
import com.udevel.flow.options.lib.FlowOptionsExpansionStyle
import com.udevel.flow.options.lib.FlowOptionsLayout
import com.udevel.flow.options.lib.FlowOptionsSectionStyle
import com.udevel.flow.options.lib.flowOptionEditor
import com.udevel.flow.options.lib.rememberFlowOptionsState
import com.udevel.flow.options.ui.theme.AccentPreset
import com.udevel.flow.options.ui.theme.AppThemeMode
import com.udevel.flow.options.ui.theme.FlowOptionsSampleTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class NotificationSound(val label: String) {
    Chime("Chime"),
    Pulse("Pulse"),
    SoftBell("Soft Bell"),
    Silent("Silent"),
}

private enum class SyncInterval(val label: String) {
    RealTime("Real-time"),
    Every15Min("15 min"),
    Hourly("Hourly"),
    Manual("Manual"),
}

private enum class LogLevel(val label: String, val detail: String) {
    Error("Error", "Failures only"),
    Warn("Warn", "Warnings and errors"),
    Info("Info", "Standard operational events"),
    Debug("Debug", "Verbose diagnostic traces"),
}

private enum class ProxyMode(val label: String) {
    Direct("Direct"),
    System("System"),
    Manual("Manual"),
}

@Composable
fun FlowOptionsSampleApp(
    initialThemeMode: AppThemeMode = AppThemeMode.System,
    initialExpandedKeys: Set<Any> = emptySet(),
    initialExpansionStyle: FlowOptionsExpansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
    initialSectionStyle: FlowOptionsSectionStyle = FlowOptionsSectionStyle.Divider,
    initialNestedExpandedKeys: Set<Any> = emptySet(),
) {
    var themeMode by rememberSaveable { mutableStateOf(initialThemeMode) }
    var accentPreset by rememberSaveable { mutableStateOf(AccentPreset.Indigo) }

    FlowOptionsSampleTheme(
        themeMode = themeMode,
        accentPreset = accentPreset,
    ) {
        FlowOptionsSampleScreen(
            themeMode = themeMode,
            onThemeModeChange = { themeMode = it },
            accentPreset = accentPreset,
            onAccentPresetChange = { accentPreset = it },
            initialExpandedKeys = initialExpandedKeys,
            initialExpansionStyle = initialExpansionStyle,
            initialSectionStyle = initialSectionStyle,
            initialNestedExpandedKeys = initialNestedExpandedKeys,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FlowOptionsSampleScreen(
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    accentPreset: AccentPreset,
    onAccentPresetChange: (AccentPreset) -> Unit,
    initialExpandedKeys: Set<Any> = emptySet(),
    initialExpansionStyle: FlowOptionsExpansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
    initialSectionStyle: FlowOptionsSectionStyle = FlowOptionsSectionStyle.Divider,
    initialNestedExpandedKeys: Set<Any> = emptySet(),
) {
    var expansionMode by rememberSaveable { mutableStateOf(FlowOptionsExpansionMode.Single) }
    var expansionStyle by rememberSaveable { mutableStateOf(initialExpansionStyle) }
    var sectionStyle by rememberSaveable { mutableStateOf(initialSectionStyle) }
    var demoOptionsExpandedPreference by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val demoOptionsExpanded = demoOptionsExpandedPreference
        ?: (LocalConfiguration.current.orientation != Configuration.ORIENTATION_LANDSCAPE)
    val flowOptionsState = rememberFlowOptionsState(
        initialExpandedKeys = initialExpandedKeys,
        expansionMode = expansionMode,
    )
    val nestedFlowOptionsState = rememberFlowOptionsState(
        initialExpandedKeys = initialNestedExpandedKeys,
        expansionMode = expansionMode,
    )
    val scrollState = rememberScrollState()

    // Appearance state
    var textScale by remember { mutableFloatStateOf(1.0f) }
    var compactTiles by remember { mutableStateOf(false) }

    // Notifications state
    var quietHoursEnabled by remember { mutableStateOf(true) }
    var quietStartHour by remember { mutableIntStateOf(22) }
    var quietEndHour by remember { mutableIntStateOf(7) }
    var enabledChannels by remember {
        mutableStateOf(setOf("Messages", "Mentions", "Reminders"))
    }
    var notificationSound by remember { mutableStateOf(NotificationSound.Chime) }
    var vibrationEnabled by remember { mutableStateOf(true) }

    // Account & Sync state
    var displayName by rememberSaveable { mutableStateOf("Alex Rivera") }
    var nameDraft by rememberSaveable { mutableStateOf(displayName) }
    var syncInterval by remember { mutableStateOf(SyncInterval.Every15Min) }
    var wifiOnly by remember { mutableStateOf(true) }
    var cacheLimitMb by remember { mutableFloatStateOf(250f) }

    // Advanced state
    var logLevel by remember { mutableStateOf(LogLevel.Info) }
    var crashReports by remember { mutableStateOf(true) }
    var proxyMode by remember { mutableStateOf(ProxyMode.System) }
    var customProxyHost by remember { mutableStateOf("proxy.internal:8080") }
    var retryCount by remember { mutableIntStateOf(3) }
    var strictTls by remember { mutableStateOf(true) }
    var preferIpv6 by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val errorColor = MaterialTheme.colorScheme.error

    fun resetAllToDefaults() {
        onThemeModeChange(AppThemeMode.System)
        onAccentPresetChange(AccentPreset.Indigo)
        textScale = 1.0f
        compactTiles = false
        quietHoursEnabled = true
        quietStartHour = 22
        quietEndHour = 7
        enabledChannels = setOf("Messages", "Mentions", "Reminders")
        notificationSound = NotificationSound.Chime
        vibrationEnabled = true
        displayName = "Alex Rivera"
        nameDraft = displayName
        syncInterval = SyncInterval.Every15Min
        wifiOnly = true
        cacheLimitMb = 250f
        logLevel = LogLevel.Info
        crashReports = true
        proxyMode = ProxyMode.System
        customProxyHost = "proxy.internal:8080"
        retryCount = 3
        strictTls = true
        preferIpv6 = false
        nestedFlowOptionsState.collapseAll()
        flowOptionsState.collapseAll()
        coroutineScope.launch {
            scrollState.animateScrollTo(0)
        }
        coroutineScope.launch {
            snackbarHostState.showSnackbar("Preferences restored to defaults")
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Flow Options",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Tap a tile with an arrow to expand it",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { demoOptionsExpandedPreference = !demoOptionsExpanded },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = if (demoOptionsExpanded) {
                                "Hide demo options"
                            } else {
                                "Show demo options"
                            },
                        )
                    }
                    val isDarkTheme = when (themeMode) {
                        AppThemeMode.System -> isSystemInDarkTheme()
                        AppThemeMode.Light -> false
                        AppThemeMode.Dark -> true
                    }
                    IconButton(
                        onClick = {
                            onThemeModeChange(
                                if (isDarkTheme) AppThemeMode.Light else AppThemeMode.Dark,
                            )
                        },
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) {
                                Icons.Rounded.LightMode
                            } else {
                                Icons.Rounded.DarkMode
                            },
                            contentDescription = if (isDarkTheme) {
                                "Switch to light mode"
                            } else {
                                "Switch to dark mode"
                            },
                        )
                    }
                    if (flowOptionsState.hasExpandedItems) {
                        IconButton(
                            onClick = {
                                flowOptionsState.collapseAll()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloseFullscreen,
                                contentDescription = "Collapse all",
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
        ) {
            if (demoOptionsExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Layout style",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SingleChoiceSegmentedButtonRow {
                            val styles = FlowOptionsExpansionStyle.entries
                            styles.forEachIndexed { index, style ->
                                val label = when (style) {
                                    FlowOptionsExpansionStyle.InOrderReflow -> "Reflow (A)"
                                    FlowOptionsExpansionStyle.RowPreservingDrawer -> "Drawer (C)"
                                }
                                SegmentedButton(
                                    selected = expansionStyle == style,
                                    onClick = { expansionStyle = style },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = styles.size,
                                    ),
                                ) {
                                    Text(label)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Expansion mode",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SingleChoiceSegmentedButtonRow {
                            FlowOptionsExpansionMode.entries.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = expansionMode == mode,
                                    onClick = { expansionMode = mode },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = FlowOptionsExpansionMode.entries.size,
                                    ),
                                ) {
                                    Text(mode.name)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Sections",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SingleChoiceSegmentedButtonRow {
                            val sectionStyles = FlowOptionsSectionStyle.entries
                            sectionStyles.forEachIndexed { index, style ->
                                SegmentedButton(
                                    selected = sectionStyle == style,
                                    onClick = { sectionStyle = style },
                                    icon = {},
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = sectionStyles.size,
                                    ),
                                ) {
                                    Text(
                                        text = style.name,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            FlowOptions(
                state = flowOptionsState,
                expansionStyle = expansionStyle,
                sectionStyle = sectionStyle,
                layout = FlowOptionsLayout(
                    sectionSpacing = if (sectionStyle == FlowOptionsSectionStyle.Card) {
                        16.dp
                    } else {
                        FlowOptionsDefaults.SectionSpacing
                    },
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 32.dp,
                    ),
                ),
                scrollState = scrollState,
                modifier = Modifier.weight(1f),
            ) {
                // ── Section 1: Appearance ────────────────────────────────────────────────────────
                section(
                    key = "appearance",
                    title = "Appearance",
                    subtitle = "Theme, color palette, and density",
                    icon = Icons.Rounded.Palette,
                ) {
                    expandableOption(
                        key = "theme",
                        title = "Theme",
                        valueSummary = themeMode.label,
                        subtitle = "Choose how the interface adapts to light and dark environments",
                        icon = Icons.Rounded.DarkMode,
                        compact = compactTiles,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            AppThemeMode.entries.forEach { mode ->
                                RadioOptionRow(
                                    title = mode.label,
                                    description = mode.description,
                                    selected = themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                )
                            }
                        }
                    }

                    expandableOption(
                        key = "accent",
                        title = "Accent",
                        valueSummary = accentPreset.label,
                        subtitle = "Pick a primary highlight color",
                        icon = Icons.Rounded.ColorLens,
                        compact = compactTiles,
                        expandedWidth = FlowOptionExpandedWidth.Adaptive(minWidth = 180.dp, maxWidth = 260.dp),
                        badge = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                        },
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AccentPreset.entries.forEach { preset ->
                                val isSelected = preset == accentPreset
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onAccentPresetChange(preset) }
                                        .padding(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(preset.primaryLight)
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(
                                                        width = 3.dp,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        shape = CircleShape,
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    )
                                }
                            }
                        }
                    }

                    expandableOption(
                        key = "text_scale",
                        title = "Text scale",
                        valueSummary = "${(textScale * 100).roundToInt()}%",
                        subtitle = "Adjust reading size across cards and labels",
                        icon = Icons.Rounded.FormatSize,
                        compact = compactTiles,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "The quick brown fox jumps over the lazy dog.",
                                    fontSize = (14f * textScale).sp,
                                    lineHeight = (20f * textScale).sp,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                            Slider(
                                value = textScale,
                                onValueChange = { textScale = it },
                                valueRange = 0.85f..1.4f,
                                steps = 10,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("85%", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    "${(textScale * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text("140%", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    toggleOption(
                        key = "compact_tiles",
                        title = "Compact tiles",
                        checked = compactTiles,
                        onCheckedChange = { compactTiles = it },
                        icon = Icons.Rounded.DensitySmall,
                        compact = compactTiles,
                    )
                }

                // ── Section 2: Notifications ─────────────────────────────────────────────────────
                section(
                    key = "notifications",
                    title = "Notifications",
                    subtitle = "Alerts, channels, and quiet schedules",
                    icon = Icons.Rounded.Notifications,
                ) {
                    expandableOption(
                        key = "quiet_hours",
                        title = "Quiet hours",
                        valueSummary = if (quietHoursEnabled) {
                            "${formatHour(quietStartHour)} – ${formatHour(quietEndHour)}"
                        } else {
                            "Off"
                        },
                        subtitle = "Silence incoming alerts automatically overnight",
                        icon = Icons.Rounded.Bedtime,
                        compact = compactTiles,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Enable schedule",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Switch(
                                    checked = quietHoursEnabled,
                                    onCheckedChange = { quietHoursEnabled = it },
                                )
                            }

                            if (quietHoursEnabled) {
                                Text(
                                    text = "Start time",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(21, 22, 23, 0).forEach { hour ->
                                        FilterChip(
                                            selected = quietStartHour == hour,
                                            onClick = { quietStartHour = hour },
                                            label = { Text(formatHour(hour)) },
                                        )
                                    }
                                }

                                Text(
                                    text = "End time",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(6, 7, 8, 9).forEach { hour ->
                                        FilterChip(
                                            selected = quietEndHour == hour,
                                            onClick = { quietEndHour = hour },
                                            label = { Text(formatHour(hour)) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val allChannels = listOf("Messages", "Mentions", "Reminders", "Product Updates")
                    expandableOption(
                        key = "channels",
                        title = "Channels",
                        valueSummary = "${enabledChannels.size} of ${allChannels.size}",
                        subtitle = "Choose which notification categories can reach you",
                        icon = Icons.Rounded.Notifications,
                        compact = compactTiles,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            allChannels.forEach { channel ->
                                val isChecked = channel in enabledChannels
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(role = Role.Checkbox) {
                                            enabledChannels = if (isChecked) {
                                                enabledChannels - channel
                                            } else {
                                                enabledChannels + channel
                                            }
                                        }
                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = null,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = channel,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }

                    expandableOption(
                        key = "sound",
                        title = "Sound",
                        valueSummary = notificationSound.label,
                        subtitle = "Tone played when a notification arrives",
                        icon = Icons.Rounded.MusicNote,
                        compact = compactTiles,
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            NotificationSound.entries.forEach { sound ->
                                FilterChip(
                                    selected = notificationSound == sound,
                                    onClick = { notificationSound = sound },
                                    label = { Text(sound.label) },
                                )
                            }
                        }
                    }

                    toggleOption(
                        key = "vibration",
                        title = "Vibration",
                        checked = vibrationEnabled,
                        onCheckedChange = { vibrationEnabled = it },
                        icon = Icons.Rounded.Vibration,
                        compact = compactTiles,
                    )
                }

                // ── Section 3: Account & Sync ────────────────────────────────────────────────────
                section(
                    key = "account_sync",
                    title = "Account & Sync",
                    subtitle = "Identity, network, and offline storage",
                    icon = Icons.Rounded.AccountCircle,
                ) {
                    expandableOption(
                        key = "display_name",
                        title = "Display name",
                        valueSummary = displayName,
                        subtitle = "Shown to collaborators across shared workspaces",
                        icon = Icons.Rounded.Person,
                        compact = compactTiles,
                    ) {
                        Column(
                            modifier = Modifier.flowOptionEditor(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = nameDraft,
                                onValueChange = { nameDraft = it },
                                label = { Text("Display name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(onClick = {
                                    nameDraft = displayName
                                    collapse()
                                }) {
                                    Text("Cancel")
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    enabled = nameDraft.isNotBlank(),
                                    onClick = {
                                        displayName = nameDraft.trim()
                                        nameDraft = displayName
                                        collapse()
                                    },
                                ) {
                                    Text("Save")
                                }
                            }
                        }
                    }

                    expandableOption(
                        key = "sync_interval",
                        title = "Sync",
                        valueSummary = syncInterval.label,
                        subtitle = "How frequently background changes are fetched",
                        icon = Icons.Rounded.Sync,
                        compact = compactTiles,
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SyncInterval.entries.forEach { interval ->
                                FilterChip(
                                    selected = syncInterval == interval,
                                    onClick = { syncInterval = interval },
                                    label = { Text(interval.label) },
                                )
                            }
                        }
                    }

                    toggleOption(
                        key = "wifi_only",
                        title = "Wi-Fi only",
                        checked = wifiOnly,
                        onCheckedChange = { wifiOnly = it },
                        icon = Icons.Rounded.Wifi,
                        compact = compactTiles,
                    )

                    expandableOption(
                        key = "cache_limit",
                        title = "Cache",
                        valueSummary = "${cacheLimitMb.roundToInt()} MB",
                        subtitle = "Maximum disk space reserved for offline assets",
                        icon = Icons.Rounded.Storage,
                        compact = compactTiles,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Slider(
                                value = cacheLimitMb,
                                onValueChange = { cacheLimitMb = it },
                                valueRange = 50f..1000f,
                                steps = 18,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Limit: ${cacheLimitMb.roundToInt()} MB",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar("Offline cache cleared")
                                        }
                                        collapse()
                                    },
                                ) {
                                    Text("Clear cache")
                                }
                            }
                        }
                    }
                }

                // ── Section 4: Advanced ──────────────────────────────────────────────────────────
                section(
                    key = "advanced",
                    title = "Advanced",
                    subtitle = "Diagnostics, nested flow options, and reset",
                    icon = Icons.Rounded.Tune,
                ) {
                    expandableOption(
                        key = "nested_options",
                        title = "Nested options",
                        valueSummary = "${proxyMode.label} · ${if (retryCount == 0) "No retries" else "${retryCount}×"}",
                        subtitle = "A nested FlowOptions container inside an expanded option",
                        icon = Icons.Rounded.AccountTree,
                        compact = compactTiles,
                    ) {
                        FlowOptions(
                            state = nestedFlowOptionsState,
                            expansionStyle = expansionStyle,
                            sectionStyle = FlowOptionsSectionStyle.None,
                            scrollable = false,
                            layout = FlowOptionsLayout(
                                contentPadding = PaddingValues(0.dp),
                                sectionSpacing = 12.dp,
                                headerSpacing = 8.dp,
                            ),
                        ) {
                            section(
                                key = "nested_network",
                                title = "Network rules",
                                subtitle = "Follows the selected layout style and expansion mode",
                            ) {
                                expandableOption(
                                    key = "nested_proxy",
                                    title = "Proxy",
                                    valueSummary = if (proxyMode == ProxyMode.Manual) {
                                        customProxyHost.ifBlank { "Manual" }
                                    } else {
                                        proxyMode.label
                                    },
                                    subtitle = "Route outbound requests through a proxy",
                                    icon = Icons.AutoMirrored.Rounded.AltRoute,
                                    compact = compactTiles,
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            ProxyMode.entries.forEach { mode ->
                                                FilterChip(
                                                    selected = proxyMode == mode,
                                                    onClick = { proxyMode = mode },
                                                    label = { Text(mode.label) },
                                                )
                                            }
                                        }
                                        if (proxyMode == ProxyMode.Manual) {
                                            OutlinedTextField(
                                                value = customProxyHost,
                                                onValueChange = { customProxyHost = it },
                                                label = { Text("Proxy host") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }
                                }

                                expandableOption(
                                    key = "nested_retries",
                                    title = "Retries",
                                    valueSummary = if (retryCount == 0) "Off" else "$retryCount×",
                                    subtitle = "Automatic retry attempts for transient failures",
                                    icon = Icons.Rounded.Replay,
                                    compact = compactTiles,
                                ) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        listOf(0, 1, 3, 5).forEach { count ->
                                            FilterChip(
                                                selected = retryCount == count,
                                                onClick = { retryCount = count },
                                                label = { Text(if (count == 0) "Off" else "$count×") },
                                            )
                                        }
                                    }
                                }

                                toggleOption(
                                    key = "nested_tls",
                                    title = "Strict TLS",
                                    checked = strictTls,
                                    onCheckedChange = { strictTls = it },
                                    icon = Icons.Rounded.Lock,
                                    compact = compactTiles,
                                )

                                toggleOption(
                                    key = "nested_ipv6",
                                    title = "IPv6",
                                    checked = preferIpv6,
                                    onCheckedChange = { preferIpv6 = it },
                                    icon = Icons.Rounded.Language,
                                    compact = compactTiles,
                                )

                                actionOption(
                                    key = "nested_ping",
                                    title = "Ping",
                                    subtitle = "Test route",
                                    icon = Icons.Rounded.Speed,
                                    compact = compactTiles,
                                    onClick = {
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(
                                                "Route OK via ${proxyMode.label} (${if (strictTls) "Strict TLS" else "Standard TLS"})"
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }

                    expandableOption(
                        key = "log_level",
                        title = "Log level",
                        valueSummary = logLevel.label,
                        subtitle = "Controls diagnostic verbosity stored locally",
                        icon = Icons.Rounded.BugReport,
                        compact = compactTiles,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LogLevel.entries.forEach { level ->
                                RadioOptionRow(
                                    title = level.label,
                                    description = level.detail,
                                    selected = logLevel == level,
                                    onClick = { logLevel = level },
                                )
                            }
                        }
                    }

                    toggleOption(
                        key = "crash_reports",
                        title = "Crash reports",
                        checked = crashReports,
                        onCheckedChange = { crashReports = it },
                        icon = Icons.Rounded.BugReport,
                        compact = compactTiles,
                    )

                    // Inline confirmation expansion — replaces a modal confirmation dialog!
                    expandableOption(
                        key = "reset_defaults",
                        title = "Reset defaults",
                        valueSummary = "Restore",
                        subtitle = "Revert all sample preferences to their initial values",
                        icon = Icons.Rounded.RestartAlt,
                        compact = compactTiles,
                        accentColor = errorColor,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "This resets theme, accent color, notifications, and sync settings back to factory defaults.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(onClick = { collapse() }) {
                                    Text("Cancel")
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { resetAllToDefaults() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError,
                                    ),
                                ) {
                                    Text("Reset all")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RadioOptionRow(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatHour(hour24: Int): String = when {
    hour24 == 0 -> "12 AM"
    hour24 < 12 -> "$hour24 AM"
    hour24 == 12 -> "12 PM"
    else -> "${hour24 - 12} PM"
}

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun FlowOptionsSampleCollapsedPreview() {
    FlowOptionsSampleApp()
}

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun FlowOptionsSampleExpandedReflowPreview() {
    FlowOptionsSampleApp(
        initialExpandedKeys = setOf("accent"),
        initialExpansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun FlowOptionsSampleExpandedDrawerPreview() {
    FlowOptionsSampleApp(
        initialExpandedKeys = setOf("accent"),
        initialExpansionStyle = FlowOptionsExpansionStyle.RowPreservingDrawer,
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun FlowOptionsSampleSectionCardPreview() {
    FlowOptionsSampleApp(
        initialExpandedKeys = setOf("accent"),
        initialExpansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
        initialSectionStyle = FlowOptionsSectionStyle.Card,
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun FlowOptionsSampleNestedExpandedPreview() {
    FlowOptionsSampleApp(
        initialExpandedKeys = setOf("nested_options"),
        initialExpansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
        initialNestedExpandedKeys = setOf("nested_proxy"),
    )
}
