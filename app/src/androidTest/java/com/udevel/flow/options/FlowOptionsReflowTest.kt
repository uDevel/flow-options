package com.udevel.flow.options

import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AltRoute
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.udevel.flow.options.lib.FlowOptionCard
import com.udevel.flow.options.lib.FlowOptionSectionCard
import com.udevel.flow.options.lib.FlowOptions
import com.udevel.flow.options.lib.FlowOptionsExpansionMode
import com.udevel.flow.options.lib.FlowOptionsExpansionStyle
import com.udevel.flow.options.lib.FlowOptionsSectionStyle
import com.udevel.flow.options.lib.FlowOptionsState
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FlowOptionsReflowTest {

    @Test
    fun closingExpandedSecondItemKeepsFirstItemStationary() {
        val state = FlowOptionsState(
            initialExpandedKeys = setOf("accent"),
            initialExpansionMode = FlowOptionsExpansionMode.Single,
        )
        val densityRef = AtomicReference<Density>()
        val themeTop = AtomicReference<Float>()
        val accentTop = AtomicReference<Float>()
        val accentLeft = AtomicReference<Float>()
        val accentHeight = AtomicReference<Int>()
        val trackingDrift = AtomicReference(false)
        val baselineThemeTop = AtomicReference<Float>()
        val maxThemeYDrift = AtomicReference(0f)

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    densityRef.set(LocalDensity.current)
                    FlowOptions(
                        modifier = Modifier.width(360.dp),
                        state = state,
                        expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                        itemVerticalAlignment = Alignment.CenterVertically,
                        autoBringIntoView = false,
                        contentPadding = PaddingValues(16.dp),
                        scrollable = false,
                    ) {
                        section(key = "appearance") {
                            item(key = "theme") {
                                Box(
                                    modifier = Modifier
                                        .width(100.dp)
                                        .height(56.dp)
                                        .onGloballyPositioned { coords ->
                                            val y = coords.positionInRoot().y
                                            themeTop.set(y)
                                            if (trackingDrift.get()) {
                                                val base = baselineThemeTop.get() ?: y
                                                val drift = abs(y - base)
                                                maxThemeYDrift.updateAndGet { prev -> maxOf(prev, drift) }
                                            }
                                        },
                                )
                            }
                            item(key = "accent") {
                                Column(
                                    modifier = Modifier
                                        .then(if (isExpanded) Modifier.fillMaxWidth() else Modifier.width(110.dp))
                                        .height(if (isExpanded) 240.dp else 56.dp)
                                        .onGloballyPositioned { coords ->
                                            accentTop.set(coords.positionInRoot().y)
                                            accentLeft.set(coords.positionInRoot().x)
                                            accentHeight.set(coords.size.height)
                                        },
                                ) {}
                            }
                            item(key = "text_scale") {
                                Box(
                                    modifier = Modifier
                                        .width(120.dp)
                                        .height(56.dp),
                                )
                            }
                        }
                    }
                }
            }

            awaitCondition("Accent should start expanded on row 2 below Theme") {
                val density = densityRef.get() ?: return@awaitCondition false
                val tTop = themeTop.get() ?: return@awaitCondition false
                val aTop = accentTop.get() ?: return@awaitCondition false
                val aHeight = accentHeight.get() ?: return@awaitCondition false
                val minRowOffsetPx = with(density) { 50.dp.toPx() }
                val expandedHeightPx = with(density) { 240.dp.roundToPx() }
                aTop > tTop + minRowOffsetPx && abs(aHeight - expandedHeightPx) <= 1
            }

            val initialThemeTop = checkNotNull(themeTop.get())
            baselineThemeTop.set(initialThemeTop)
            trackingDrift.set(true)

            scenario.onActivity { state.collapse("accent") }

            awaitCondition("Accent should finish collapsing back onto row 1 beside Theme") {
                val density = densityRef.get() ?: return@awaitCondition false
                val aTop = accentTop.get() ?: return@awaitCondition false
                val aLeft = accentLeft.get() ?: return@awaitCondition false
                val aHeight = accentHeight.get() ?: return@awaitCondition false
                val minLeftPx = with(density) { 50.dp.toPx() }
                val compactHeightPx = with(density) { 56.dp.roundToPx() }
                abs(aTop - initialThemeTop) < 1f && aLeft > minLeftPx && abs(aHeight - compactHeightPx) <= 1
            }
            // Wait briefly after reaching target to ensure no trailing oscillation
            SystemClock.sleep(200)

            val drift = maxThemeYDrift.get()
            assertTrue(
                "Theme card shifted vertically by ${drift}px while Accent collapsed (expected < 1px)",
                drift < 1f,
            )
        }
    }

    @Test
    fun switchingFromSecondToThirdItemKeepsFirstItemStationary() {
        val state = FlowOptionsState(
            initialExpandedKeys = setOf("accent"),
            initialExpansionMode = FlowOptionsExpansionMode.Single,
        )
        val densityRef = AtomicReference<Density>()
        val themeTop = AtomicReference<Float>()
        val accentTop = AtomicReference<Float>()
        val textScaleTop = AtomicReference<Float>()
        val trackingDrift = AtomicReference(false)
        val baselineThemeTop = AtomicReference<Float>()
        val maxThemeYDrift = AtomicReference(0f)

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    densityRef.set(LocalDensity.current)
                    FlowOptions(
                        modifier = Modifier.width(360.dp),
                        state = state,
                        expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                        itemVerticalAlignment = Alignment.CenterVertically,
                        autoBringIntoView = false,
                        contentPadding = PaddingValues(16.dp),
                        scrollable = false,
                    ) {
                        section(key = "appearance") {
                            item(key = "theme") {
                                Box(
                                    modifier = Modifier
                                        .width(100.dp)
                                        .height(56.dp)
                                        .onGloballyPositioned { coords ->
                                            val y = coords.positionInRoot().y
                                            themeTop.set(y)
                                            if (trackingDrift.get()) {
                                                val base = baselineThemeTop.get() ?: y
                                                val drift = abs(y - base)
                                                maxThemeYDrift.updateAndGet { prev -> maxOf(prev, drift) }
                                            }
                                        },
                                )
                            }
                            item(key = "accent") {
                                Box(
                                    modifier = Modifier
                                        .then(if (isExpanded) Modifier.fillMaxWidth() else Modifier.width(110.dp))
                                        .height(if (isExpanded) 240.dp else 56.dp)
                                        .onGloballyPositioned { coords ->
                                            accentTop.set(coords.positionInRoot().y)
                                        },
                                )
                            }
                            item(key = "text_scale") {
                                Box(
                                    modifier = Modifier
                                        .then(if (isExpanded) Modifier.fillMaxWidth() else Modifier.width(120.dp))
                                        .height(if (isExpanded) 220.dp else 56.dp)
                                        .onGloballyPositioned { coords ->
                                            textScaleTop.set(coords.positionInRoot().y)
                                        },
                                )
                            }
                        }
                    }
                }
            }

            awaitCondition("Accent should start expanded below Theme") {
                val density = densityRef.get() ?: return@awaitCondition false
                val tTop = themeTop.get() ?: return@awaitCondition false
                val aTop = accentTop.get() ?: return@awaitCondition false
                aTop > tTop + with(density) { 50.dp.toPx() }
            }

            val initialThemeTop = checkNotNull(themeTop.get())
            baselineThemeTop.set(initialThemeTop)
            trackingDrift.set(true)

            scenario.onActivity { state.expand("text_scale") }

            awaitCondition("Accent should return to row 1 while TextScale expands on row 2") {
                val density = densityRef.get() ?: return@awaitCondition false
                val aTop = accentTop.get() ?: return@awaitCondition false
                val tsTop = textScaleTop.get() ?: return@awaitCondition false
                abs(aTop - initialThemeTop) < 1f && tsTop > initialThemeTop + with(density) { 50.dp.toPx() }
            }
            SystemClock.sleep(200)

            val drift = maxThemeYDrift.get()
            assertTrue(
                "Theme card shifted vertically by ${drift}px when switching Accent -> TextScale (expected < 1px)",
                drift < 1f,
            )
        }
    }

    @Test
    fun closingRealFlowOptionCardKeepsThemeCardStationary() {
        val state = FlowOptionsState(
            initialExpandedKeys = setOf("accent"),
            initialExpansionMode = FlowOptionsExpansionMode.Single,
        )
        val densityRef = AtomicReference<Density>()
        val themeTop = AtomicReference<Float>()
        val accentTop = AtomicReference<Float>()
        val accentLeft = AtomicReference<Float>()
        val nextSectionTop = AtomicReference<Float>()
        val tracking = AtomicReference(false)
        val baselineThemeTop = AtomicReference<Float>()
        val maxThemeYDrift = AtomicReference(0f)
        val maxNextSectionDownwardBounce = AtomicReference(0f)
        val lastNextSectionTop = AtomicReference<Float>()

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    densityRef.set(LocalDensity.current)
                    MaterialTheme {
                        FlowOptions(
                            modifier = Modifier.width(390.dp),
                            state = state,
                            expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                            itemVerticalAlignment = Alignment.CenterVertically,
                            contentPadding = PaddingValues(16.dp),
                            scrollable = true,
                        ) {
                            section(key = "appearance", title = "Appearance") {
                                item(key = "theme") {
                                    FlowOptionCard(
                                        title = "Theme",
                                        valueSummary = "System",
                                        subtitle = "Choose light or dark",
                                        isExpanded = isExpanded,
                                        onToggle = ::toggle,
                                        modifier = Modifier.onGloballyPositioned { coords ->
                                            val y = coords.positionInRoot().y
                                            themeTop.set(y)
                                            if (tracking.get()) {
                                                val base = baselineThemeTop.get() ?: y
                                                val drift = abs(y - base)
                                                maxThemeYDrift.updateAndGet { prev -> maxOf(prev, drift) }
                                            }
                                        },
                                    ) {
                                        Box(Modifier.fillMaxWidth().height(160.dp))
                                    }
                                }
                                item(key = "accent") {
                                    FlowOptionCard(
                                        title = "Accent",
                                        valueSummary = "Indigo",
                                        subtitle = "Pick a primary highlight color",
                                        isExpanded = isExpanded,
                                        onToggle = ::toggle,
                                        modifier = Modifier.onGloballyPositioned { coords ->
                                            accentTop.set(coords.positionInRoot().y)
                                            accentLeft.set(coords.positionInRoot().x)
                                        },
                                    ) {
                                        Box(Modifier.fillMaxWidth().height(180.dp))
                                    }
                                }
                                item(key = "text_scale") {
                                    FlowOptionCard(
                                        title = "Text scale",
                                        valueSummary = "100%",
                                        isExpanded = isExpanded,
                                        onToggle = ::toggle,
                                    ) {
                                        Box(Modifier.fillMaxWidth().height(140.dp))
                                    }
                                }
                            }
                            section(
                                key = "notifications",
                                header = {
                                    Text(
                                        text = "Notifications",
                                        modifier = Modifier.onGloballyPositioned { coords ->
                                            val y = coords.positionInRoot().y
                                            nextSectionTop.set(y)
                                            if (tracking.get()) {
                                                val prev = lastNextSectionTop.getAndSet(y)
                                                if (prev != null && y > prev) {
                                                    val downward = y - prev
                                                    maxNextSectionDownwardBounce.updateAndGet { max ->
                                                        maxOf(max, downward)
                                                    }
                                                }
                                            }
                                        },
                                    )
                                },
                            ) {
                                item(key = "quiet_hours") {
                                    FlowOptionCard(
                                        title = "Quiet hours",
                                        valueSummary = "10 PM - 7 AM",
                                        isExpanded = isExpanded,
                                        onToggle = ::toggle,
                                    ) {
                                        Box(Modifier.fillMaxWidth().height(120.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            awaitCondition("Accent card should start expanded below Theme card") {
                val density = densityRef.get() ?: return@awaitCondition false
                val tTop = themeTop.get() ?: return@awaitCondition false
                val aTop = accentTop.get() ?: return@awaitCondition false
                val sTop = nextSectionTop.get() ?: return@awaitCondition false
                val minRowOffsetPx = with(density) { 40.dp.toPx() }
                val minExpandedSpanPx = with(density) { 150.dp.toPx() }
                aTop > tTop + minRowOffsetPx && sTop > aTop + minExpandedSpanPx
            }

            val initialThemeTop = checkNotNull(themeTop.get())
            val initialNextSectionTop = checkNotNull(nextSectionTop.get())
            baselineThemeTop.set(initialThemeTop)
            lastNextSectionTop.set(initialNextSectionTop)
            tracking.set(true)

            scenario.onActivity { state.collapse("accent") }

            awaitCondition("Accent card should finish collapsing beside Theme card") {
                val density = densityRef.get() ?: return@awaitCondition false
                val aTop = accentTop.get() ?: return@awaitCondition false
                val aLeft = accentLeft.get() ?: return@awaitCondition false
                val sTop = nextSectionTop.get() ?: return@awaitCondition false
                val minLeftPx = with(density) { 50.dp.toPx() }
                val minCollapseDeltaPx = with(density) { 150.dp.toPx() }
                abs(aTop - initialThemeTop) < 1f &&
                    aLeft > minLeftPx &&
                    sTop < initialNextSectionTop - minCollapseDeltaPx
            }
            SystemClock.sleep(200)

            val drift = maxThemeYDrift.get()
            assertTrue(
                "Theme FlowOptionCard shifted vertically by ${drift}px while Accent collapsed (expected < 1px)",
                drift < 1f,
            )
            val downwardBounce = maxNextSectionDownwardBounce.get()
            assertTrue(
                "Notifications header bounced downward by ${downwardBounce}px while Accent collapsed (expected < 1px)",
                downwardBounce < 1f,
            )
        }
    }

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun expandingFlowOptionCardRevealsExpandedItemsDuringOpeningWithoutExtraWrapping() {
        val state = FlowOptionsState(initialExpansionMode = FlowOptionsExpansionMode.Single)
        val subtitleText = "Route outbound requests through a proxy"
        val animationScale = object : MotionDurationScale {
            override val scaleFactor = 1f
        }

        runComposeUiTest(ComposeUiTestConfig(effectContext = animationScale)) {
            setContent {
                MaterialTheme {
                    FlowOptions(
                        modifier = Modifier.width(390.dp),
                        state = state,
                        autoBringIntoView = false,
                        contentPadding = PaddingValues(16.dp),
                        scrollable = false,
                    ) {
                        section(key = "network", title = "Network rules") {
                            item(key = "proxy") {
                                FlowOptionCard(
                                    title = "Proxy",
                                    valueSummary = "System",
                                    subtitle = subtitleText,
                                    icon = Icons.AutoMirrored.Rounded.AltRoute,
                                    isExpanded = isExpanded,
                                    onToggle = ::toggle,
                                    modifier = Modifier.testTag("proxy_card"),
                                ) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        listOf("Direct", "System", "Manual").forEach { label ->
                                            FilterChip(
                                                selected = label == "System",
                                                onClick = {},
                                                label = { Text(label) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val card = onNodeWithTag("proxy_card", useUnmergedTree = true)
            val collapsedWidth = card.fetchSemanticsNode().size.width
            val revealedWidths = mutableListOf<Int>()
            val subtitleHeights = mutableListOf<Int>()
            mainClock.autoAdvance = false
            runOnIdle { state.expand("proxy") }
            repeat(35) {
                mainClock.advanceTimeByFrame()
                onAllNodesWithText(subtitleText, useUnmergedTree = true)
                    .fetchSemanticsNodes().singleOrNull()?.let { subtitleHeights.add(it.size.height) }
                val direct = onAllNodesWithText("Direct", useUnmergedTree = true)
                    .fetchSemanticsNodes().singleOrNull()
                if (direct != null && direct.boundsInRoot.height > 10f) {
                    revealedWidths.add(card.fetchSemanticsNode().size.width)
                }
            }

            mainClock.autoAdvance = true
            val expandedWidth = card.fetchSemanticsNode().size.width
            val settled = onNodeWithText(subtitleText, useUnmergedTree = true)
                .fetchSemanticsNode().size.height
            assertTrue("Subtitle should be measured during opening", subtitleHeights.isNotEmpty())
            val peak = subtitleHeights.max()
            assertTrue("Settled subtitle height should be positive, was $settled", settled > 0)
            assertTrue(
                "Subtitle temporarily wrapped taller during expansion (peak=${peak}px, settled=${settled}px)",
                peak <= settled + 1,
            )
            assertTrue(
                "Direct should appear between widths $collapsedWidth and $expandedWidth. " +
                    "Visible at $revealedWidths",
                revealedWidths.any { it > collapsedWidth && it < expandedWidth },
            )
        }
    }

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun reflowCardExpandsAndCollapsesSmoothlyFromOriginalPositionWithoutChevronSnap() {
        val state = FlowOptionsState(initialExpansionMode = FlowOptionsExpansionMode.Single)
        val animationScale = object : MotionDurationScale {
            override val scaleFactor = 1f
        }
        lateinit var density: Density

        runComposeUiTest(ComposeUiTestConfig(effectContext = animationScale)) {
            setContent {
                density = LocalDensity.current
                MaterialTheme {
                    FlowOptions(
                        modifier = Modifier.width(360.dp),
                        state = state,
                        expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                        autoBringIntoView = false,
                        contentPadding = PaddingValues(16.dp),
                        scrollable = false,
                    ) {
                        section(key = "appearance") {
                            item(key = "theme") {
                                FlowOptionCard(
                                    title = "Theme",
                                    valueSummary = "System",
                                    isExpanded = isExpanded,
                                    onToggle = ::toggle,
                                ) {
                                    Box(Modifier.fillMaxWidth().height(100.dp))
                                }
                            }
                            item(key = "accent") {
                                FlowOptionCard(
                                    title = "Accent",
                                    valueSummary = "Indigo",
                                    subtitle = "Pick a primary highlight color",
                                    isExpanded = isExpanded,
                                    onToggle = ::toggle,
                                    modifier = Modifier.testTag("accent_card"),
                                ) {
                                    Box(Modifier.fillMaxWidth().height(160.dp))
                                }
                            }
                        }
                    }
                }
            }

            val card = onNodeWithTag("accent_card", useUnmergedTree = true)
            val originalBounds = card.fetchSemanticsNode().boundsInRoot

            val expandLefts = mutableListOf<Float>()
            val expandWidths = mutableListOf<Float>()
            mainClock.autoAdvance = false
            runOnIdle { state.expand("accent") }
            repeat(30) {
                mainClock.advanceTimeByFrame()
                val bounds = card.fetchSemanticsNode().boundsInRoot
                expandLefts.add(bounds.left)
                expandWidths.add(bounds.width)
            }
            mainClock.autoAdvance = true
            waitForIdle()
            val expandedBounds = card.fetchSemanticsNode().boundsInRoot

            assertTrue(
                "Accent should start to the right of its expanded left edge " +
                    "(originalLeft=${originalBounds.left}, expandedLeft=${expandedBounds.left})",
                originalBounds.left > expandedBounds.left + 20f,
            )
            assertTrue(
                "Expand should animate smoothly from original x position (lefts=$expandLefts)",
                expandLefts.any { it > expandedBounds.left + 5f && it < originalBounds.left - 5f },
            )
            assertTrue(
                "Expand should animate smoothly across intermediate widths (widths=$expandWidths)",
                expandWidths.any { it > originalBounds.width + 10f && it < expandedBounds.width - 10f },
            )

            val expectedChevronCenterFromEndPx = with(density) { (14.dp + 9.dp).toPx() }
            val collapseLefts = mutableListOf<Float>()
            val collapseWidths = mutableListOf<Float>()
            var maxChevronEndGapDrift = 0f
            mainClock.autoAdvance = false
            runOnIdle { state.collapse("accent") }
            repeat(30) {
                mainClock.advanceTimeByFrame()
                val bounds = card.fetchSemanticsNode().boundsInRoot
                collapseLefts.add(bounds.left)
                collapseWidths.add(bounds.width)
                val chevron = onNodeWithContentDescription("Expand Accent", useUnmergedTree = true)
                    .fetchSemanticsNode().boundsInRoot
                val chevronCenterFromEnd = bounds.right - chevron.center.x
                maxChevronEndGapDrift = maxOf(
                    maxChevronEndGapDrift,
                    abs(chevronCenterFromEnd - expectedChevronCenterFromEndPx),
                )
            }
            mainClock.autoAdvance = true
            waitForIdle()
            val collapsedBounds = card.fetchSemanticsNode().boundsInRoot

            assertTrue(
                "Collapse should animate smoothly back to original x position (lefts=$collapseLefts)",
                collapseLefts.any { it > expandedBounds.left + 5f && it < originalBounds.left - 5f },
            )
            assertTrue(
                "Collapse should animate smoothly across intermediate widths instead of snapping (widths=$collapseWidths)",
                collapseWidths.any { it > originalBounds.width + 10f && it < expandedBounds.width - 10f },
            )
            assertTrue(
                "Chevron center should stay anchored to card end edge during collapse (maxDrift=${maxChevronEndGapDrift}px)",
                maxChevronEndGapDrift < 2f,
            )
            assertTrue(
                "Card should settle back at original position (collapsed=$collapsedBounds, original=$originalBounds)",
                abs(collapsedBounds.left - originalBounds.left) < 1f &&
                    abs(collapsedBounds.top - originalBounds.top) < 1f,
            )
        }
    }

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun reducedMotionBringsExpandedItemIntoViewWithoutMultiFrameGliding() {
        val state = FlowOptionsState(initialExpansionMode = FlowOptionsExpansionMode.Single)
        val reducedMotion = object : MotionDurationScale {
            override val scaleFactor = 0f
        }
        lateinit var scrollState: ScrollState

        runComposeUiTest(ComposeUiTestConfig(effectContext = reducedMotion)) {
            setContent {
                scrollState = rememberScrollState()
                MaterialTheme {
                    FlowOptions(
                        modifier = Modifier
                            .width(360.dp)
                            .height(220.dp),
                        state = state,
                        scrollState = scrollState,
                        expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        section(key = "list") {
                            item(key = "top_spacer", fullWidth = true) {
                                Box(Modifier.fillMaxWidth().height(160.dp))
                            }
                            item(key = "bottom_card") {
                                FlowOptionCard(
                                    title = "Bottom option",
                                    isExpanded = isExpanded,
                                    onToggle = ::toggle,
                                ) {
                                    Box(Modifier.fillMaxWidth().height(150.dp))
                                }
                            }
                        }
                    }
                }
            }

            mainClock.autoAdvance = false
            runOnIdle { state.expand("bottom_card") }
            repeat(5) {
                mainClock.advanceTimeByFrame()
            }
            val scrollAfterReducedMotion = scrollState.value
            mainClock.autoAdvance = true
            waitForIdle()
            val finalScroll = scrollState.value

            assertTrue(
                "Reduced motion should jump scroll into view immediately without gliding " +
                    "(after5Frames=$scrollAfterReducedMotion, final=$finalScroll)",
                scrollAfterReducedMotion > 50 && abs(finalScroll - scrollAfterReducedMotion) <= 2,
            )
        }
    }

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun collapsingCardStaysElevatedOverSiblingsDuringLongBoundsTween() {
        val state = FlowOptionsState(
            initialExpandedKeys = setOf("accent"),
            initialExpansionMode = FlowOptionsExpansionMode.Single,
        )
        val animationScale = object : MotionDurationScale {
            override val scaleFactor = 1f
        }
        val longBoundsTransform = BoundsTransform { _, _ ->
            tween(durationMillis = 1500, easing = LinearEasing)
        }
        val drawOrder = mutableListOf<String>()
        var drawNonce by mutableIntStateOf(0)

        runComposeUiTest(ComposeUiTestConfig(effectContext = animationScale)) {
            setContent {
                MaterialTheme {
                    FlowOptions(
                        modifier = Modifier.width(360.dp),
                        state = state,
                        expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                        boundsTransform = longBoundsTransform,
                        autoBringIntoView = false,
                        contentPadding = PaddingValues(16.dp),
                        scrollable = false,
                    ) {
                        section(key = "appearance") {
                            item(key = "theme") {
                                Box(Modifier.width(100.dp).height(56.dp))
                            }
                            item(key = "accent") {
                                Box(
                                    modifier = Modifier
                                        .then(if (isExpanded) Modifier.fillMaxWidth() else Modifier.width(110.dp))
                                        .height(if (isExpanded) 240.dp else 56.dp)
                                        .drawBehind {
                                            drawNonce
                                            drawOrder.add("accent")
                                        },
                                )
                            }
                            item(key = "text_scale") {
                                Box(
                                    modifier = Modifier
                                        .width(120.dp)
                                        .height(56.dp)
                                        .drawBehind {
                                            drawNonce
                                            drawOrder.add("text_scale")
                                        },
                                )
                            }
                        }
                    }
                }
            }

            fun sampleDrawOrder(): List<String> {
                runOnIdle {
                    drawOrder.clear()
                    drawNonce++
                }
                waitForIdle()
                return drawOrder.toList()
            }

            mainClock.autoAdvance = false
            runOnIdle { state.collapse("accent") }

            // Advance past the old 700ms cutoff while the 1500ms bounds tween is still collapsing.
            mainClock.advanceTimeBy(900L)
            val orderAt900ms = sampleDrawOrder()
            assertTrue(
                "Collapsing card should still draw after later sibling at 900ms (order=$orderAt900ms)",
                orderAt900ms.lastIndexOf("accent") > orderAt900ms.lastIndexOf("text_scale"),
            )

            mainClock.advanceTimeBy(400L)
            val orderAt1300ms = sampleDrawOrder()
            assertTrue(
                "Collapsing card should still draw after later sibling at 1300ms (order=$orderAt1300ms)",
                orderAt1300ms.lastIndexOf("accent") > orderAt1300ms.lastIndexOf("text_scale"),
            )

            // Let the 1500ms tween complete and settle.
            mainClock.advanceTimeBy(400L)
            repeat(5) { mainClock.advanceTimeByFrame() }
            val settledOrder = sampleDrawOrder()
            assertTrue(
                "Collapsed card should return to normal sibling draw order after tween completes " +
                    "(order=$settledOrder)",
                settledOrder.lastIndexOf("accent") < settledOrder.lastIndexOf("text_scale"),
            )
        }
    }

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun collapsingCardStaysElevatedOverSiblingsDuringDelayedBoundsTween() {
        val state = FlowOptionsState(
            initialExpandedKeys = setOf("accent"),
            initialExpansionMode = FlowOptionsExpansionMode.Single,
        )
        val animationScale = object : MotionDurationScale {
            override val scaleFactor = 1f
        }
        val delayedBoundsTransform = BoundsTransform { _, _ ->
            tween(durationMillis = 300, delayMillis = 150, easing = LinearEasing)
        }
        val drawOrder = mutableListOf<String>()
        var drawNonce by mutableIntStateOf(0)

        runComposeUiTest(ComposeUiTestConfig(effectContext = animationScale)) {
            setContent {
                MaterialTheme {
                    FlowOptions(
                        modifier = Modifier.width(360.dp),
                        state = state,
                        expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                        boundsTransform = delayedBoundsTransform,
                        autoBringIntoView = false,
                        contentPadding = PaddingValues(16.dp),
                        scrollable = false,
                    ) {
                        section(key = "appearance") {
                            item(key = "theme") {
                                Box(Modifier.width(100.dp).height(56.dp))
                            }
                            item(key = "accent") {
                                Box(
                                    modifier = Modifier
                                        .then(if (isExpanded) Modifier.fillMaxWidth() else Modifier.width(110.dp))
                                        .height(if (isExpanded) 240.dp else 56.dp)
                                        .drawBehind {
                                            drawNonce
                                            drawOrder.add("accent")
                                        },
                                )
                            }
                            item(key = "text_scale") {
                                Box(
                                    modifier = Modifier
                                        .width(120.dp)
                                        .height(56.dp)
                                        .drawBehind {
                                            drawNonce
                                            drawOrder.add("text_scale")
                                        },
                                )
                            }
                        }
                    }
                }
            }

            fun sampleDrawOrder(): List<String> {
                runOnIdle {
                    drawOrder.clear()
                    drawNonce++
                }
                waitForIdle()
                return drawOrder.toList()
            }

            mainClock.autoAdvance = false
            runOnIdle { state.collapse("accent") }

            // Step frame-by-frame during the 150ms delay where coordinates remain unchanged.
            repeat(5) { mainClock.advanceTimeByFrame() }
            val orderDuringDelay = sampleDrawOrder()
            assertTrue(
                "Collapsing card should stay elevated during start delay (order=$orderDuringDelay)",
                orderDuringDelay.lastIndexOf("accent") > orderDuringDelay.lastIndexOf("text_scale"),
            )

            // Check again mid-tween after movement begins.
            mainClock.advanceTimeBy(200L)
            val orderMidTween = sampleDrawOrder()
            assertTrue(
                "Collapsing card should stay elevated mid-tween (order=$orderMidTween)",
                orderMidTween.lastIndexOf("accent") > orderMidTween.lastIndexOf("text_scale"),
            )

            // Complete delay (150ms) + duration (300ms) and verify zIndex resets.
            mainClock.advanceTimeBy(300L)
            repeat(5) { mainClock.advanceTimeByFrame() }
            val settledOrder = sampleDrawOrder()
            assertTrue(
                "Collapsed card should return to normal sibling draw order after delayed tween finishes " +
                    "(order=$settledOrder)",
                settledOrder.lastIndexOf("accent") < settledOrder.lastIndexOf("text_scale"),
            )
        }
    }

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun highMotionScaleAutoScrollTracksFullExpandedBottomEdge() {
        val state = FlowOptionsState(initialExpansionMode = FlowOptionsExpansionMode.Single)
        val slowMotion = object : MotionDurationScale {
            override val scaleFactor = 10f
        }
        val slowBoundsTransform = BoundsTransform { _, _ ->
            tween(durationMillis = 500, easing = LinearEasing)
        }
        lateinit var scrollState: ScrollState

        runComposeUiTest(ComposeUiTestConfig(effectContext = slowMotion)) {
            setContent {
                scrollState = rememberScrollState()
                MaterialTheme {
                    FlowOptions(
                        modifier = Modifier
                            .testTag("slow_viewport")
                            .width(360.dp)
                            .height(220.dp),
                        state = state,
                        scrollState = scrollState,
                        expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                        boundsTransform = slowBoundsTransform,
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        section(key = "list") {
                            item(key = "top_spacer", fullWidth = true) {
                                Box(Modifier.fillMaxWidth().height(160.dp))
                            }
                            item(key = "bottom_card") {
                                Box(
                                    modifier = Modifier
                                        .testTag("slow_bottom_card")
                                        .then(if (isExpanded) Modifier.fillMaxWidth() else Modifier.width(120.dp))
                                        .height(if (isExpanded) 180.dp else 48.dp),
                                )
                            }
                        }
                    }
                }
            }

            mainClock.autoAdvance = false
            runOnIdle { state.expand("bottom_card") }

            // Advance 3.6 seconds (225 frames) - previously the 4x timeout cap cut off here while
            // the 500ms tween at 10x scale still had 1.4 seconds remaining.
            repeat(225) {
                mainClock.advanceTimeByFrame()
            }
            val scrollAtOldCutoff = scrollState.value

            // Advance past the full 5s tween plus settle window (another 225 frames = 3.6s).
            repeat(225) {
                mainClock.advanceTimeByFrame()
            }
            mainClock.autoAdvance = true
            waitForIdle()

            val finalScroll = scrollState.value
            val viewportBounds = onNodeWithTag("slow_viewport", useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot
            val cardBounds = onNodeWithTag("slow_bottom_card", useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot

            assertTrue(
                "Auto-scroll should keep tracking past 3.6s at 10x motion scale " +
                    "(at3600ms=$scrollAtOldCutoff, final=$finalScroll)",
                finalScroll > scrollAtOldCutoff + 10,
            )
            assertTrue(
                "Expanded card bottom (${cardBounds.bottom}) should stay inside viewport " +
                    "(${viewportBounds.bottom}) at 10x motion scale",
                cardBounds.bottom <= viewportBounds.bottom + 1f,
            )
        }
    }

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun reducedMotionInExternalScrollContainerBringsFullyExpandedCardIntoView() {
        val state = FlowOptionsState(initialExpansionMode = FlowOptionsExpansionMode.Single)
        val reducedMotion = object : MotionDurationScale {
            override val scaleFactor = 0f
        }
        lateinit var externalScrollState: ScrollState
        lateinit var density: Density

        runComposeUiTest(ComposeUiTestConfig(effectContext = reducedMotion)) {
            setContent {
                externalScrollState = rememberScrollState()
                density = LocalDensity.current
                MaterialTheme {
                    Column(
                        modifier = Modifier
                            .testTag("external_viewport")
                            .width(360.dp)
                            .height(240.dp)
                            .verticalScroll(externalScrollState),
                    ) {
                        FlowOptions(
                            modifier = Modifier.fillMaxWidth(),
                            state = state,
                            expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                            contentPadding = PaddingValues(16.dp),
                            scrollable = false,
                        ) {
                            section(key = "list") {
                                item(key = "top_spacer", fullWidth = true) {
                                    Box(Modifier.fillMaxWidth().height(180.dp))
                                }
                                item(key = "bottom_card") {
                                    FlowOptionCard(
                                        title = "Bottom option",
                                        isExpanded = isExpanded,
                                        onToggle = ::toggle,
                                        modifier = Modifier.testTag("external_bottom_card"),
                                    ) {
                                        Box(Modifier.fillMaxWidth().height(120.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            mainClock.autoAdvance = false
            runOnIdle { state.expand("bottom_card") }
            repeat(10) {
                mainClock.advanceTimeByFrame()
            }
            val scrollAfterReducedMotion = externalScrollState.value
            mainClock.autoAdvance = true
            waitForIdle()
            val finalScroll = externalScrollState.value

            val viewportBounds = onNodeWithTag("external_viewport", useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot
            val cardBounds = onNodeWithTag("external_bottom_card", useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot
            val minExpandedHeightPx = with(density) { 120.dp.toPx() }

            assertTrue(
                "Card should be fully expanded (height=${cardBounds.height}px, expected > ${minExpandedHeightPx}px)",
                cardBounds.height > minExpandedHeightPx,
            )
            assertTrue(
                "External scroll container should have scrolled and settled " +
                    "(after10Frames=$scrollAfterReducedMotion, final=$finalScroll)",
                scrollAfterReducedMotion > 50 && abs(finalScroll - scrollAfterReducedMotion) <= 1,
            )
            assertTrue(
                "Fully expanded card ($cardBounds) should be visible inside external viewport ($viewportBounds)",
                cardBounds.top >= viewportBounds.top - 1f &&
                    cardBounds.bottom <= viewportBounds.bottom + 1f,
            )
        }
    }

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun cardSectionStyleReflowKeepsHeaderAnchoredAndTilesContainedDuringExpandAndCollapse() {
        assertCardSectionStyleAnimation(FlowOptionsExpansionStyle.InOrderReflow)
    }

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun cardSectionStyleDrawerKeepsHeaderAnchoredAndTilesContainedDuringExpandAndCollapse() {
        assertCardSectionStyleAnimation(FlowOptionsExpansionStyle.RowPreservingDrawer)
    }

    @OptIn(ExperimentalTestApi::class)
    private fun assertCardSectionStyleAnimation(style: FlowOptionsExpansionStyle) {
        val animationScale = object : MotionDurationScale {
            override val scaleFactor = 1f
        }
        val state = FlowOptionsState(initialExpansionMode = FlowOptionsExpansionMode.Single)

        runComposeUiTest(ComposeUiTestConfig(effectContext = animationScale)) {
            setContent {
                MaterialTheme {
                    FlowOptions(
                        modifier = Modifier.width(360.dp),
                        state = state,
                        expansionStyle = style,
                        autoBringIntoView = false,
                        contentPadding = PaddingValues(16.dp),
                        sectionSpacing = 16.dp,
                        scrollable = false,
                        sectionStyle = FlowOptionsSectionStyle.Card,
                        sectionCard = { content ->
                            FlowOptionSectionCard(
                                modifier = Modifier.testTag("section_card"),
                                content = content,
                            )
                        },
                    ) {
                        section(
                            key = "first",
                            header = {
                                Text("First Section", modifier = Modifier.testTag("header_first"))
                            },
                        ) {
                            expandableOption(key = "theme", title = "Theme", valueSummary = "System") {
                                Box(Modifier.fillMaxWidth().height(120.dp))
                            }
                            expandableOption(key = "accent", title = "Accent", valueSummary = "Indigo") {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                        .testTag("expanded_accent_content"),
                                )
                            }
                            expandableOption(key = "density", title = "Display density", valueSummary = "Comfortable") {
                                Box(Modifier.fillMaxWidth().height(90.dp))
                            }
                        }
                        section(
                            key = "second",
                            header = {
                                Text("Second Section", modifier = Modifier.testTag("header_second"))
                            },
                        ) {
                            expandableOption(key = "quiet", title = "Quiet hours", valueSummary = "Off") {
                                Box(Modifier.fillMaxWidth().height(100.dp))
                            }
                        }
                    }
                }
            }

            fun SemanticsNode.collectMatching(
                out: MutableList<SemanticsNode> = mutableListOf(),
                predicate: (SemanticsNode) -> Boolean,
            ): List<SemanticsNode> {
                if (predicate(this)) out.add(this)
                children.forEach { it.collectMatching(out, predicate) }
                return out
            }

            fun SemanticsNode.requireByTag(tag: String): Rect =
                collectMatching { it.config.getOrNull(SemanticsProperties.TestTag) == tag }
                    .single()
                    .unclippedBoundsInRoot()

            fun SemanticsNode.requireClickableTile(title: String): Rect =
                collectMatching { node ->
                    SemanticsActions.OnClick in node.config &&
                        node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == title } == true
                }.single().unclippedBoundsInRoot()

            fun fetchSnapshot(): SemanticsNode = onRoot().fetchSemanticsNode()

            fun fetchCards(root: SemanticsNode = fetchSnapshot()): List<Rect> =
                root.collectMatching { it.config.getOrNull(SemanticsProperties.TestTag) == "section_card" }
                    .map { it.unclippedBoundsInRoot() }
                    .sortedBy { it.top }

            waitForIdle()
            val initialRoot = fetchSnapshot()
            val initialCards = fetchCards(initialRoot)
            val initialFirstCard = initialCards[0]
            val initialSecondCard = initialCards[1]
            val initialSecondHeader = initialRoot.requireByTag("header_second")
            val baselineHeaderOffset = initialSecondHeader.top - initialSecondCard.top

            var firstFailure: String? = null
            fun recordCheck(condition: Boolean, message: () -> String) {
                if (!condition && firstFailure == null) {
                    firstFailure = message()
                }
            }

            fun assertFrameInvariants(phase: String, frame: Int) {
                val root = fetchSnapshot()
                val cards = fetchCards(root)
                val firstCard = cards[0]
                val secondCard = cards[1]
                val secondHeader = root.requireByTag("header_second")
                val themeBounds = root.requireClickableTile("Theme")
                val accentBounds = root.requireClickableTile("Accent")
                val densityBounds = root.requireClickableTile("Display density")
                val quietBounds = root.requireClickableTile("Quiet hours")

                val headerOffset = secondHeader.top - secondCard.top
                recordCheck(abs(headerOffset - baselineHeaderOffset) <= 1.5f) {
                    "$style $phase frame $frame: header offset drifted inside second card " +
                        "(baseline=$baselineHeaderOffset, current=$headerOffset)"
                }
                recordCheck(
                    secondHeader.left >= secondCard.left - 1.5f &&
                        secondHeader.right <= secondCard.right + 1.5f &&
                        secondHeader.top >= secondCard.top - 1.5f &&
                        secondHeader.bottom <= secondCard.bottom + 1.5f,
                ) {
                    "$style $phase frame $frame: second header ($secondHeader) escaped second card ($secondCard)"
                }
                recordCheck(
                    themeBounds.left >= firstCard.left - 1.5f &&
                        themeBounds.right <= firstCard.right + 1.5f &&
                        themeBounds.top >= firstCard.top - 1.5f &&
                        themeBounds.bottom <= firstCard.bottom + 1.5f,
                ) {
                    "$style $phase frame $frame: theme tile ($themeBounds) escaped first card ($firstCard)"
                }
                recordCheck(
                    accentBounds.left >= firstCard.left - 1.5f &&
                        accentBounds.right <= firstCard.right + 1.5f &&
                        accentBounds.top >= firstCard.top - 1.5f &&
                        accentBounds.bottom <= firstCard.bottom + 1.5f,
                ) {
                    "$style $phase frame $frame: accent tile ($accentBounds) escaped first card ($firstCard)"
                }
                recordCheck(
                    densityBounds.left >= firstCard.left - 1.5f &&
                        densityBounds.right <= firstCard.right + 1.5f &&
                        densityBounds.top >= firstCard.top - 1.5f &&
                        densityBounds.bottom <= firstCard.bottom + 1.5f,
                ) {
                    "$style $phase frame $frame: density tile ($densityBounds) escaped first card ($firstCard)"
                }
                recordCheck(
                    quietBounds.left >= secondCard.left - 1.5f &&
                        quietBounds.right <= secondCard.right + 1.5f &&
                        quietBounds.top >= secondCard.top - 1.5f &&
                        quietBounds.bottom <= secondCard.bottom + 1.5f,
                ) {
                    "$style $phase frame $frame: quiet tile ($quietBounds) escaped second card ($secondCard)"
                }
            }

            mainClock.autoAdvance = false
            runOnIdle { state.expand("accent") }
            for (frame in 1..40) {
                mainClock.advanceTimeByFrame()
                assertFrameInvariants("expand", frame)
            }
            mainClock.autoAdvance = true
            waitForIdle()
            firstFailure?.let { throw AssertionError(it) }

            val expandedCards = fetchCards()
            val expandedFirstCard = expandedCards[0]
            val expandedSecondCard = expandedCards[1]
            assertTrue(
                "$style: first card should grow when Accent expands " +
                    "(initial=${initialFirstCard.height}, expanded=${expandedFirstCard.height})",
                expandedFirstCard.height > initialFirstCard.height + 80f,
            )
            assertTrue(
                "$style: second card should shift downward when Accent expands " +
                    "(initial=${initialSecondCard.top}, expanded=${expandedSecondCard.top})",
                expandedSecondCard.top > initialSecondCard.top + 80f,
            )

            mainClock.autoAdvance = false
            runOnIdle { state.collapse("accent") }
            for (frame in 1..40) {
                mainClock.advanceTimeByFrame()
                assertFrameInvariants("collapse", frame)
            }
            mainClock.autoAdvance = true
            waitForIdle()
            firstFailure?.let { throw AssertionError(it) }

            val collapsedSecondCard = fetchCards()[1]
            assertTrue(
                "$style: second card should return near initial top after collapse " +
                    "(initial=${initialSecondCard.top}, collapsed=${collapsedSecondCard.top})",
                abs(collapsedSecondCard.top - initialSecondCard.top) <= 2f,
            )
        }
    }

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun expandingFlowOptionCardKeepsTitleSizeStableAndUnclippedByChevron() {
        val state = FlowOptionsState(initialExpansionMode = FlowOptionsExpansionMode.Single)
        val animationScale = object : MotionDurationScale {
            override val scaleFactor = 1f
        }

        runComposeUiTest(ComposeUiTestConfig(effectContext = animationScale)) {
            setContent {
                MaterialTheme {
                    FlowOptions(
                        modifier = Modifier.width(360.dp),
                        state = state,
                        expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                        autoBringIntoView = false,
                        contentPadding = PaddingValues(16.dp),
                        scrollable = false,
                    ) {
                        section(key = "network", title = "Network rules") {
                            item(key = "proxy") {
                                FlowOptionCard(
                                    title = "Proxy",
                                    valueSummary = "System",
                                    subtitle = "Route outbound requests through a custom HTTP or SOCKS proxy server for all profiles",
                                    icon = Icons.AutoMirrored.Rounded.AltRoute,
                                    isExpanded = isExpanded,
                                    onToggle = ::toggle,
                                    modifier = Modifier.testTag("proxy_card"),
                                ) {
                                    Box(Modifier.fillMaxWidth().height(120.dp))
                                }
                            }
                        }
                    }
                }
            }

            waitForIdle()
            val collapsedCard = onNodeWithTag("proxy_card", useUnmergedTree = true)
                .fetchSemanticsNode().unclippedBoundsInRoot()
            val collapsedTitle = onNodeWithText("Proxy", useUnmergedTree = true)
                .fetchSemanticsNode().unclippedBoundsInRoot()
            val collapsedChevron = onNodeWithContentDescription("Expand Proxy", useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot
            val baselineTitleLeftOffset = collapsedTitle.left - collapsedCard.left
            val baselineTitleTopOffset = collapsedTitle.top - collapsedCard.top
            val baselineChevronCenterYOffset = collapsedChevron.center.y - collapsedCard.top

            var firstFailure: String? = null
            fun recordCheck(condition: Boolean, message: () -> String) {
                if (!condition && firstFailure == null) {
                    firstFailure = message()
                }
            }

            mainClock.autoAdvance = false
            runOnIdle { state.expand("proxy") }
            for (frame in 1..30) {
                mainClock.advanceTimeByFrame()
                val cardBounds = onNodeWithTag("proxy_card", useUnmergedTree = true)
                    .fetchSemanticsNode().unclippedBoundsInRoot()
                val titleBounds = onNodeWithText("Proxy", useUnmergedTree = true)
                    .fetchSemanticsNode().unclippedBoundsInRoot()
                val chevronBounds = onNodeWithContentDescription("Collapse Proxy", useUnmergedTree = true)
                    .fetchSemanticsNode().boundsInRoot

                recordCheck(
                    abs(titleBounds.height - collapsedTitle.height) <= 1f &&
                        abs(titleBounds.width - collapsedTitle.width) <= 1f,
                ) {
                    "Frame $frame: title size changed during expand " +
                        "(collapsed=${collapsedTitle.width}x${collapsedTitle.height}, " +
                        "current=${titleBounds.width}x${titleBounds.height})"
                }
                val currentLeftOffset = titleBounds.left - cardBounds.left
                recordCheck(abs(currentLeftOffset - baselineTitleLeftOffset) <= 1f) {
                    "Frame $frame: title shifted horizontally inside card " +
                        "(baseline=$baselineTitleLeftOffset, current=$currentLeftOffset)"
                }
                val currentTitleTopOffset = titleBounds.top - cardBounds.top
                recordCheck(abs(currentTitleTopOffset - baselineTitleTopOffset) <= 1f) {
                    "Frame $frame: title shifted vertically inside card " +
                        "(baseline=$baselineTitleTopOffset, current=$currentTitleTopOffset)"
                }
                val currentChevronCenterYOffset = chevronBounds.center.y - cardBounds.top
                recordCheck(abs(currentChevronCenterYOffset - baselineChevronCenterYOffset) <= 1f) {
                    "Frame $frame: header icon axis shifted vertically on multi-line expand " +
                        "(baseline=$baselineChevronCenterYOffset, current=$currentChevronCenterYOffset)"
                }
                recordCheck(titleBounds.right <= chevronBounds.left + 0.5f) {
                    "Frame $frame: title ($titleBounds) overlapped or was clipped by chevron ($chevronBounds)"
                }
            }
            mainClock.autoAdvance = true
            waitForIdle()
            firstFailure?.let { throw AssertionError(it) }
        }
    }

    private fun SemanticsNode.unclippedBoundsInRoot(): Rect =
        Rect(positionInRoot, size.toSize())

    private fun awaitCondition(message: String, condition: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + 5_000
        while (SystemClock.uptimeMillis() < deadline) {
            if (condition()) return
            SystemClock.sleep(16)
        }
        assertTrue(message, condition())
    }
}
