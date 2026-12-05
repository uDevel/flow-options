package com.udevel.flow.options

import android.os.SystemClock
import android.view.Choreographer
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AltRoute
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsOwner
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.udevel.flow.options.lib.FlowOptionCard
import com.udevel.flow.options.lib.FlowOptions
import com.udevel.flow.options.lib.FlowOptionsExpansionMode
import com.udevel.flow.options.lib.FlowOptionsExpansionStyle
import com.udevel.flow.options.lib.FlowOptionsState
import java.util.concurrent.atomic.AtomicInteger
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
    fun expandingFlowOptionCardRevealsExpandedItemsDuringOpeningWithoutExtraWrapping() {
        val state = FlowOptionsState(initialExpansionMode = FlowOptionsExpansionMode.Single)
        val subtitleText = "Route outbound requests through a proxy"
        val maxSubtitleHeight = AtomicInteger(0)
        val settledSubtitleHeight = AtomicInteger(0)
        val cardWidthPx = AtomicInteger(0)
        val seenDirectWhileMidOpening = AtomicReference(false)
        val remainingFrames = AtomicInteger(35)

        fun findComposeView(v: View): View? {
            if (v.javaClass.name.contains("AndroidComposeView")) return v
            if (v is ViewGroup) {
                for (i in 0 until v.childCount) {
                    findComposeView(v.getChildAt(i))?.let { return it }
                }
            }
            return null
        }

        fun findSemanticsNode(activity: MainActivity, targetText: String): SemanticsNode? {
            val cv = findComposeView(activity.window.decorView) ?: return null
            val owner = cv.javaClass.getMethod("getSemanticsOwner").invoke(cv) as SemanticsOwner
            fun find(node: SemanticsNode): SemanticsNode? {
                val text = node.config
                    .getOrElseNullable(SemanticsProperties.Text) { null }
                    ?.joinToString(" ") { it.text }
                if (text == targetText) return node
                for (child in node.children) {
                    find(child)?.let { return it }
                }
                return null
            }
            return find(owner.unmergedRootSemanticsNode)
        }

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    MaterialTheme {
                        FlowOptions(
                            modifier = Modifier.width(390.dp),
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
                                        subtitle = subtitleText,
                                        icon = Icons.AutoMirrored.Rounded.AltRoute,
                                        isExpanded = isExpanded,
                                        onToggle = ::toggle,
                                        modifier = Modifier.onGloballyPositioned { coords ->
                                            cardWidthPx.set(coords.size.width)
                                        },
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
            }

            awaitCondition("Collapsed Proxy card should be laid out") {
                cardWidthPx.get() > 0
            }
            val collapsedWidth = cardWidthPx.get()
            SystemClock.sleep(200)

            scenario.onActivity { activity ->
                state.expand("proxy")
                val choreographer = Choreographer.getInstance()
                choreographer.postFrameCallback(
                    object : Choreographer.FrameCallback {
                        override fun doFrame(frameTimeNanos: Long) {
                            findSemanticsNode(activity, subtitleText)?.let { node ->
                                maxSubtitleHeight.updateAndGet { prev -> maxOf(prev, node.size.height) }
                            }
                            val directNode = findSemanticsNode(activity, "Direct")
                            val currentWidth = cardWidthPx.get()
                            if (directNode != null &&
                                directNode.boundsInRoot.height > 10f &&
                                currentWidth > collapsedWidth &&
                                currentWidth < (collapsedWidth * 2.5f)
                            ) {
                                seenDirectWhileMidOpening.set(true)
                            }
                            if (remainingFrames.decrementAndGet() > 0) {
                                choreographer.postFrameCallback(this)
                            }
                        }
                    },
                )
            }

            awaitCondition("Expansion animation frames should finish") {
                remainingFrames.get() <= 0
            }
            SystemClock.sleep(200)
            scenario.onActivity { activity ->
                settledSubtitleHeight.set(findSemanticsNode(activity, subtitleText)?.size?.height ?: 0)
            }

            val settled = settledSubtitleHeight.get()
            val peak = maxSubtitleHeight.get()
            assertTrue("Settled subtitle height should be positive, was $settled", settled > 0)
            assertTrue(
                "Subtitle temporarily wrapped taller during expansion (peak=${peak}px, settled=${settled}px)",
                peak <= settled + 1,
            )
            assertTrue(
                "Expanded content ('Direct') should be revealed during opening, not only after fully open",
                seenDirectWhileMidOpening.get(),
            )
        }
    }

    private fun awaitCondition(message: String, condition: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + 5_000
        while (SystemClock.uptimeMillis() < deadline) {
            if (condition()) return
            SystemClock.sleep(16)
        }
        assertTrue(message, condition())
    }
}
