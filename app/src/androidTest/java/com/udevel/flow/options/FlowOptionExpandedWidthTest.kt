package com.udevel.flow.options

import android.os.Build
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.udevel.flow.options.lib.FlowOptionCard
import com.udevel.flow.options.lib.FlowOptionDrawerPanel
import com.udevel.flow.options.lib.FlowOptionExpandedWidth
import com.udevel.flow.options.lib.FlowOptions
import com.udevel.flow.options.lib.FlowOptionsExpansionStyle
import com.udevel.flow.options.lib.FlowOptionsState
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FlowOptionExpandedWidthTest {
    @Test
    fun adaptiveReflowUsesRemainingSpaceUntilTheMinimumNoLongerFits() = runComposeUiTest {
        val state = FlowOptionsState()
        val width = mutableIntStateOf(280)
        val before = AtomicReference<Rect>()
        val density = AtomicReference<Density>()
        setContent {
            density.set(LocalDensity.current)
            MaterialTheme {
                FlowOptions(
                    modifier = Modifier.width(width.intValue.dp),
                    state = state,
                    contentPadding = PaddingValues(0.dp),
                    itemHorizontalSpacing = 8.dp,
                    scrollable = false,
                ) {
                    section(key = "section") {
                        item(key = "before") {
                            Box(Modifier.width(80.dp).height(56.dp).onGloballyPositioned {
                                before.set(it.rootRect())
                            })
                        }
                        expandableOption(
                            key = "choice",
                            title = "Choice",
                            expandedWidth = FlowOptionExpandedWidth.Adaptive(160.dp, 224.dp),
                        ) {
                            Box(Modifier.width(300.dp).height(48.dp))
                        }
                    }
                }
            }
        }

        fun checkCard(container: Int, expectedWidth: Int, inline: Boolean) {
            runOnIdle { width.intValue = container }
            waitForIdle()
            val card = onNode(optionStateMatcher("Expanded"), useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot
            assertEquals(with(density.get()) { expectedWidth.dp.toPx() }, card.width, 1.5f)
            assertEquals(inline, abs(card.top - before.get().top) < 1f)
        }
        runOnIdle { state.expand("choice") }
        checkCard(280, 192, inline = true)
        checkCard(248, 160, inline = true)
        checkCard(247, 224, inline = false)
        checkCard(140, 140, inline = false)
        checkCard(280, 192, inline = true)
    }

    @Test
    fun adaptiveDrawerRespectsBothBoundsAndNarrowParents() = runComposeUiTest {
        val container = mutableIntStateOf(300)
        val contentWidth = mutableIntStateOf(48)
        val panel = AtomicReference<Rect>()
        val density = AtomicReference<Density>()
        setContent {
            density.set(LocalDensity.current)
            MaterialTheme {
                Box(Modifier.width(container.intValue.dp)) {
                    FlowOptionDrawerPanel(
                        title = "Panel",
                        onCollapse = {},
                        anchorCenterXProvider = { 50f },
                        modifier = Modifier.onGloballyPositioned { panel.set(it.rootRect()) },
                        expandedWidth = FlowOptionExpandedWidth.Adaptive(180.dp, 240.dp),
                    ) {
                        Box(Modifier.width(contentWidth.intValue.dp).height(48.dp))
                    }
                }
            }
        }

        fun assertPanelWidth(expected: Dp) {
            waitForIdle()
            assertEquals(with(density.get()) { expected.toPx() }, panel.get().width, 1f)
        }
        assertPanelWidth(180.dp)
        runOnIdle { contentWidth.intValue = 280 }
        assertPanelWidth(240.dp)
        runOnIdle { container.intValue = 140 }
        assertPanelWidth(140.dp)
    }

    @Test
    fun cappedReflowOptionWrapsInlineAndClampsToTheContainer() = runComposeUiTest {
        val state = FlowOptionsState()
        val containerWidthDp = mutableIntStateOf(360)
        val densityRef = AtomicReference<Density>()
        val beforeBounds = AtomicReference<Rect?>()
        val afterBounds = AtomicReference<Rect?>()

        setContent {
            densityRef.set(LocalDensity.current)
            MaterialTheme {
                FlowOptions(
                    modifier = Modifier.width(containerWidthDp.intValue.dp),
                    state = state,
                    expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                    autoBringIntoView = false,
                    contentPadding = PaddingValues(0.dp),
                    scrollable = false,
                ) {
                    section(key = "options") {
                        item(key = "before") {
                            Box(
                                Modifier
                                    .width(80.dp)
                                    .height(56.dp)
                                    .onGloballyPositioned { beforeBounds.set(it.rootRect()) },
                            )
                        }
                        expandableOption(
                            key = "choice",
                            title = "Choice",
                            subtitle = "Details",
                            expandedWidth = FlowOptionExpandedWidth.MaxWidth(150.dp),
                        ) {
                            Box(Modifier.width(70.dp).height(80.dp))
                        }
                        item(key = "after") {
                            Box(
                                Modifier
                                    .width(80.dp)
                                    .height(56.dp)
                                    .onGloballyPositioned { afterBounds.set(it.rootRect()) },
                            )
                        }
                    }
                }
            }
        }

        waitForIdle()

        val initialBeforeTop = checkNotNull(beforeBounds.get()).top
        val initialAfterTop = checkNotNull(afterBounds.get()).top
        mainClock.autoAdvance = false
        runOnIdle { state.expand("choice") }
        repeat(12) {
            mainClock.advanceTimeByFrame()
            waitForIdle()
            assertTrue("The preceding tile should stay at the row top during expansion", abs(beforeBounds.get()!!.top - initialBeforeTop) < 1f)
            assertTrue("The following tile should stay at the row top during expansion", abs(afterBounds.get()!!.top - initialAfterTop) < 1f)
        }
        mainClock.autoAdvance = true
        waitForIdle()

        val density = checkNotNull(densityRef.get())
        val cardBounds = onNode(optionStateMatcher("Expanded"), useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val capPx = with(density) { 150.dp.toPx() }
        assertTrue("The expanded card should wrap below its 150.dp cap: $cardBounds", cardBounds.width < (capPx - 1f))

        val beforeTop = checkNotNull(beforeBounds.get()).top
        val afterTop = checkNotNull(afterBounds.get()).top
        assertTrue("The capped card should stay inline when the row has room", abs(cardBounds.top - beforeTop) < 1f)
        assertTrue("The following tile should share the row when it fits", abs(afterTop - cardBounds.top) < 1f)

        runOnIdle { containerWidthDp.intValue = 250 }
        waitForIdle()

        val wrappedCardTop = onNode(optionStateMatcher("Expanded"), useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.top
        val wrappedBeforeTop = checkNotNull(beforeBounds.get()).top
        val wrappedAfterTop = checkNotNull(afterBounds.get()).top
        assertTrue("The expanded card should remain beside the preceding tile", abs(wrappedCardTop - wrappedBeforeTop) < 1f)
        assertTrue("A sibling that no longer fits should wrap after the card", wrappedAfterTop > (wrappedCardTop + 1f))

        runOnIdle { containerWidthDp.intValue = 100 }
        waitForIdle()

        val narrowCardWidth = onNode(optionStateMatcher("Expanded"), useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.width
        val narrowContainerPx = with(density) { 100.dp.toPx() }
        assertTrue("The card should clamp to a container narrower than its cap", narrowCardWidth <= (narrowContainerPx + 1f))

        runOnIdle {
            containerWidthDp.intValue = 360
            state.collapse("choice")
        }
        waitForIdle()

        val collapsedCenter = onNode(optionStateMatcher("Collapsed"), useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.center.y
        assertTrue("The collapsed row should return to center alignment", abs(beforeBounds.get()!!.center.y - collapsedCenter) < 1f)
        assertTrue("The following tile should return to the same row", abs(afterBounds.get()!!.center.y - collapsedCenter) < 1f)
    }

    @Test
    fun collapseCanReturnToATileWiderThanItsExpandedCapWithTheClockPaused() = runComposeUiTest {
        val cap = 130.dp
        val state = FlowOptionsState()
        val densityRef = AtomicReference<Density>()

        setContent {
            densityRef.set(LocalDensity.current)
            MaterialTheme {
                FlowOptions(
                    modifier = Modifier.width(360.dp),
                    state = state,
                    expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                    autoBringIntoView = false,
                    contentPadding = PaddingValues(0.dp),
                    scrollable = false,
                ) {
                    section(key = "options") {
                        expandableOption(
                            key = "mode",
                            title = "Mode",
                            valueSummary = "A long selected value that widens the collapsed tile",
                            subtitle = "Preview",
                            expandedWidth = FlowOptionExpandedWidth.MaxWidth(cap),
                        ) {
                            Box(Modifier.width(48.dp).height(72.dp))
                        }
                    }
                }
            }
        }

        waitForIdle()

        val density = checkNotNull(densityRef.get())
        val capPx = with(density) { cap.toPx() }
        fun optionBounds(description: String): Rect =
            onNode(optionStateMatcher(description), useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot

        val originalCollapsedBounds = optionBounds("Collapsed")
        val collapsedWidth = originalCollapsedBounds.width
        assertTrue("The collapsed tile should be wider than the expanded cap", collapsedWidth > (capPx + 10f))

        mainClock.autoAdvance = false
        runOnIdle { state.expand("mode") }
        val widthsDuringPausedOpening = buildList {
            repeat(12) {
                mainClock.advanceTimeByFrame()
                add(optionBounds("Expanded").width)
            }
        }
        mainClock.autoAdvance = true
        waitForIdle()

        val expandedWidth = optionBounds("Expanded").width
        assertTrue("The expanded option should respect its cap", expandedWidth <= (capPx + 1f))
        assertTrue(
            "Opening should interpolate from a collapsed width above the cap: $widthsDuringPausedOpening",
            widthsDuringPausedOpening.any { (it > (capPx + 1f)) && (it < (collapsedWidth - 1f)) },
        )

        mainClock.autoAdvance = false
        runOnIdle { state.collapse("mode") }
        val widthsDuringPausedCollapse = buildList {
            repeat(12) {
                mainClock.advanceTimeByFrame()
                add(optionBounds("Collapsed").width)
            }
        }
        mainClock.autoAdvance = true
        waitForIdle()

        val settledBounds = optionBounds("Collapsed")
        assertTrue(
            "The paused collapse should animate through widths above the expanded cap: $widthsDuringPausedCollapse",
            widthsDuringPausedCollapse.any { (it > (capPx + 1f)) && (it < (collapsedWidth - 1f)) },
        )
        assertTrue("The settled collapsed tile should remain wider than its cap", settledBounds.width > (capPx + 10f))
        assertTrue(
            "Collapse should restore the original collapsed width",
            abs(settledBounds.width - originalCollapsedBounds.width) < 1f,
        )
    }

    @Test
    fun expandedBodyStaysAnchoredWhenTheCardNarrows() = assertExpandedBodyStaysAnchored(
        valueSummary = "A long selected value that makes the collapsed tile wider",
        startsWider = true,
    )

    @Test
    fun expandedBodyStaysAnchoredWhenTheCardWidens() = assertExpandedBodyStaysAnchored(
        valueSummary = null,
        startsWider = false,
    )

    @OptIn(ExperimentalLayoutApi::class)
    private fun assertExpandedBodyStaysAnchored(valueSummary: String?, startsWider: Boolean) = runComposeUiTest {
        val state = FlowOptionsState()
        val firstBounds = AtomicReference<Rect>()
        val lastBounds = AtomicReference<Rect>()

        setContent {
            MaterialTheme {
                FlowOptions(
                    modifier = Modifier.width(360.dp),
                    state = state,
                    autoBringIntoView = false,
                    contentPadding = PaddingValues(0.dp),
                    scrollable = false,
                ) {
                    section(key = "options") {
                        expandableOption(
                            key = "choice",
                            title = "Choice",
                            valueSummary = valueSummary,
                            expandedWidth = FlowOptionExpandedWidth.MaxWidth(140.dp),
                        ) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    Modifier.width(48.dp).height(24.dp)
                                        .onGloballyPositioned { firstBounds.set(it.rootRect()) },
                                )
                                Box(Modifier.width(48.dp).height(24.dp))
                                Box(
                                    Modifier.width(48.dp).height(24.dp)
                                        .onGloballyPositioned { lastBounds.set(it.rootRect()) },
                                )
                            }
                        }
                    }
                }
            }
        }

        val collapsedWidth = onNode(optionStateMatcher("Collapsed"), useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.width
        fun bodyBounds(): Pair<Rect, Rect>? {
            val first = firstBounds.get() ?: return null
            val last = lastBounds.get() ?: return null
            return first to last
        }

        mainClock.autoAdvance = false
        runOnIdle { state.expand("choice") }
        val frameCount = 40
        val animatedBounds = buildList {
            repeat(frameCount) {
                mainClock.advanceTimeByFrame()
                waitForIdle()
                bodyBounds()?.let { add(it) }
            }
        }
        mainClock.autoAdvance = true
        waitForIdle()

        val expandedWidth = onNode(optionStateMatcher("Expanded"), useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.width
        val finalBounds = checkNotNull(bodyBounds())
        val finalFirst = finalBounds.first
        val finalLast = finalBounds.second
        val finalRowOffset = finalLast.top - finalFirst.top
        if (startsWider) {
            assertTrue("The card should narrow during expansion", collapsedWidth > expandedWidth + 1f)
        } else {
            assertTrue("The card should widen during expansion", expandedWidth > collapsedWidth + 1f)
        }
        assertTrue("The final child should wrap to a second row", finalRowOffset > 1f)
        val animatedRowOffsets = animatedBounds.map { (first, last) -> last.top - first.top }
        assertTrue(
            "The body should use the final rows throughout expansion: $animatedRowOffsets vs $finalRowOffset",
            animatedRowOffsets.size >= frameCount - 4 && animatedRowOffsets.all { abs(it - finalRowOffset) < 1f },
        )
        val animatedLeftEdges = animatedBounds.map { (first, last) -> first.left to last.left }
        assertTrue(
            "The body should keep its final left edge throughout expansion: $animatedLeftEdges vs " +
                "${finalFirst.left to finalLast.left}",
            animatedLeftEdges.all { (first, last) ->
                abs(first - finalFirst.left) < 1f && abs(last - finalLast.left) < 1f
            },
        )
    }

    @Test
    fun drawerWrapsAndCentersItsPanelUnderStartMiddleAndEndAnchorsInLtrAndRtl() = runComposeUiTest {
        val state = FlowOptionsState(initialExpandedKeys = setOf("anchor"))
        val spacerWidthDp = mutableIntStateOf(0)
        val layoutDirection = mutableStateOf(LayoutDirection.Ltr)
        val rootBounds = AtomicReference<Rect?>()
        val bodyBounds = AtomicReference<Rect?>()
        val densityRef = AtomicReference<Density>()
        val panelColor = AtomicReference<Color>()

        setContent {
            densityRef.set(LocalDensity.current)
            MaterialTheme {
                panelColor.set(MaterialTheme.colorScheme.surfaceContainerHigh)
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalLayoutDirection provides layoutDirection.value,
                ) {
                    FlowOptions(
                        modifier = Modifier
                            .width(240.dp)
                            .onGloballyPositioned { rootBounds.set(it.rootRect()) },
                        state = state,
                        expansionStyle = FlowOptionsExpansionStyle.RowPreservingDrawer,
                        autoBringIntoView = false,
                        contentPadding = PaddingValues(0.dp),
                        drawerTopSpacing = 2.dp,
                        scrollable = false,
                    ) {
                        section(key = "options") {
                            item(key = "spacer") {
                                Box(Modifier.width(spacerWidthDp.intValue.dp))
                            }
                            expandableOption(
                                key = "anchor",
                                title = "A",
                                subtitle = "Details",
                                expandedWidth = FlowOptionExpandedWidth.MaxWidth(170.dp),
                            ) {
                                Box(
                                    Modifier
                                        .width(100.dp)
                                        .height(48.dp)
                                        .onGloballyPositioned { bodyBounds.set(it.rootRect()) },
                                )
                            }
                        }
                    }
                }
            }
        }

        waitForIdle()

        val density = checkNotNull(densityRef.get())
        val containerWidthPx = with(density) { 240.dp.toPx() }
        val panelPaddingPx = with(density) { 14.dp.toPx() }
        val drawerGapPx = with(density) { 2.dp.toPx() }
        val pointerHalfHeightPx = with(density) { 6.dp.toPx() }

        fun assertAnchorPlacement(direction: LayoutDirection, spacerWidth: Int) {
            runOnIdle {
                layoutDirection.value = direction
                spacerWidthDp.intValue = spacerWidth
            }
            waitForIdle()

            val root = checkNotNull(rootBounds.get())
            val anchor = onNode(optionStateMatcher("Expanded"), useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot
            val body = checkNotNull(bodyBounds.get())
            val panelWidth = body.width + (panelPaddingPx * 2f)
            val expectedLeft = (anchor.center.x - (panelWidth / 2f))
                .coerceIn(root.left, root.right - panelWidth)
            val actualLeft = body.left - panelPaddingPx

            assertTrue("The container should be 240.dp wide", abs(root.width - containerWidthPx) < 1f)
            assertTrue("The panel should wrap below its 170.dp cap: $panelWidth", panelWidth < (with(density) { 170.dp.toPx() } - 1f))
            assertTrue(
                "$direction spacer=$spacerWidth should center or clamp the drawer under its anchor " +
                    "(expected left=$expectedLeft, actual left=$actualLeft)",
                abs(actualLeft - expectedLeft) < 1.5f,
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val image = onRoot().captureToImage()
                val pixelMap = image.toPixelMap()
                val tipX = (anchor.center.x - root.left).roundToInt()
                val panelTop = anchor.bottom + drawerGapPx
                val tipY = ((panelTop + pointerHalfHeightPx) - root.top).roundToInt()
                assertTrue("The rendered caret sample should be inside the captured image", (tipX in 0 until pixelMap.width) && (tipY in 0 until pixelMap.height))
                val renderedTip = pixelMap[tipX, tipY]
                val expectedColor = checkNotNull(panelColor.get())
                assertTrue(
                    "The drawer caret should render beneath its anchor in $direction at spacer=$spacerWidth " +
                        "(sample=$renderedTip expected=$expectedColor)",
                    renderedTip.isNear(expectedColor),
                )
            }
        }

        assertAnchorPlacement(LayoutDirection.Ltr, 0)
        assertAnchorPlacement(LayoutDirection.Ltr, 60)
        assertAnchorPlacement(LayoutDirection.Ltr, 150)
        assertAnchorPlacement(LayoutDirection.Rtl, 0)
        assertAnchorPlacement(LayoutDirection.Rtl, 60)
        assertAnchorPlacement(LayoutDirection.Rtl, 150)
    }

    @Test
    fun infinityWrapsContentInBothExpansionStyles() = runComposeUiTest {
        val reflowState = FlowOptionsState(initialExpandedKeys = setOf("inline"))
        val drawerState = FlowOptionsState(initialExpandedKeys = setOf("drawer"))
        val drawerBodyBounds = AtomicReference<Rect?>()
        val densityRef = AtomicReference<Density>()

        setContent {
            densityRef.set(LocalDensity.current)
            MaterialTheme {
                Column {
                    FlowOptions(
                        modifier = Modifier.width(240.dp),
                        state = reflowState,
                        expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                        autoBringIntoView = false,
                        contentPadding = PaddingValues(0.dp),
                        scrollable = false,
                    ) {
                        section(key = "inline_options") {
                            expandableOption(
                                key = "inline",
                                title = "Inline",
                                subtitle = "Short",
                                expandedWidth = FlowOptionExpandedWidth.MaxWidth(Dp.Infinity),
                            ) {
                                Box(Modifier.width(80.dp).height(40.dp))
                            }
                        }
                    }
                    FlowOptions(
                        modifier = Modifier.width(240.dp),
                        state = drawerState,
                        expansionStyle = FlowOptionsExpansionStyle.RowPreservingDrawer,
                        autoBringIntoView = false,
                        contentPadding = PaddingValues(0.dp),
                        scrollable = false,
                    ) {
                        section(key = "drawer_options") {
                            expandableOption(
                                key = "drawer",
                                title = "Drawer",
                                subtitle = "Short",
                                expandedWidth = FlowOptionExpandedWidth.MaxWidth(Dp.Infinity),
                            ) {
                                Box(
                                    Modifier
                                        .width(80.dp)
                                        .height(40.dp)
                                        .onGloballyPositioned { drawerBodyBounds.set(it.rootRect()) },
                                )
                            }
                        }
                    }
                }
            }
        }

        waitForIdle()

        val density = checkNotNull(densityRef.get())
        val expandedNodes = onAllNodes(optionStateMatcher("Expanded"), useUnmergedTree = true)
            .fetchSemanticsNodes()
        val inline = expandedNodes.first().boundsInRoot
        val containerWidthPx = with(density) { 240.dp.toPx() }
        assertTrue("Dp.Infinity should wrap the reflow card to content", inline.width < containerWidthPx - 1f)

        val drawerBodyLeft = checkNotNull(drawerBodyBounds.get()).left
        val drawerCloseRight = onNodeWithContentDescription("Close Drawer")
            .fetchSemanticsNode().boundsInRoot.right
        val paddingPx = with(density) { 14.dp.toPx() }
        val endPaddingPx = with(density) { 6.dp.toPx() }
        val drawerWidth = drawerCloseRight + endPaddingPx - (drawerBodyLeft - paddingPx)
        assertTrue("Dp.Infinity should wrap the drawer panel to content", drawerWidth < containerWidthPx - 1f)
    }

    @Test
    fun standaloneCardAndDrawerPanelSupportMaxWidthAndFullWidth() = runComposeUiTest {
        val cardMax = AtomicReference<Rect?>()
        val cardFull = AtomicReference<Rect?>()
        val drawerMax = AtomicReference<Rect?>()
        val drawerFull = AtomicReference<Rect?>()
        val densityRef = AtomicReference<Density>()

        setContent {
            densityRef.set(LocalDensity.current)
            MaterialTheme {
                Column {
                    Box(Modifier.width(300.dp)) {
                        FlowOptionCard(
                            title = "Card",
                            isExpanded = true,
                            onToggle = {},
                            modifier = Modifier.onGloballyPositioned { cardMax.set(it.rootRect()) },
                            expandedWidth = FlowOptionExpandedWidth.MaxWidth(150.dp),
                            expandedContent = { Box(Modifier.width(80.dp).height(48.dp)) },
                        )
                    }
                    Box(Modifier.width(300.dp)) {
                        FlowOptionCard(
                            title = "Full Card",
                            isExpanded = true,
                            onToggle = {},
                            modifier = Modifier.onGloballyPositioned { cardFull.set(it.rootRect()) },
                            expandedWidth = FlowOptionExpandedWidth.FullWidth,
                            expandedContent = { Box(Modifier.width(80.dp).height(48.dp)) },
                        )
                    }
                    Box(Modifier.width(300.dp)) {
                        FlowOptionDrawerPanel(
                            title = "Panel",
                            onCollapse = {},
                            anchorCenterXProvider = { 50f },
                            modifier = Modifier.onGloballyPositioned { drawerMax.set(it.rootRect()) },
                            expandedWidth = FlowOptionExpandedWidth.MaxWidth(150.dp),
                            content = { Box(Modifier.width(80.dp).height(48.dp)) },
                        )
                    }
                    Box(Modifier.width(300.dp)) {
                        FlowOptionDrawerPanel(
                            title = "Full Panel",
                            onCollapse = {},
                            anchorCenterXProvider = { 50f },
                            modifier = Modifier.onGloballyPositioned { drawerFull.set(it.rootRect()) },
                            expandedWidth = FlowOptionExpandedWidth.FullWidth,
                            content = { Box(Modifier.width(80.dp).height(48.dp)) },
                        )
                    }
                }
            }
        }

        waitForIdle()

        val density = checkNotNull(densityRef.get())
        val capPx = with(density) { 150.dp.toPx() }
        val fullWidthPx = with(density) { 300.dp.toPx() }
        val cardMaxWidth = checkNotNull(cardMax.get()).width
        val cardFullWidth = checkNotNull(cardFull.get()).width
        val drawerMaxWidth = checkNotNull(drawerMax.get()).width
        val drawerFullWidth = checkNotNull(drawerFull.get()).width

        assertTrue("A standalone card should wrap below its cap", cardMaxWidth < capPx - 1f)
        assertTrue("A standalone full-width card should fill its parent", abs(cardFullWidth - fullWidthPx) < 1f)
        assertTrue("A standalone drawer panel should wrap below its cap", drawerMaxWidth < capPx - 1f)
        assertTrue("A standalone full-width drawer panel should fill its parent", abs(drawerFullWidth - fullWidthPx) < 1f)
    }

    @Test
    fun cappedCardKeepsLastItemReachableInABoundedParent() = assertBoundedPanelScroll(isDrawer = false)

    @Test
    fun cappedDrawerKeepsLastItemReachableInABoundedParent() = assertBoundedPanelScroll(isDrawer = true)

    private fun assertBoundedPanelScroll(isDrawer: Boolean) = runComposeUiTest {
        val scroll = ScrollState(0)
        val panelBounds = AtomicReference<Rect?>()
        val lastItemBounds = AtomicReference<Rect?>()
        val panelModifier = Modifier.onGloballyPositioned { panelBounds.set(it.rootRect()) }
        val expandedWidth = FlowOptionExpandedWidth.MaxWidth(180.dp)
        val body: @Composable () -> Unit = {
            Column(Modifier.width(100.dp).verticalScroll(scroll)) {
                Box(Modifier.height(300.dp))
                Box(Modifier.height(24.dp).onGloballyPositioned { lastItemBounds.set(it.rootRect()) })
            }
        }

        setContent {
            MaterialTheme {
                Box(Modifier.heightIn(max = 160.dp)) {
                    if (isDrawer) {
                        FlowOptionDrawerPanel(
                            title = "Panel",
                            onCollapse = {},
                            anchorCenterXProvider = { null },
                            modifier = panelModifier,
                            expandedWidth = expandedWidth,
                            content = body,
                        )
                    } else {
                        FlowOptionCard(
                            title = "Card",
                            isExpanded = true,
                            onToggle = {},
                            modifier = panelModifier,
                            expandedWidth = expandedWidth,
                            expandedContent = body,
                        )
                    }
                }
            }
        }

        runOnIdle { scroll.dispatchRawDelta(1_000f) }
        waitForIdle()
        assertEquals(scroll.maxValue, scroll.value)
        val panel = checkNotNull(panelBounds.get())
        val lastItem = checkNotNull(lastItemBounds.get())
        assertTrue("The last item should fit in the panel after scrolling: $lastItem vs $panel", lastItem.bottom <= panel.bottom)
    }

    @Test
    fun unboundedDrawerCanWrapPastItsNarrowAnchorInsideHorizontalScroll() = runComposeUiTest {
        val state = FlowOptionsState(initialExpandedKeys = setOf("wide"))
        val rootBounds = AtomicReference<Rect?>()
        val bodyBounds = AtomicReference<Rect?>()
        val densityRef = AtomicReference<Density>()

        setContent {
            densityRef.set(LocalDensity.current)
            MaterialTheme {
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    FlowOptions(
                        modifier = Modifier.onGloballyPositioned { rootBounds.set(it.rootRect()) },
                        state = state,
                        expansionStyle = FlowOptionsExpansionStyle.RowPreservingDrawer,
                        autoBringIntoView = false,
                        contentPadding = PaddingValues(0.dp),
                        scrollable = false,
                    ) {
                        section(key = "options") {
                            expandableOption(
                                key = "wide",
                                title = "W",
                                subtitle = "Wide details",
                                expandedWidth = FlowOptionExpandedWidth.MaxWidth(360.dp),
                            ) {
                                Box(
                                    Modifier
                                        .width(320.dp)
                                        .height(48.dp)
                                        .onGloballyPositioned { bodyBounds.set(it.rootRect()) },
                                )
                            }
                        }
                    }
                }
            }
        }

        waitForIdle()

        val density = checkNotNull(densityRef.get())
        val anchor = onNode(optionStateMatcher("Expanded"), useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val body = checkNotNull(bodyBounds.get())
        val root = checkNotNull(rootBounds.get())
        val expectedBodyWidth = with(density) { 320.dp.toPx() }
        val expectedPanelWidth = with(density) { 348.dp.toPx() }
        val visibleWidthGap = with(density) { 150.dp.toPx() }

        assertTrue("The expanded drawer body should remain visibly wider than its anchor", body.width > anchor.width + visibleWidthGap)
        assertTrue("The body should retain its requested width in the unbounded host", abs(body.width - expectedBodyWidth) < 1f)
        assertTrue("The unbounded FlowOptions layout should include its wider drawer panel", root.width >= expectedPanelWidth - 1f)
        assertTrue("The panel should be measured wider than the anchor tile", expectedPanelWidth > anchor.width)
    }

    private fun optionStateMatcher(description: String): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, description)

    private fun LayoutCoordinates.rootRect(): Rect {
        val position = positionInRoot()
        return Rect(
            left = position.x,
            top = position.y,
            right = position.x + size.width,
            bottom = position.y + size.height,
        )
    }

    private fun Color.isNear(other: Color): Boolean =
        abs(red - other.red) < 0.08f &&
            abs(green - other.green) < 0.08f &&
            abs(blue - other.blue) < 0.08f
}
