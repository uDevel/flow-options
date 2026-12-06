package com.udevel.flow.options

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import com.udevel.flow.options.lib.FlowOptionActionTile
import com.udevel.flow.options.lib.FlowOptionCard
import com.udevel.flow.options.lib.FlowOptionDrawerPanel
import com.udevel.flow.options.lib.FlowOptionDrawerTriggerTile
import com.udevel.flow.options.lib.FlowOptionSectionCard
import com.udevel.flow.options.lib.FlowOptionSectionDivider
import com.udevel.flow.options.lib.FlowOptionSectionHeader
import com.udevel.flow.options.lib.FlowOptionSectionHeaderColors
import com.udevel.flow.options.lib.FlowOptionToggleTile
import com.udevel.flow.options.lib.FlowOptions
import com.udevel.flow.options.lib.FlowOptionsDefaults
import com.udevel.flow.options.lib.FlowOptionsExpansionMode
import com.udevel.flow.options.lib.FlowOptionsExpansionStyle
import com.udevel.flow.options.lib.FlowOptionsSectionStyle
import com.udevel.flow.options.lib.FlowOptionsState
import com.udevel.flow.options.lib.rememberFlowOptionsState
import kotlin.math.abs
import kotlin.math.ceil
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

    @Test
    fun dividerSectionStyleRendersBetweenAdjacentSectionsWithBalancedSpacing() = runComposeUiTest {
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
                    sectionSpacing = 24.dp,
                    scrollable = false,
                    sectionStyle = FlowOptionsSectionStyle.Divider,
                    sectionDivider = {
                        FlowOptionSectionDivider(modifier = Modifier.testTag("section_divider"))
                    },
                ) {
                    section(key = "first", title = "First") {
                        item(key = "a") {
                            FlowOptionToggleTile(
                                title = "Alpha",
                                checked = false,
                                onCheckedChange = {},
                                modifier = Modifier.testTag("tile_alpha"),
                            )
                        }
                    }
                    section(key = "second", title = "Second") {
                        item(key = "b") {
                            FlowOptionToggleTile(
                                title = "Beta",
                                checked = false,
                                onCheckedChange = {},
                            )
                        }
                    }
                    section(key = "third", title = "Third") {
                        item(key = "c") {
                            FlowOptionToggleTile(
                                title = "Gamma",
                                checked = false,
                                onCheckedChange = {},
                            )
                        }
                    }
                }
            }
        }

        val dividers = onAllNodesWithTag("section_divider", useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals("Expected one divider between each pair of adjacent sections", 2, dividers.size)

        val alphaBounds = onNodeWithTag("tile_alpha", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val firstDividerBounds = dividers[0].boundsInRoot
        val secondHeaderBounds = onNodeWithText("Second", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val expectedHalfSpacingPx = with(density) { 12.dp.toPx() }

        val gapAbove = firstDividerBounds.top - alphaBounds.bottom
        val gapBelow = secondHeaderBounds.top - firstDividerBounds.bottom
        assertTrue(
            "Expected ~${expectedHalfSpacingPx}px above divider, was ${gapAbove}px",
            abs(gapAbove - expectedHalfSpacingPx) <= 1.5f,
        )
        assertTrue(
            "Expected ~${expectedHalfSpacingPx}px below divider, was ${gapBelow}px",
            abs(gapBelow - expectedHalfSpacingPx) <= 1.5f,
        )
    }

    @Test
    fun noneSectionStyleOmitsDividersAndUsesFullSectionSpacing() = runComposeUiTest {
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
                    sectionSpacing = 24.dp,
                    scrollable = false,
                    sectionStyle = FlowOptionsSectionStyle.None,
                    sectionDivider = {
                        FlowOptionSectionDivider(modifier = Modifier.testTag("section_divider"))
                    },
                ) {
                    section(key = "first", title = "First") {
                        item(key = "a") {
                            FlowOptionToggleTile(
                                title = "Alpha",
                                checked = false,
                                onCheckedChange = {},
                                modifier = Modifier.testTag("tile_alpha"),
                            )
                        }
                    }
                    section(key = "second", title = "Second") {
                        item(key = "b") {
                            FlowOptionToggleTile(
                                title = "Beta",
                                checked = false,
                                onCheckedChange = {},
                            )
                        }
                    }
                }
            }
        }

        val dividers = onAllNodesWithTag("section_divider", useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals("Expected no dividers in None section style", 0, dividers.size)

        val alphaBounds = onNodeWithTag("tile_alpha", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val secondHeaderBounds = onNodeWithText("Second", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val expectedSpacingPx = with(density) { 24.dp.toPx() }
        val actualSpacingPx = secondHeaderBounds.top - alphaBounds.bottom
        assertTrue(
            "Expected ~${expectedSpacingPx}px between sections without divider, was ${actualSpacingPx}px",
            abs(actualSpacingPx - expectedSpacingPx) <= 1.5f,
        )
    }

    @Test
    fun cardSectionStyleWrapsEachSectionAndOmitsDividers() = runComposeUiTest {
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
                    sectionSpacing = 16.dp,
                    scrollable = false,
                    sectionStyle = FlowOptionsSectionStyle.Card,
                    sectionDivider = {
                        FlowOptionSectionDivider(modifier = Modifier.testTag("section_divider"))
                    },
                    sectionCard = { content ->
                        FlowOptionSectionCard(
                            modifier = Modifier.testTag("section_card"),
                            content = content,
                        )
                    },
                ) {
                    section(key = "first", title = "First") {
                        item(key = "a") {
                            FlowOptionToggleTile(
                                title = "Alpha",
                                checked = false,
                                onCheckedChange = {},
                                modifier = Modifier.testTag("tile_alpha"),
                            )
                        }
                    }
                    section(key = "second", title = "Second") {
                        item(key = "b") {
                            FlowOptionToggleTile(
                                title = "Beta",
                                checked = false,
                                onCheckedChange = {},
                            )
                        }
                    }
                }
            }
        }

        val dividers = onAllNodesWithTag("section_divider", useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals("Expected no dividers in Card section style", 0, dividers.size)

        val cards = onAllNodesWithTag("section_card", useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals("Expected one card per section", 2, cards.size)

        val firstCardBounds = cards[0].unclippedBoundsInRoot()
        val secondCardBounds = cards[1].unclippedBoundsInRoot()
        val alphaBounds = onNodeWithTag("tile_alpha", useUnmergedTree = true)
            .fetchSemanticsNode().unclippedBoundsInRoot()
        val secondHeaderBounds = onNodeWithText("Second", useUnmergedTree = true)
            .fetchSemanticsNode().unclippedBoundsInRoot()

        assertTrue(
            "Alpha tile ($alphaBounds) should sit inside first section card ($firstCardBounds)",
            alphaBounds.left >= firstCardBounds.left &&
                alphaBounds.right <= firstCardBounds.right &&
                alphaBounds.top >= firstCardBounds.top &&
                alphaBounds.bottom <= firstCardBounds.bottom,
        )
        assertTrue(
            "Second header ($secondHeaderBounds) should sit inside second section card ($secondCardBounds)",
            secondHeaderBounds.left >= secondCardBounds.left &&
                secondHeaderBounds.right <= secondCardBounds.right &&
                secondHeaderBounds.top >= secondCardBounds.top &&
                secondHeaderBounds.bottom <= secondCardBounds.bottom,
        )

        val expectedCardGapPx = with(density) { 16.dp.toPx() }
        val actualCardGapPx = secondCardBounds.top - firstCardBounds.bottom
        assertTrue(
            "Expected ~${expectedCardGapPx}px gap between section cards, was ${actualCardGapPx}px",
            abs(actualCardGapPx - expectedCardGapPx) <= 1.5f,
        )
    }

    @Test
    fun switchingSectionStylePreservesRememberedItemState() = runComposeUiTest {
        val state = FlowOptionsState(initialExpandedKeys = setOf("name"))
        var sectionStyle by mutableStateOf(FlowOptionsSectionStyle.Divider)
        var draftSetter: ((String) -> Unit)? = null

        setContent {
            MaterialTheme {
                FlowOptions(
                    modifier = Modifier.width(320.dp),
                    state = state,
                    expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                    autoBringIntoView = false,
                    scrollable = false,
                    sectionStyle = sectionStyle,
                ) {
                    section(key = "account", title = "Account") {
                        expandableOption(key = "name", title = "Display name") {
                            var draft by remember { mutableStateOf("Initial") }
                            draftSetter = { draft = it }
                            Text(draft, modifier = Modifier.testTag("draft_value"))
                        }
                    }
                }
            }
        }

        runOnIdle { draftSetter?.invoke("Unsaved Edit") }
        onNodeWithTag("draft_value").assert(hasText("Unsaved Edit"))

        runOnIdle { sectionStyle = FlowOptionsSectionStyle.Card }
        onNodeWithTag("draft_value").assert(hasText("Unsaved Edit"))

        runOnIdle { sectionStyle = FlowOptionsSectionStyle.None }
        onNodeWithTag("draft_value").assert(hasText("Unsaved Edit"))

        runOnIdle { sectionStyle = FlowOptionsSectionStyle.Divider }
        onNodeWithTag("draft_value").assert(hasText("Unsaved Edit"))
    }

    @Test
    fun togglingFlowOptionToggleTileKeepsWidthAndTitleUnclipped() = runComposeUiTest {
        var checked by mutableStateOf(false)

        setContent {
            MaterialTheme {
                FlowOptions(
                    modifier = Modifier.width(360.dp),
                    state = rememberFlowOptionsState(),
                    expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                    autoBringIntoView = false,
                    scrollable = false,
                ) {
                    section(key = "alerts") {
                        item(key = "notify") {
                            FlowOptionToggleTile(
                                title = "Notifications",
                                icon = Icons.Rounded.DarkMode,
                                checked = checked,
                                onCheckedChange = { checked = it },
                                modifier = Modifier.testTag("toggle_notify"),
                            )
                        }
                        item(key = "sibling") {
                            FlowOptionToggleTile(
                                title = "Sounds",
                                checked = false,
                                onCheckedChange = {},
                                modifier = Modifier.testTag("toggle_sibling"),
                            )
                        }
                    }
                }
            }
        }

        waitForIdle()
        val uncheckedTile = onNodeWithTag("toggle_notify", useUnmergedTree = true)
            .fetchSemanticsNode().unclippedBoundsInRoot()
        val uncheckedTitle = onNodeWithText("Notifications", useUnmergedTree = true)
            .fetchSemanticsNode().unclippedBoundsInRoot()
        val uncheckedSibling = onNodeWithTag("toggle_sibling", useUnmergedTree = true)
            .fetchSemanticsNode().unclippedBoundsInRoot()

        var firstFailure: String? = null
        fun recordCheck(condition: Boolean, message: () -> String) {
            if (!condition && firstFailure == null) {
                firstFailure = message()
            }
        }

        mainClock.autoAdvance = false
        runOnIdle { checked = true }
        for (frame in 1..20) {
            mainClock.advanceTimeByFrame()
            val tile = onNodeWithTag("toggle_notify", useUnmergedTree = true)
                .fetchSemanticsNode().unclippedBoundsInRoot()
            val title = onNodeWithText("Notifications", useUnmergedTree = true)
                .fetchSemanticsNode().unclippedBoundsInRoot()
            val sibling = onNodeWithTag("toggle_sibling", useUnmergedTree = true)
                .fetchSemanticsNode().unclippedBoundsInRoot()

            recordCheck(abs(tile.width - uncheckedTile.width) <= 1f) {
                "Frame $frame: toggle tile width changed on check " +
                    "(unchecked=${uncheckedTile.width}, current=${tile.width})"
            }
            recordCheck(abs(title.width - uncheckedTitle.width) <= 1f) {
                "Frame $frame: toggle title width changed or clipped on check " +
                    "(unchecked=${uncheckedTitle.width}, current=${title.width})"
            }
            recordCheck(abs(sibling.left - uncheckedSibling.left) <= 1f) {
                "Frame $frame: sibling tile shifted horizontally when toggling " +
                    "(unchecked=${uncheckedSibling.left}, current=${sibling.left})"
            }
        }
        mainClock.autoAdvance = true
        waitForIdle()
        firstFailure?.let { throw AssertionError(it) }
    }

    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.O)
    @Test
    fun cardSectionStyleRendersTonalSurfacesAndBordersInLightTheme() {
        assertCardTonalRendering(lightColorScheme())
    }

    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.O)
    @Test
    fun cardSectionStyleRendersTonalSurfacesAndBordersInDarkTheme() {
        assertCardTonalRendering(darkColorScheme())
    }

    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.O)
    @Test
    fun nestedNonCardFlowOptionsAndRuntimeSectionStyleSwitchUpdateTonalStyling() = runComposeUiTest {
        val colorScheme = lightColorScheme()
        var sectionStyle by mutableStateOf(FlowOptionsSectionStyle.Card)
        val outerState = FlowOptionsState(
            initialExpandedKeys = setOf("outer_expanded"),
            initialExpansionMode = FlowOptionsExpansionMode.Multiple,
        )
        val nestedNoneState = FlowOptionsState()
        val nestedDividerState = FlowOptionsState()
        lateinit var density: Density

        setContent {
            density = LocalDensity.current
            MaterialTheme(colorScheme = colorScheme) {
                Surface(color = colorScheme.surface) {
                    FlowOptions(
                        modifier = Modifier.width(360.dp),
                        state = outerState,
                        expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                        autoBringIntoView = false,
                        scrollable = false,
                        sectionStyle = sectionStyle,
                    ) {
                        section(key = "outer", title = "Outer") {
                            item(key = "outer_resting") {
                                FlowOptionCard(
                                    title = "Resting",
                                    isExpanded = isExpanded,
                                    onToggle = ::toggle,
                                    modifier = Modifier.testTag("outer_resting"),
                                ) {
                                    Text("Resting details")
                                }
                            }
                            item(key = "outer_expanded") {
                                FlowOptionCard(
                                    title = "Expanded",
                                    isExpanded = isExpanded,
                                    onToggle = ::toggle,
                                    modifier = Modifier.testTag("outer_expanded"),
                                ) {
                                    Column {
                                        FlowOptions(
                                            state = nestedNoneState,
                                            expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                                            autoBringIntoView = false,
                                            scrollable = false,
                                            contentPadding = PaddingValues(0.dp),
                                            sectionStyle = FlowOptionsSectionStyle.None,
                                        ) {
                                            section(key = "nested_none") {
                                                item(key = "nested_none_tile") {
                                                    FlowOptionCard(
                                                        title = "Nested None",
                                                        isExpanded = isExpanded,
                                                        onToggle = ::toggle,
                                                        modifier = Modifier.testTag("nested_none_tile"),
                                                    ) {
                                                        Text("Nested None content")
                                                    }
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        FlowOptions(
                                            state = nestedDividerState,
                                            expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                                            autoBringIntoView = false,
                                            scrollable = false,
                                            contentPadding = PaddingValues(0.dp),
                                            sectionStyle = FlowOptionsSectionStyle.Divider,
                                        ) {
                                            section(key = "nested_divider") {
                                                item(key = "nested_divider_tile") {
                                                    FlowOptionCard(
                                                        title = "Nested Divider",
                                                        isExpanded = isExpanded,
                                                        onToggle = ::toggle,
                                                        modifier = Modifier.testTag("nested_divider_tile"),
                                                    ) {
                                                        Text("Nested Divider content")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        waitForIdle()
        val restingBorderOnLow = colorScheme.outlineVariant.copy(alpha = 0.7f)
            .compositeOver(colorScheme.surfaceContainerLow)
        val expandedAccentOnHighest = colorScheme.primary.copy(alpha = 0.55f)
            .compositeOver(colorScheme.surfaceContainerHighest)
        val expandedAccentOnHigh = colorScheme.primary.copy(alpha = 0.55f)
            .compositeOver(colorScheme.surfaceContainerHigh)

        // Outer Card mode: tonal borderless resting tile, surfaceContainerHighest expanded card,
        // while nested None/Divider containers keep their outlined surfaceContainerLow styling.
        onNodeWithTag("outer_resting", useUnmergedTree = true).assertTileSurfaceAndBorder(
            density = density,
            expectedFill = colorScheme.surfaceContainerHigh,
            expectedBorder = null,
            label = "outer_resting in Card mode",
        )
        onNodeWithTag("outer_expanded", useUnmergedTree = true).assertTileSurfaceAndBorder(
            density = density,
            expectedFill = colorScheme.surfaceContainerHighest,
            expectedBorder = expandedAccentOnHighest,
            borderWidthDp = 1.5.dp,
            label = "outer_expanded in Card mode",
        )
        onNodeWithTag("nested_none_tile", useUnmergedTree = true).assertTileSurfaceAndBorder(
            density = density,
            expectedFill = colorScheme.surfaceContainerLow,
            expectedBorder = restingBorderOnLow,
            label = "nested_none_tile inside Card mode",
        )
        onNodeWithTag("nested_divider_tile", useUnmergedTree = true).assertTileSurfaceAndBorder(
            density = density,
            expectedFill = colorScheme.surfaceContainerLow,
            expectedBorder = restingBorderOnLow,
            label = "nested_divider_tile inside Card mode",
        )

        // Runtime switch to Divider mode updates outer tiles while keeping nested tiles outlined.
        runOnIdle { sectionStyle = FlowOptionsSectionStyle.Divider }
        waitForIdle()

        onNodeWithTag("outer_resting", useUnmergedTree = true).assertTileSurfaceAndBorder(
            density = density,
            expectedFill = colorScheme.surfaceContainerLow,
            expectedBorder = restingBorderOnLow,
            label = "outer_resting after switching to Divider mode",
        )
        onNodeWithTag("outer_expanded", useUnmergedTree = true).assertTileSurfaceAndBorder(
            density = density,
            expectedFill = colorScheme.surfaceContainerHigh,
            expectedBorder = expandedAccentOnHigh,
            borderWidthDp = 1.5.dp,
            label = "outer_expanded after switching to Divider mode",
        )
        onNodeWithTag("nested_none_tile", useUnmergedTree = true).assertTileSurfaceAndBorder(
            density = density,
            expectedFill = colorScheme.surfaceContainerLow,
            expectedBorder = restingBorderOnLow,
            label = "nested_none_tile after switching outer to Divider mode",
        )

        // Runtime switch back to Card mode restores borderless tonal styling.
        runOnIdle { sectionStyle = FlowOptionsSectionStyle.Card }
        waitForIdle()

        onNodeWithTag("outer_resting", useUnmergedTree = true).assertTileSurfaceAndBorder(
            density = density,
            expectedFill = colorScheme.surfaceContainerHigh,
            expectedBorder = null,
            label = "outer_resting after switching back to Card mode",
        )
        onNodeWithTag("outer_expanded", useUnmergedTree = true).assertTileSurfaceAndBorder(
            density = density,
            expectedFill = colorScheme.surfaceContainerHighest,
            expectedBorder = expandedAccentOnHighest,
            borderWidthDp = 1.5.dp,
            label = "outer_expanded after switching back to Card mode",
        )
    }

    private fun assertCardTonalRendering(colorScheme: ColorScheme) = runComposeUiTest {
        val reflowState = FlowOptionsState(
            initialExpandedKeys = setOf("expanded_card"),
            initialExpansionMode = FlowOptionsExpansionMode.Multiple,
        )
        val drawerState = FlowOptionsState(
            initialExpandedKeys = setOf("expanded_drawer"),
            initialExpansionMode = FlowOptionsExpansionMode.Multiple,
        )
        lateinit var density: Density

        setContent {
            density = LocalDensity.current
            MaterialTheme(colorScheme = colorScheme) {
                Surface(color = colorScheme.surface) {
                    Column(modifier = Modifier.width(360.dp)) {
                        FlowOptions(
                            state = reflowState,
                            expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                            autoBringIntoView = false,
                            scrollable = false,
                            contentPadding = PaddingValues(12.dp),
                            sectionStyle = FlowOptionsSectionStyle.Card,
                            sectionCard = { content ->
                                FlowOptionSectionCard(
                                    modifier = Modifier.testTag("section_card_reflow"),
                                    content = content,
                                )
                            },
                        ) {
                            section(key = "reflow") {
                                item(key = "resting_card") {
                                    FlowOptionCard(
                                        title = "Resting",
                                        isExpanded = isExpanded,
                                        onToggle = ::toggle,
                                        modifier = Modifier.testTag("resting_card"),
                                    ) {
                                        Text("Body")
                                    }
                                }
                                item(key = "resting_toggle") {
                                    FlowOptionToggleTile(
                                        title = "Toggle",
                                        checked = false,
                                        onCheckedChange = {},
                                        modifier = Modifier.testTag("resting_toggle"),
                                    )
                                }
                                item(key = "resting_action") {
                                    FlowOptionActionTile(
                                        title = "Action",
                                        onClick = {},
                                        modifier = Modifier.testTag("resting_action"),
                                    )
                                }
                                item(key = "expanded_card") {
                                    FlowOptionCard(
                                        title = "Expanded",
                                        isExpanded = isExpanded,
                                        onToggle = ::toggle,
                                        modifier = Modifier.testTag("expanded_card"),
                                    ) {
                                        Text("Expanded body")
                                    }
                                }
                            }
                        }

                        FlowOptions(
                            state = drawerState,
                            expansionStyle = FlowOptionsExpansionStyle.RowPreservingDrawer,
                            autoBringIntoView = false,
                            scrollable = false,
                            contentPadding = PaddingValues(12.dp),
                            sectionStyle = FlowOptionsSectionStyle.Card,
                            sectionCard = { content ->
                                FlowOptionSectionCard(
                                    modifier = Modifier.testTag("section_card_hairline"),
                                    borderColor = colorScheme.primary,
                                    borderWidth = Dp.Hairline,
                                    content = content,
                                )
                            },
                        ) {
                            section(key = "drawer") {
                                item(
                                    key = "resting_drawer",
                                    drawerContent = { _ -> Text("Hidden") },
                                ) {
                                    FlowOptionDrawerTriggerTile(
                                        title = "Resting Drawer",
                                        isExpanded = isExpanded,
                                        onToggle = ::toggle,
                                        modifier = Modifier.testTag("resting_drawer"),
                                    )
                                }
                                item(
                                    key = "expanded_drawer",
                                    drawerContent = { anchorCenterXProvider ->
                                        FlowOptionDrawerPanel(
                                            title = "Expanded Drawer",
                                            onCollapse = ::collapse,
                                            anchorCenterXProvider = anchorCenterXProvider,
                                            modifier = Modifier.testTag("expanded_drawer_panel"),
                                        ) {
                                            Text("Drawer details")
                                        }
                                    },
                                ) {
                                    FlowOptionDrawerTriggerTile(
                                        title = "Expanded Drawer",
                                        isExpanded = isExpanded,
                                        onToggle = ::toggle,
                                        modifier = Modifier.testTag("expanded_drawer_trigger"),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        waitForIdle()

        val expandedAccentOnHighest = colorScheme.primary.copy(alpha = 0.55f)
            .compositeOver(colorScheme.surfaceContainerHighest)
        val expandedTriggerAccentOnHighest = colorScheme.primary.copy(alpha = 0.7f)
            .compositeOver(colorScheme.surfaceContainerHighest)

        // Default section card is borderless surfaceContainerLow.
        onNodeWithTag("section_card_reflow", useUnmergedTree = true).assertTileSurfaceAndBorder(
            density = density,
            expectedFill = colorScheme.surfaceContainerLow,
            expectedBorder = null,
            label = "default FlowOptionSectionCard",
        )
        // Explicit Dp.Hairline override with a visible color renders a border.
        onNodeWithTag("section_card_hairline", useUnmergedTree = true).assertTileSurfaceAndBorder(
            density = density,
            expectedFill = colorScheme.surfaceContainerLow,
            expectedBorder = colorScheme.primary,
            borderWidthDp = Dp.Hairline,
            label = "FlowOptionSectionCard with Dp.Hairline override",
        )

        // Resting Card-mode tiles use borderless surfaceContainerHigh.
        onNodeWithTag("resting_card", useUnmergedTree = true).assertTileSurfaceAndBorder(
            density = density,
            expectedFill = colorScheme.surfaceContainerHigh,
            expectedBorder = null,
            label = "resting FlowOptionCard in Card mode",
        )
        onNodeWithTag("resting_toggle", useUnmergedTree = true).assertTileSurfaceAndBorder(
            density = density,
            expectedFill = colorScheme.surfaceContainerHigh,
            expectedBorder = null,
            label = "resting FlowOptionToggleTile in Card mode",
        )
        onNodeWithTag("resting_action", useUnmergedTree = true).assertTileSurfaceAndBorder(
            density = density,
            expectedFill = colorScheme.surfaceContainerHigh,
            expectedBorder = null,
            label = "resting FlowOptionActionTile in Card mode",
        )
        onNodeWithTag("resting_drawer", useUnmergedTree = true).assertTileSurfaceAndBorder(
            density = density,
            expectedFill = colorScheme.surfaceContainerHigh,
            expectedBorder = null,
            label = "resting FlowOptionDrawerTriggerTile in Card mode",
        )

        // Expanded Card-mode card, drawer trigger, and drawer panel step to surfaceContainerHighest
        // with their active accent borders.
        onNodeWithTag("expanded_card", useUnmergedTree = true).assertTileSurfaceAndBorder(
            density = density,
            expectedFill = colorScheme.surfaceContainerHighest,
            expectedBorder = expandedAccentOnHighest,
            borderWidthDp = 1.5.dp,
            label = "expanded FlowOptionCard in Card mode",
        )
        onNodeWithTag("expanded_drawer_trigger", useUnmergedTree = true).assertTileSurfaceAndBorder(
            density = density,
            expectedFill = colorScheme.surfaceContainerHighest,
            expectedBorder = expandedTriggerAccentOnHighest,
            borderWidthDp = 1.5.dp,
            label = "expanded FlowOptionDrawerTriggerTile in Card mode",
        )
        onNodeWithTag("expanded_drawer_panel", useUnmergedTree = true).assertTileSurfaceAndBorder(
            density = density,
            expectedFill = colorScheme.surfaceContainerHighest,
            expectedBorder = expandedAccentOnHighest,
            borderWidthDp = 1.5.dp,
            sampleBottomEdge = true,
            label = "open FlowOptionDrawerPanel in Card mode",
        )
    }

    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.O)
    @Test
    fun sectionHeaderRendersDefaultColorsInLightTheme() {
        assertSectionHeaderDefaultRendering(lightColorScheme())
    }

    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.O)
    @Test
    fun sectionHeaderRendersDefaultColorsInDarkTheme() {
        assertSectionHeaderDefaultRendering(darkColorScheme())
    }

    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.O)
    @Test
    fun sectionHeaderSupportsIndependentColorOverrides() = runComposeUiTest {
        val colorScheme = lightColorScheme()
        val customTitleColor = Color(0xFF008844)
        val customIconTint = Color(0xFFCC2222)
        val customSubtitleColor = Color(0xFF1155CC)

        lateinit var density: Density
        lateinit var defaultColors: FlowOptionSectionHeaderColors
        lateinit var titleOverrideColors: FlowOptionSectionHeaderColors
        lateinit var iconOverrideColors: FlowOptionSectionHeaderColors
        lateinit var subtitleOverrideColors: FlowOptionSectionHeaderColors

        setContent {
            density = LocalDensity.current
            MaterialTheme(colorScheme = colorScheme) {
                defaultColors = FlowOptionsDefaults.sectionHeaderColors()
                titleOverrideColors = FlowOptionsDefaults.sectionHeaderColors(titleColor = customTitleColor)
                iconOverrideColors = FlowOptionsDefaults.sectionHeaderColors(iconTint = customIconTint)
                subtitleOverrideColors = FlowOptionsDefaults.sectionHeaderColors(subtitleColor = customSubtitleColor)

                Surface(color = colorScheme.surface) {
                    Column(modifier = Modifier.width(320.dp)) {
                        // Exercise original 5-parameter positional overload compatibility.
                        FlowOptionSectionHeader(
                            "████ Positional",
                            Modifier.testTag("header_positional"),
                            "████ Subtitle",
                            SolidSquareIcon,
                            { Text("Action") },
                        )
                        // titleColor override: iconTint follows titleColor when omitted.
                        FlowOptionSectionHeader(
                            title = "████ Title override",
                            modifier = Modifier.testTag("header_title_override"),
                            subtitle = "████ Subtitle",
                            icon = SolidSquareIcon,
                            colors = titleOverrideColors,
                        )
                        // iconTint-only override: title and subtitle keep defaults.
                        FlowOptionSectionHeader(
                            title = "████ Icon override",
                            modifier = Modifier.testTag("header_icon_override"),
                            subtitle = "████ Subtitle",
                            icon = SolidSquareIcon,
                            colors = iconOverrideColors,
                        )
                        // subtitleColor-only override: title and icon keep defaults.
                        FlowOptionSectionHeader(
                            title = "████ Subtitle override",
                            modifier = Modifier.testTag("header_subtitle_override"),
                            subtitle = "████ Subtitle",
                            icon = SolidSquareIcon,
                            colors = subtitleOverrideColors,
                        )
                    }
                }
            }
        }

        waitForIdle()

        assertEquals(colorScheme.onPrimaryContainer, defaultColors.titleColor)
        assertEquals(colorScheme.onSurfaceVariant, defaultColors.subtitleColor)
        assertEquals(colorScheme.onPrimaryContainer, defaultColors.iconTint)

        assertEquals(customTitleColor, titleOverrideColors.titleColor)
        assertEquals(colorScheme.onSurfaceVariant, titleOverrideColors.subtitleColor)
        assertEquals(customTitleColor, titleOverrideColors.iconTint)

        assertEquals(colorScheme.onPrimaryContainer, iconOverrideColors.titleColor)
        assertEquals(colorScheme.onSurfaceVariant, iconOverrideColors.subtitleColor)
        assertEquals(customIconTint, iconOverrideColors.iconTint)

        assertEquals(colorScheme.onPrimaryContainer, subtitleOverrideColors.titleColor)
        assertEquals(customSubtitleColor, subtitleOverrideColors.subtitleColor)
        assertEquals(colorScheme.onPrimaryContainer, subtitleOverrideColors.iconTint)

        onNodeWithTag("header_positional", useUnmergedTree = true).assertSectionHeaderColors(
            density = density,
            expectedIconTint = colorScheme.onPrimaryContainer,
            expectedTitleColor = colorScheme.onPrimaryContainer,
            expectedSubtitleColor = colorScheme.onSurfaceVariant,
            label = "positional 5-arg FlowOptionSectionHeader",
        )
        onNodeWithTag("header_title_override", useUnmergedTree = true).assertSectionHeaderColors(
            density = density,
            expectedIconTint = customTitleColor,
            expectedTitleColor = customTitleColor,
            expectedSubtitleColor = colorScheme.onSurfaceVariant,
            label = "titleColor-only override FlowOptionSectionHeader",
        )
        onNodeWithTag("header_icon_override", useUnmergedTree = true).assertSectionHeaderColors(
            density = density,
            expectedIconTint = customIconTint,
            expectedTitleColor = colorScheme.onPrimaryContainer,
            expectedSubtitleColor = colorScheme.onSurfaceVariant,
            label = "iconTint-only override FlowOptionSectionHeader",
        )
        onNodeWithTag("header_subtitle_override", useUnmergedTree = true).assertSectionHeaderColors(
            density = density,
            expectedIconTint = colorScheme.onPrimaryContainer,
            expectedTitleColor = colorScheme.onPrimaryContainer,
            expectedSubtitleColor = customSubtitleColor,
            label = "subtitleColor-only override FlowOptionSectionHeader",
        )
    }

    private fun assertSectionHeaderDefaultRendering(colorScheme: ColorScheme) = runComposeUiTest {
        lateinit var density: Density
        lateinit var resolvedDefaults: FlowOptionSectionHeaderColors

        setContent {
            density = LocalDensity.current
            MaterialTheme(colorScheme = colorScheme) {
                resolvedDefaults = FlowOptionsDefaults.sectionHeaderColors()
                Surface(color = colorScheme.surface) {
                    FlowOptionSectionHeader(
                        title = "████ Appearance",
                        modifier = Modifier
                            .width(320.dp)
                            .testTag("section_header_default"),
                        subtitle = "████ Theme and palette",
                        icon = SolidSquareIcon,
                    )
                }
            }
        }

        waitForIdle()

        assertEquals(colorScheme.onPrimaryContainer, resolvedDefaults.titleColor)
        assertEquals(colorScheme.onSurfaceVariant, resolvedDefaults.subtitleColor)
        assertEquals(colorScheme.onPrimaryContainer, resolvedDefaults.iconTint)

        onNodeWithTag("section_header_default", useUnmergedTree = true).assertSectionHeaderColors(
            density = density,
            expectedIconTint = colorScheme.onPrimaryContainer,
            expectedTitleColor = colorScheme.onPrimaryContainer,
            expectedSubtitleColor = colorScheme.onSurfaceVariant,
            disallowedColor = colorScheme.primary,
            label = "default FlowOptionSectionHeader",
        )
    }

    private fun SemanticsNodeInteraction.assertSectionHeaderColors(
        density: Density,
        expectedIconTint: Color,
        expectedTitleColor: Color,
        expectedSubtitleColor: Color,
        disallowedColor: Color? = null,
        label: String,
    ) {
        val pixels = captureToImage().toPixelMap()
        val iconCenterX = with(density) { (4.dp + 9.dp).roundToPx() }
            .coerceIn(0, pixels.width - 1)
        val iconCenterY = pixels.height / 2
        val iconPixel = pixels[iconCenterX, iconCenterY]
        assertTrue(
            "$label icon pixel at ($iconCenterX, $iconCenterY) was $iconPixel, expected $expectedIconTint",
            iconPixel.isCloseTo(expectedIconTint),
        )

        val textStartX = with(density) { (4.dp + 18.dp + 8.dp).roundToPx() }
            .coerceIn(0, pixels.width - 1)
        val textEndX = (textStartX + with(density) { 80.dp.roundToPx() })
            .coerceAtMost(pixels.width - 1)
        val midY = pixels.height / 2

        val titlePixels = buildList {
            for (y in 0 until midY) {
                for (x in textStartX..textEndX) {
                    add(pixels[x, y])
                }
            }
        }
        assertTrue(
            "$label expected title pixels matching $expectedTitleColor in top text band",
            titlePixels.any { it.isCloseTo(expectedTitleColor) },
        )

        val subtitlePixels = buildList {
            for (y in midY until pixels.height) {
                for (x in textStartX..textEndX) {
                    add(pixels[x, y])
                }
            }
        }
        assertTrue(
            "$label expected subtitle pixels matching $expectedSubtitleColor in bottom text band",
            subtitlePixels.any { it.isCloseTo(expectedSubtitleColor) },
        )

        if (disallowedColor != null) {
            assertTrue(
                "$label icon should not render in disallowed color $disallowedColor",
                !iconPixel.isCloseTo(disallowedColor),
            )
            assertTrue(
                "$label title should not render in disallowed color $disallowedColor",
                titlePixels.none { it.isCloseTo(disallowedColor) },
            )
        }
    }

    private companion object {
        val SolidSquareIcon: ImageVector = ImageVector.Builder(
            name = "SolidSquare",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = PathBuilder()
                .moveTo(0f, 0f)
                .lineTo(24f, 0f)
                .lineTo(24f, 24f)
                .lineTo(0f, 24f)
                .close()
                .nodes,
            fill = SolidColor(Color.White),
        ).build()
    }

    private fun SemanticsNodeInteraction.assertTileSurfaceAndBorder(
        density: Density,
        expectedFill: Color,
        expectedBorder: Color?,
        borderWidthDp: Dp = 1.dp,
        sampleBottomEdge: Boolean = false,
        label: String,
    ) {
        val pixels = captureToImage().toPixelMap()
        val x = pixels.width / 2
        val strokePx = with(density) { borderWidthDp.toPx() }
        val borderBandMax = ceil(strokePx).toInt().coerceAtLeast(1)
        val interiorOffset = (borderBandMax + with(density) { 4.dp.toPx() }.toInt())
            .coerceIn(borderBandMax + 1, pixels.height / 2)

        val interiorY = if (sampleBottomEdge) pixels.height - 1 - interiorOffset else interiorOffset
        val interiorColor = pixels[x, interiorY]
        assertTrue(
            "$label interior pixel at ($x, $interiorY) was $interiorColor, expected $expectedFill",
            interiorColor.isCloseTo(expectedFill),
        )

        val edgeSamples = (0..borderBandMax).map { offset ->
            val y = if (sampleBottomEdge) pixels.height - 1 - offset else offset
            pixels[x, y]
        }
        if (expectedBorder == null) {
            assertTrue(
                "$label expected borderless edge matching $expectedFill, got $edgeSamples",
                edgeSamples.all { it.isCloseTo(expectedFill) },
            )
        } else {
            assertTrue(
                "$label expected edge border matching $expectedBorder, got $edgeSamples",
                edgeSamples.any { it.isCloseTo(expectedBorder) },
            )
        }
    }

    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.O)
    @Test
    fun tileIconsCenterVerticallyWithTitleAcrossAllTileTypes() = runComposeUiTest {
        val colorScheme = lightColorScheme()
        val accentRed = Color(0xFFD32F2F)
        val reflowState = FlowOptionsState(
            initialExpandedKeys = setOf("expanded_card"),
            initialExpansionMode = FlowOptionsExpansionMode.Multiple,
        )
        val drawerState = FlowOptionsState()
        lateinit var density: Density

        setContent {
            density = LocalDensity.current
            MaterialTheme(colorScheme = colorScheme) {
                Surface(color = colorScheme.surface) {
                    Column(modifier = Modifier.width(360.dp)) {
                        FlowOptions(
                            state = reflowState,
                            expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                            autoBringIntoView = false,
                            scrollable = false,
                            contentPadding = PaddingValues(12.dp),
                        ) {
                            section(key = "tiles") {
                                item(key = "collapsed_card") {
                                    FlowOptionCard(
                                        title = "Card Title",
                                        valueSummary = "Summary",
                                        icon = SolidSquareIcon,
                                        accentColor = accentRed,
                                        isExpanded = isExpanded,
                                        onToggle = ::toggle,
                                        modifier = Modifier.testTag("align_card_collapsed"),
                                    ) {
                                        Text("Body")
                                    }
                                }
                                item(key = "badge_card") {
                                    FlowOptionCard(
                                        title = "Badge Card",
                                        valueSummary = "Tall badge",
                                        icon = SolidSquareIcon,
                                        accentColor = accentRed,
                                        badge = {
                                            Box(modifier = Modifier.size(width = 12.dp, height = 26.dp))
                                        },
                                        isExpanded = isExpanded,
                                        onToggle = ::toggle,
                                        modifier = Modifier.testTag("align_card_badge"),
                                    ) {
                                        Text("Body")
                                    }
                                }
                                item(key = "toggle_tile") {
                                    FlowOptionToggleTile(
                                        title = "Toggle Tile",
                                        checked = true,
                                        onCheckedChange = {},
                                        icon = SolidSquareIcon,
                                        modifier = Modifier.testTag("align_toggle"),
                                    )
                                }
                                item(key = "action_tile") {
                                    FlowOptionActionTile(
                                        title = "Action Tile",
                                        subtitle = "Action subtitle",
                                        icon = SolidSquareIcon,
                                        onClick = {},
                                        modifier = Modifier.testTag("align_action"),
                                    )
                                }
                                item(key = "expanded_card") {
                                    FlowOptionCard(
                                        title = "Expanded Card",
                                        subtitle = "A longer multi-line subtitle that wraps across several lines inside the expanded card header",
                                        icon = SolidSquareIcon,
                                        accentColor = accentRed,
                                        isExpanded = isExpanded,
                                        onToggle = ::toggle,
                                        modifier = Modifier.testTag("align_card_expanded"),
                                    ) {
                                        Text("Expanded content")
                                    }
                                }
                            }
                        }

                        FlowOptions(
                            state = drawerState,
                            expansionStyle = FlowOptionsExpansionStyle.RowPreservingDrawer,
                            autoBringIntoView = false,
                            scrollable = false,
                            contentPadding = PaddingValues(12.dp),
                        ) {
                            section(key = "drawer_tiles") {
                                item(
                                    key = "drawer_tile",
                                    drawerContent = { _ -> Text("Drawer") },
                                ) {
                                    FlowOptionDrawerTriggerTile(
                                        title = "Drawer Tile",
                                        valueSummary = "Current value",
                                        icon = SolidSquareIcon,
                                        accentColor = accentRed,
                                        isExpanded = isExpanded,
                                        onToggle = ::toggle,
                                        modifier = Modifier.testTag("align_drawer"),
                                    )
                                }
                                item(
                                    key = "drawer_badge_tile",
                                    drawerContent = { _ -> Text("Drawer") },
                                ) {
                                    FlowOptionDrawerTriggerTile(
                                        title = "Drawer Badge",
                                        valueSummary = "Tall badge",
                                        icon = SolidSquareIcon,
                                        accentColor = accentRed,
                                        badge = {
                                            Box(modifier = Modifier.size(width = 12.dp, height = 26.dp))
                                        },
                                        isExpanded = isExpanded,
                                        onToggle = ::toggle,
                                        modifier = Modifier.testTag("align_drawer_badge"),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        waitForIdle()
        val leadingIconCenterX = with(density) { (14.dp + 9.dp).toPx() }.toInt()

        fun assertLeadingIconMatchesTitle(
            tileTag: String,
            title: String,
            iconColor: Color,
            label: String,
        ) {
            val tileNode = onNodeWithTag(tileTag, useUnmergedTree = true)
            val tileBounds = tileNode.fetchSemanticsNode().unclippedBoundsInRoot()
            val titleBounds = onNodeWithText(title, useUnmergedTree = true)
                .fetchSemanticsNode().unclippedBoundsInRoot()
            val expectedCenterY = titleBounds.center.y - tileBounds.top
            val actualCenterY = tileNode.findVerticalBandCenterY(
                density = density,
                x = leadingIconCenterX,
                targetColor = iconColor,
                label = "$label leading icon",
            )
            assertTrue(
                "$label leading icon centerY ($actualCenterY) should match title centerY ($expectedCenterY)",
                abs(actualCenterY - expectedCenterY) <= 1.5f,
            )
        }

        fun assertTrailingChevronMatchesTitle(
            title: String,
            expanded: Boolean,
            label: String,
        ) {
            val titleBounds = onNodeWithText(title, useUnmergedTree = true)
                .fetchSemanticsNode().unclippedBoundsInRoot()
            val chevronDesc = if (expanded) "Collapse $title" else "Expand $title"
            val chevronBounds = onNodeWithContentDescription(chevronDesc, useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot
            assertTrue(
                "$label trailing chevron centerY (${chevronBounds.center.y}) should match " +
                    "title centerY (${titleBounds.center.y})",
                abs(chevronBounds.center.y - titleBounds.center.y) <= 1.5f,
            )
        }

        assertLeadingIconMatchesTitle("align_card_collapsed", "Card Title", accentRed, "Collapsed FlowOptionCard")
        assertTrailingChevronMatchesTitle("Card Title", expanded = false, label = "Collapsed FlowOptionCard")

        assertLeadingIconMatchesTitle("align_card_badge", "Badge Card", accentRed, "Tall-badge FlowOptionCard")
        assertTrailingChevronMatchesTitle("Badge Card", expanded = false, label = "Tall-badge FlowOptionCard")

        assertLeadingIconMatchesTitle("align_card_expanded", "Expanded Card", accentRed, "Expanded FlowOptionCard")
        assertTrailingChevronMatchesTitle("Expanded Card", expanded = true, label = "Expanded FlowOptionCard")

        assertLeadingIconMatchesTitle("align_drawer", "Drawer Tile", accentRed, "FlowOptionDrawerTriggerTile")
        assertTrailingChevronMatchesTitle("Drawer Tile", expanded = false, label = "FlowOptionDrawerTriggerTile")

        assertLeadingIconMatchesTitle(
            "align_drawer_badge",
            "Drawer Badge",
            accentRed,
            "Tall-badge FlowOptionDrawerTriggerTile",
        )
        assertTrailingChevronMatchesTitle(
            "Drawer Badge",
            expanded = false,
            label = "Tall-badge FlowOptionDrawerTriggerTile",
        )

        assertLeadingIconMatchesTitle("align_toggle", "Toggle Tile", colorScheme.primary, "FlowOptionToggleTile")
        val toggleNode = onNodeWithTag("align_toggle", useUnmergedTree = true)
        val toggleBounds = toggleNode.fetchSemanticsNode().unclippedBoundsInRoot()
        val toggleTitleBounds = onNodeWithText("Toggle Tile", useUnmergedTree = true)
            .fetchSemanticsNode().unclippedBoundsInRoot()
        val toggleExpectedCenterY = toggleTitleBounds.center.y - toggleBounds.top
        val trailingCheckCenterX = toggleBounds.width.toInt() - leadingIconCenterX
        val toggleTrailingCenterY = toggleNode.findVerticalBandCenterY(
            density = density,
            x = trailingCheckCenterX,
            targetColor = colorScheme.primary,
            label = "FlowOptionToggleTile trailing check indicator",
        )
        assertTrue(
            "FlowOptionToggleTile trailing check centerY ($toggleTrailingCenterY) should match " +
                "title centerY ($toggleExpectedCenterY)",
            abs(toggleTrailingCenterY - toggleExpectedCenterY) <= 1.5f,
        )

        assertLeadingIconMatchesTitle("align_action", "Action Tile", colorScheme.onSurface, "FlowOptionActionTile")
    }

    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.O)
    @Test
    fun tileIconsStayCenteredWithTitleAcrossFontScales() = runComposeUiTest {
        val colorScheme = lightColorScheme()
        val accentRed = Color(0xFFD32F2F)
        var currentFontScale by mutableStateOf(0.85f)
        lateinit var baseDensity: Density

        setContent {
            baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = currentFontScale),
            ) {
                MaterialTheme(colorScheme = colorScheme) {
                    Surface(color = colorScheme.surface) {
                        Column(modifier = Modifier.width(360.dp)) {
                            FlowOptionCard(
                                title = "Scaled Card",
                                valueSummary = "Value",
                                icon = SolidSquareIcon,
                                accentColor = accentRed,
                                isExpanded = false,
                                onToggle = {},
                                modifier = Modifier.testTag("scaled_card"),
                            ) {
                                Text("Body")
                            }
                            FlowOptionToggleTile(
                                title = "Scaled Toggle",
                                checked = true,
                                onCheckedChange = {},
                                icon = SolidSquareIcon,
                                modifier = Modifier.testTag("scaled_toggle"),
                            )
                        }
                    }
                }
            }
        }

        for (scale in listOf(0.85f, 1.4f)) {
            runOnIdle { currentFontScale = scale }
            waitForIdle()
            val iconCenterX = with(baseDensity) { (14.dp + 9.dp).toPx() }.toInt()

            val cardNode = onNodeWithTag("scaled_card", useUnmergedTree = true)
            val cardBounds = cardNode.fetchSemanticsNode().unclippedBoundsInRoot()
            val cardTitleBounds = onNodeWithText("Scaled Card", useUnmergedTree = true)
                .fetchSemanticsNode().unclippedBoundsInRoot()
            val cardChevronBounds = onNodeWithContentDescription("Expand Scaled Card", useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot
            val cardLeadingCenterY = cardNode.findVerticalBandCenterY(
                density = baseDensity,
                x = iconCenterX,
                targetColor = accentRed,
                label = "FlowOptionCard at fontScale=$scale",
            )
            val expectedCardTitleCenterY = cardTitleBounds.center.y - cardBounds.top
            assertTrue(
                "fontScale=$scale card leading icon centerY ($cardLeadingCenterY) != title centerY ($expectedCardTitleCenterY)",
                abs(cardLeadingCenterY - expectedCardTitleCenterY) <= 1.5f,
            )
            assertTrue(
                "fontScale=$scale card chevron centerY (${cardChevronBounds.center.y}) != title centerY (${cardTitleBounds.center.y})",
                abs(cardChevronBounds.center.y - cardTitleBounds.center.y) <= 1.5f,
            )

            val toggleNode = onNodeWithTag("scaled_toggle", useUnmergedTree = true)
            val toggleBounds = toggleNode.fetchSemanticsNode().unclippedBoundsInRoot()
            val toggleTitleBounds = onNodeWithText("Scaled Toggle", useUnmergedTree = true)
                .fetchSemanticsNode().unclippedBoundsInRoot()
            val toggleLeadingCenterY = toggleNode.findVerticalBandCenterY(
                density = baseDensity,
                x = iconCenterX,
                targetColor = colorScheme.primary,
                label = "FlowOptionToggleTile at fontScale=$scale",
            )
            val expectedToggleTitleCenterY = toggleTitleBounds.center.y - toggleBounds.top
            assertTrue(
                "fontScale=$scale toggle leading icon centerY ($toggleLeadingCenterY) != title centerY ($expectedToggleTitleCenterY)",
                abs(toggleLeadingCenterY - expectedToggleTitleCenterY) <= 1.5f,
            )
        }
    }

    private fun SemanticsNodeInteraction.findVerticalBandCenterY(
        density: Density,
        x: Int,
        targetColor: Color,
        label: String,
    ): Float {
        val pixels = captureToImage().toPixelMap()
        val safeX = x.coerceIn(0, pixels.width - 1)
        val borderInsetPx = with(density) { 4.dp.toPx() }.toInt()
        val expectedBandHeightPx = with(density) { 18.dp.toPx() }
        var minY = Int.MAX_VALUE
        var maxY = Int.MIN_VALUE
        for (y in borderInsetPx until (pixels.height - borderInsetPx)) {
            if (pixels[safeX, y].isCloseTo(targetColor, tolerance = 0.05f)) {
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
        }
        assertTrue(
            "$label: did not find any pixel matching $targetColor at x=$safeX (image ${pixels.width}x${pixels.height})",
            minY <= maxY,
        )
        val bandHeight = (maxY - minY + 1).toFloat()
        assertTrue(
            "$label: expected ~${expectedBandHeightPx}px icon band height, found ${bandHeight}px ($minY..$maxY)",
            abs(bandHeight - expectedBandHeightPx) <= 4f,
        )
        return (minY + maxY + 1) / 2f
    }

    private fun Color.isCloseTo(other: Color, tolerance: Float = 0.015f): Boolean =
        abs(red - other.red) <= tolerance &&
            abs(green - other.green) <= tolerance &&
            abs(blue - other.blue) <= tolerance

    private fun SemanticsNode.unclippedBoundsInRoot(): Rect =
        Rect(positionInRoot, size.toSize())
}
