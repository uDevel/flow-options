package com.udevel.flow.options

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.udevel.flow.options.lib.FlowOptionCard
import com.udevel.flow.options.lib.FlowOptionDrawerTriggerTile
import com.udevel.flow.options.lib.FlowOptionSectionCard
import com.udevel.flow.options.lib.FlowOptionSectionDivider
import com.udevel.flow.options.lib.FlowOptionToggleTile
import com.udevel.flow.options.lib.FlowOptions
import com.udevel.flow.options.lib.FlowOptionsExpansionStyle
import com.udevel.flow.options.lib.FlowOptionsSectionStyle
import com.udevel.flow.options.lib.rememberFlowOptionsState
import kotlin.math.abs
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

        val firstCardBounds = cards[0].boundsInRoot
        val secondCardBounds = cards[1].boundsInRoot
        val alphaBounds = onNodeWithTag("tile_alpha", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val secondHeaderBounds = onNodeWithText("Second", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot

        assertTrue(
            "Alpha tile should sit inside first section card",
            alphaBounds.left >= firstCardBounds.left &&
                alphaBounds.right <= firstCardBounds.right &&
                alphaBounds.bottom <= firstCardBounds.bottom,
        )
        assertTrue(
            "Second header should sit inside second section card",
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
}
