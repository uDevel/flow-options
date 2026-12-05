package com.udevel.flow.options

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.udevel.flow.options.lib.FlowOptionCard
import com.udevel.flow.options.lib.FlowOptionDrawerTriggerTile
import com.udevel.flow.options.lib.FlowOptionToggleTile
import com.udevel.flow.options.lib.FlowOptions
import com.udevel.flow.options.lib.FlowOptionsExpansionStyle
import com.udevel.flow.options.lib.FlowOptionsState
import com.udevel.flow.options.lib.rememberFlowOptionsState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalTestApi::class)
class FlowOptionComponentsTest {

    private val longSummary =
        "Choose how the interface adapts to light and dark environments across all screens and themes"

    @Test
    fun collapsedFlowOptionCardWithLongValueSummaryKeepsChevronInsideBounds() = runComposeUiTest {
        lateinit var density: Density
        setContent {
            density = LocalDensity.current
            MaterialTheme {
                FlowOptions(
                    modifier = Modifier.width(320.dp),
                    state = rememberFlowOptionsState(),
                    expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                    autoBringIntoView = false,
                    contentPadding = PaddingValues(16.dp),
                    scrollable = false,
                ) {
                    section(key = "appearance") {
                        item(key = "long_theme") {
                            FlowOptionCard(
                                title = "Theme",
                                valueSummary = longSummary,
                                icon = Icons.Rounded.DarkMode,
                                isExpanded = isExpanded,
                                onToggle = ::toggle,
                                modifier = Modifier.testTag("long_card"),
                            ) {}
                        }
                        item(key = "short_accent") {
                            FlowOptionCard(
                                title = "Accent",
                                valueSummary = "Indigo",
                                isExpanded = isExpanded,
                                onToggle = ::toggle,
                                modifier = Modifier.testTag("short_card"),
                            ) {}
                        }
                    }
                }
            }
        }

        val expectedChevronPx = with(density) { 18.dp.toPx() }
        val cardBounds = onNodeWithTag("long_card", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val chevronBounds = onNodeWithContentDescription("Expand Theme", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val shortCardBounds = onNodeWithTag("short_card", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot

        assertTrue(
            "Chevron should keep its full 18.dp width (expected >= ${expectedChevronPx - 1f}px, was ${chevronBounds.width}px)",
            chevronBounds.width >= expectedChevronPx - 1f,
        )
        assertTrue(
            "Chevron right (${chevronBounds.right}) should stay inside card right (${cardBounds.right})",
            chevronBounds.right <= cardBounds.right + 0.5f,
        )
        assertTrue(
            "Short collapsed card should stay compact (was ${shortCardBounds.width}px vs full ${cardBounds.width}px)",
            shortCardBounds.width < cardBounds.width - expectedChevronPx,
        )
    }

    @Test
    fun drawerTriggerTileWithLongValueSummaryKeepsChevronInsideBounds() = runComposeUiTest {
        lateinit var density: Density
        setContent {
            density = LocalDensity.current
            MaterialTheme {
                FlowOptions(
                    modifier = Modifier.width(320.dp),
                    state = rememberFlowOptionsState(),
                    expansionStyle = FlowOptionsExpansionStyle.RowPreservingDrawer,
                    autoBringIntoView = false,
                    contentPadding = PaddingValues(16.dp),
                    scrollable = false,
                ) {
                    section(key = "appearance") {
                        item(key = "long_theme") {
                            FlowOptionDrawerTriggerTile(
                                title = "Theme",
                                valueSummary = longSummary,
                                icon = Icons.Rounded.DarkMode,
                                isExpanded = isExpanded,
                                onToggle = ::toggle,
                                modifier = Modifier.testTag("long_tile"),
                            )
                        }
                        item(key = "short_accent") {
                            FlowOptionDrawerTriggerTile(
                                title = "Accent",
                                valueSummary = "Indigo",
                                isExpanded = isExpanded,
                                onToggle = ::toggle,
                                modifier = Modifier.testTag("short_tile"),
                            )
                        }
                    }
                }
            }
        }

        val expectedChevronPx = with(density) { 18.dp.toPx() }
        val tileBounds = onNodeWithTag("long_tile", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val chevronBounds = onNodeWithContentDescription("Expand Theme", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val shortTileBounds = onNodeWithTag("short_tile", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot

        assertTrue(
            "Chevron should keep its full 18.dp width (expected >= ${expectedChevronPx - 1f}px, was ${chevronBounds.width}px)",
            chevronBounds.width >= expectedChevronPx - 1f,
        )
        assertTrue(
            "Chevron right (${chevronBounds.right}) should stay inside tile right (${tileBounds.right})",
            chevronBounds.right <= tileBounds.right + 0.5f,
        )
        assertTrue(
            "Short drawer tile should stay compact (was ${shortTileBounds.width}px vs full ${tileBounds.width}px)",
            shortTileBounds.width < tileBounds.width - expectedChevronPx,
        )
    }

    @Test
    fun collapsedCardWithLongTitleKeepsBadgeAndChevronInsideBounds() = runComposeUiTest {
        lateinit var density: Density
        val longTitle = "Extremely long option title that exceeds the available width of a single flow row"
        setContent {
            density = LocalDensity.current
            MaterialTheme {
                FlowOptions(
                    modifier = Modifier.width(320.dp),
                    state = rememberFlowOptionsState(),
                    expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                    autoBringIntoView = false,
                    contentPadding = PaddingValues(16.dp),
                    scrollable = false,
                ) {
                    section(key = "appearance") {
                        item(key = "long_title") {
                            FlowOptionCard(
                                title = longTitle,
                                valueSummary = "System",
                                icon = Icons.Rounded.DarkMode,
                                badge = {
                                    Box(modifier = Modifier.size(10.dp).testTag("title_badge"))
                                },
                                isExpanded = isExpanded,
                                onToggle = ::toggle,
                                modifier = Modifier.testTag("long_title_card"),
                            ) {}
                        }
                    }
                }
            }
        }

        val expectedChevronPx = with(density) { 18.dp.toPx() }
        val expectedBadgePx = with(density) { 10.dp.toPx() }
        val cardBounds = onNodeWithTag("long_title_card", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val badgeBounds = onNodeWithTag("title_badge", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val chevronBounds = onNodeWithContentDescription("Expand $longTitle", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot

        assertTrue(
            "Badge should keep its full 10.dp width (was ${badgeBounds.width}px)",
            badgeBounds.width >= expectedBadgePx - 1f,
        )
        assertTrue(
            "Chevron should keep its full 18.dp width (was ${chevronBounds.width}px)",
            chevronBounds.width >= expectedChevronPx - 1f,
        )
        assertTrue(
            "Badge should stay to the left of chevron",
            badgeBounds.right <= chevronBounds.left + 0.5f,
        )
        assertTrue(
            "Chevron right (${chevronBounds.right}) should stay inside card right (${cardBounds.right})",
            chevronBounds.right <= cardBounds.right + 0.5f,
        )
    }

    @Test
    fun drawerTriggerTileWithLongTitleKeepsBadgeAndChevronInsideBounds() = runComposeUiTest {
        lateinit var density: Density
        val longTitle = "Extremely long option title that exceeds the available width of a single flow row"
        setContent {
            density = LocalDensity.current
            MaterialTheme {
                FlowOptions(
                    modifier = Modifier.width(320.dp),
                    state = rememberFlowOptionsState(),
                    expansionStyle = FlowOptionsExpansionStyle.RowPreservingDrawer,
                    autoBringIntoView = false,
                    contentPadding = PaddingValues(16.dp),
                    scrollable = false,
                ) {
                    section(key = "appearance") {
                        item(key = "long_title") {
                            FlowOptionDrawerTriggerTile(
                                title = longTitle,
                                valueSummary = "System",
                                icon = Icons.Rounded.DarkMode,
                                badge = {
                                    Box(modifier = Modifier.size(10.dp).testTag("drawer_title_badge"))
                                },
                                isExpanded = isExpanded,
                                onToggle = ::toggle,
                                modifier = Modifier.testTag("long_title_drawer_tile"),
                            )
                        }
                    }
                }
            }
        }

        val expectedChevronPx = with(density) { 18.dp.toPx() }
        val expectedBadgePx = with(density) { 10.dp.toPx() }
        val tileBounds = onNodeWithTag("long_title_drawer_tile", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val badgeBounds = onNodeWithTag("drawer_title_badge", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val chevronBounds = onNodeWithContentDescription("Expand $longTitle", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot

        assertTrue(
            "Badge should keep its full 10.dp width (was ${badgeBounds.width}px)",
            badgeBounds.width >= expectedBadgePx - 1f,
        )
        assertTrue(
            "Chevron should keep its full 18.dp width (was ${chevronBounds.width}px)",
            chevronBounds.width >= expectedChevronPx - 1f,
        )
        assertTrue(
            "Badge should stay to the left of chevron",
            badgeBounds.right <= chevronBounds.left + 0.5f,
        )
        assertTrue(
            "Chevron right (${chevronBounds.right}) should stay inside tile right (${tileBounds.right})",
            chevronBounds.right <= tileBounds.right + 0.5f,
        )
    }

    @Test
    fun checkedToggleTileWithLongTitleReservesTrailingCheckAndShortTitleStaysCompact() = runComposeUiTest {
        lateinit var density: Density
        val longTitle = "Extremely long toggle title that exceeds the available width of a single flow row"
        setContent {
            density = LocalDensity.current
            MaterialTheme {
                FlowOptions(
                    modifier = Modifier.width(320.dp),
                    state = rememberFlowOptionsState(),
                    expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                    autoBringIntoView = false,
                    contentPadding = PaddingValues(16.dp),
                    scrollable = false,
                ) {
                    section(key = "appearance") {
                        item(key = "long_toggle") {
                            FlowOptionToggleTile(
                                title = longTitle,
                                checked = true,
                                onCheckedChange = {},
                                icon = Icons.Rounded.DarkMode,
                                modifier = Modifier.testTag("long_toggle"),
                            )
                        }
                        item(key = "short_toggle") {
                            FlowOptionToggleTile(
                                title = "Sound",
                                checked = true,
                                onCheckedChange = {},
                                modifier = Modifier.testTag("short_toggle"),
                            )
                        }
                    }
                }
            }
        }

        val expectedCheckPx = with(density) { 18.dp.toPx() }
        // 8.dp Row item spacing + 18.dp check circle + 14.dp end padding.
        val expectedTrailingReservedPx = with(density) { (8.dp + 18.dp + 14.dp).toPx() }
        val longTileBounds = onNodeWithTag("long_toggle", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val longTitleBounds = onNodeWithText(longTitle, useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val shortTileBounds = onNodeWithTag("short_toggle", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot

        val trailingReservedPx = longTileBounds.right - longTitleBounds.right
        assertTrue(
            "Checked toggle should reserve full trailing check space inside tile " +
                "(expected >= ${expectedTrailingReservedPx - 1f}px, was ${trailingReservedPx}px)",
            trailingReservedPx >= expectedTrailingReservedPx - 1f,
        )
        assertTrue(
            "Short checked toggle should stay compact (was ${shortTileBounds.width}px vs full ${longTileBounds.width}px)",
            shortTileBounds.width < longTileBounds.width - expectedCheckPx,
        )
    }

    @Test
    fun accessibilitySemanticsExposeHeadingsStatesExpandCollapseAndToggleableState() = runComposeUiTest {
        val reflowState = FlowOptionsState()
        val drawerState = FlowOptionsState()
        var soundEnabled by mutableStateOf(false)

        setContent {
            MaterialTheme {
                Column(modifier = Modifier.width(320.dp)) {
                    FlowOptions(
                        state = reflowState,
                        expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                        autoBringIntoView = false,
                        scrollable = false,
                    ) {
                        section(key = "appearance", title = "Appearance") {
                            expandableOption(key = "theme", title = "Theme", valueSummary = "System") {
                                Text("Theme controls")
                            }
                            toggleOption(
                                key = "sound",
                                title = "Sound",
                                checked = soundEnabled,
                                onCheckedChange = { soundEnabled = it },
                            )
                        }
                    }
                    FlowOptions(
                        state = drawerState,
                        expansionStyle = FlowOptionsExpansionStyle.RowPreservingDrawer,
                        autoBringIntoView = false,
                        scrollable = false,
                    ) {
                        section(key = "audio", title = "Audio") {
                            expandableOption(key = "chime", title = "Chime") {
                                Text("Chime controls")
                            }
                        }
                    }
                }
            }
        }

        // Section headers expose heading semantics.
        onNodeWithText("Appearance").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        onNodeWithText("Audio").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))

        // FlowOptionCard exposes stateDescription and expand/collapse accessibility actions.
        onNodeWithText("Theme")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand))
            .performSemanticsAction(SemanticsActions.Expand)
        waitForIdle()
        assertTrue("Semantic Expand action should expand reflow card", reflowState.isExpanded("theme"))
        onNodeWithText("Theme")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse))
            .performSemanticsAction(SemanticsActions.Collapse)
        waitForIdle()
        assertTrue("Semantic Collapse action should collapse reflow card", !reflowState.isExpanded("theme"))

        // FlowOptionDrawerTriggerTile exposes stateDescription and expand/collapse actions,
        // and the opened FlowOptionDrawerPanel exposes its title as a heading.
        onNodeWithText("Chime")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand))
            .performSemanticsAction(SemanticsActions.Expand)
        waitForIdle()
        assertTrue("Semantic Expand action should expand drawer tile", drawerState.isExpanded("chime"))
        onNode(hasText("Chime") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .assertExists()
        onNode(hasText("Chime") and SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse))
            .performSemanticsAction(SemanticsActions.Collapse)
        waitForIdle()
        assertTrue("Semantic Collapse action should collapse drawer tile", !drawerState.isExpanded("chime"))

        // FlowOptionToggleTile exposes real ToggleableState semantics.
        onNodeWithText("Sound")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
            .performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
        assertEquals(true, soundEnabled)
        onNodeWithText("Sound")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
    }

    @Test
    fun narrowFlowOptionCardAnchorsChevronInsideBoundsInLtrAndRtl() = runComposeUiTest {
        lateinit var density: Density
        // 14.dp start padding + 18.dp chevron + 14.dp end padding = 46.dp, leaving 18.dp inside the
        // header row so the 10.dp header spacing cannot fit.
        setContent {
            density = LocalDensity.current
            MaterialTheme {
                Column {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Box(modifier = Modifier.width(46.dp)) {
                            FlowOptionCard(
                                title = "Theme",
                                isExpanded = false,
                                onToggle = {},
                                modifier = Modifier.testTag("narrow_ltr_card"),
                            ) {}
                        }
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Box(modifier = Modifier.width(46.dp)) {
                            FlowOptionCard(
                                title = "Accent",
                                isExpanded = false,
                                onToggle = {},
                                modifier = Modifier.testTag("narrow_rtl_card"),
                            ) {}
                        }
                    }
                }
            }
        }

        val expectedChevronPx = with(density) { 18.dp.toPx() }

        val ltrCardBounds = onNodeWithTag("narrow_ltr_card", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val ltrChevronBounds = onNodeWithContentDescription("Expand Theme", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "LTR narrow chevron should keep full width (was ${ltrChevronBounds.width}px)",
            ltrChevronBounds.width >= expectedChevronPx - 1f,
        )
        assertTrue(
            "LTR narrow chevron ($ltrChevronBounds) should stay inside card ($ltrCardBounds)",
            ltrChevronBounds.left >= ltrCardBounds.left - 0.5f &&
                ltrChevronBounds.right <= ltrCardBounds.right + 0.5f,
        )

        val rtlCardBounds = onNodeWithTag("narrow_rtl_card", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val rtlChevronBounds = onNodeWithContentDescription("Expand Accent", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "RTL narrow chevron should keep full width (was ${rtlChevronBounds.width}px)",
            rtlChevronBounds.width >= expectedChevronPx - 1f,
        )
        assertTrue(
            "RTL narrow chevron ($rtlChevronBounds) should stay inside card ($rtlCardBounds)",
            rtlChevronBounds.left >= rtlCardBounds.left - 0.5f &&
                rtlChevronBounds.right <= rtlCardBounds.right + 0.5f,
        )
    }
}
