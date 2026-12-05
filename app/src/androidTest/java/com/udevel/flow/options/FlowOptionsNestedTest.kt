package com.udevel.flow.options

import android.os.SystemClock
import android.view.Choreographer
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsOwner
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.udevel.flow.options.lib.FlowOptionCard
import com.udevel.flow.options.lib.FlowOptions
import com.udevel.flow.options.lib.FlowOptionsExpansionMode
import com.udevel.flow.options.lib.FlowOptionsExpansionStyle
import com.udevel.flow.options.lib.FlowOptionsState
import com.udevel.flow.options.sample.FlowOptionsSampleApp
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FlowOptionsNestedTest {

    @Test
    fun nestedFlowOptionsExpandsAndCollapsesInReflowMode() {
        val outerState = FlowOptionsState(
            initialExpandedKeys = setOf("outer"),
            initialExpansionMode = FlowOptionsExpansionMode.Single,
        )
        val innerState = FlowOptionsState(
            initialExpansionMode = FlowOptionsExpansionMode.Single,
        )
        val densityRef = AtomicReference<Density>()
        val outerHeight = AtomicReference<Int>()
        val outerBottomSiblingTop = AtomicReference<Float>()
        val innerContainerWidth = AtomicReference<Int>()
        val innerOptionWidth = AtomicReference<Int>()
        val innerOptionHeight = AtomicReference<Int>()

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    densityRef.set(LocalDensity.current)
                    MaterialTheme {
                        FlowOptions(
                            modifier = Modifier.width(360.dp),
                            state = outerState,
                            expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                            autoBringIntoView = false,
                            contentPadding = PaddingValues(16.dp),
                            scrollable = true,
                        ) {
                            section(key = "advanced", title = "Advanced") {
                                item(key = "outer") {
                                    FlowOptionCard(
                                        title = "Nested options",
                                        isExpanded = isExpanded,
                                        onToggle = ::toggle,
                                        modifier = Modifier.onGloballyPositioned { coords ->
                                            outerHeight.set(coords.size.height)
                                        },
                                    ) {
                                        FlowOptions(
                                            modifier = Modifier.onGloballyPositioned { coords ->
                                                innerContainerWidth.set(coords.size.width)
                                            },
                                            state = innerState,
                                            expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                                            scrollable = false,
                                            contentPadding = PaddingValues(0.dp),
                                        ) {
                                            section(key = "nested_section") {
                                                item(key = "nested_a") {
                                                    FlowOptionCard(
                                                        title = "Proxy",
                                                        valueSummary = "System",
                                                        isExpanded = isExpanded,
                                                        onToggle = ::toggle,
                                                        modifier = Modifier.onGloballyPositioned { coords ->
                                                            innerOptionWidth.set(coords.size.width)
                                                            innerOptionHeight.set(coords.size.height)
                                                        },
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(140.dp),
                                                        )
                                                    }
                                                }
                                                item(key = "nested_b") {
                                                    FlowOptionCard(
                                                        title = "Retries",
                                                        valueSummary = "3x",
                                                        isExpanded = isExpanded,
                                                        onToggle = ::toggle,
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(80.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                item(key = "after") {
                                    Box(
                                        modifier = Modifier
                                            .width(120.dp)
                                            .height(48.dp)
                                            .onGloballyPositioned { coords ->
                                                outerBottomSiblingTop.set(coords.positionInRoot().y)
                                            },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            awaitCondition("Outer card and nested collapsed option should be laid out") {
                val oH = outerHeight.get() ?: return@awaitCondition false
                val cW = innerContainerWidth.get() ?: return@awaitCondition false
                val iW = innerOptionWidth.get() ?: return@awaitCondition false
                oH > 0 && cW > 0 && iW in 1 until cW
            }

            val collapsedOuterHeight = checkNotNull(outerHeight.get())
            val collapsedSiblingTop = checkNotNull(outerBottomSiblingTop.get())
            val collapsedInnerHeight = checkNotNull(innerOptionHeight.get())

            scenario.onActivity { innerState.expand("nested_a") }

            awaitCondition("Expanding nested option should widen it and grow the outer card") {
                val density = densityRef.get() ?: return@awaitCondition false
                val oH = outerHeight.get() ?: return@awaitCondition false
                val sTop = outerBottomSiblingTop.get() ?: return@awaitCondition false
                val cW = innerContainerWidth.get() ?: return@awaitCondition false
                val iW = innerOptionWidth.get() ?: return@awaitCondition false
                val iH = innerOptionHeight.get() ?: return@awaitCondition false
                val minGrowthPx = with(density) { 120.dp.toPx() }
                abs(iW - cW) <= 2 &&
                    iH > collapsedInnerHeight + minGrowthPx &&
                    oH > collapsedOuterHeight + minGrowthPx &&
                    sTop > collapsedSiblingTop + minGrowthPx
            }

            scenario.onActivity { innerState.collapse("nested_a") }

            awaitCondition("Collapsing nested option should restore outer card height and sibling position") {
                val oH = outerHeight.get() ?: return@awaitCondition false
                val sTop = outerBottomSiblingTop.get() ?: return@awaitCondition false
                val cW = innerContainerWidth.get() ?: return@awaitCondition false
                val iW = innerOptionWidth.get() ?: return@awaitCondition false
                iW < cW - 20 &&
                    abs(oH - collapsedOuterHeight) <= 2 &&
                    abs(sTop - collapsedSiblingTop) <= 2f
            }
        }
    }

    @Test
    fun nestedFlowOptionsExpandsAndCollapsesInDrawerMode() {
        val outerState = FlowOptionsState(
            initialExpandedKeys = setOf("outer"),
            initialExpansionMode = FlowOptionsExpansionMode.Single,
        )
        val innerState = FlowOptionsState(
            initialExpansionMode = FlowOptionsExpansionMode.Single,
        )
        val densityRef = AtomicReference<Density>()
        val outerDrawerHeight = AtomicReference<Int>()
        val nestedDrawerHeight = AtomicReference<Int>()

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    densityRef.set(LocalDensity.current)
                    MaterialTheme {
                        FlowOptions(
                            modifier = Modifier.width(360.dp),
                            state = outerState,
                            expansionStyle = FlowOptionsExpansionStyle.RowPreservingDrawer,
                            autoBringIntoView = false,
                            contentPadding = PaddingValues(16.dp),
                            scrollable = true,
                        ) {
                            section(key = "advanced", title = "Advanced") {
                                expandableOption(
                                    key = "outer",
                                    title = "Nested options",
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onGloballyPositioned { coords ->
                                                outerDrawerHeight.set(coords.size.height)
                                            },
                                    ) {
                                        FlowOptions(
                                            state = innerState,
                                            expansionStyle = FlowOptionsExpansionStyle.RowPreservingDrawer,
                                            scrollable = false,
                                            contentPadding = PaddingValues(0.dp),
                                        ) {
                                            section(key = "nested_section") {
                                                expandableOption(
                                                    key = "nested_a",
                                                    title = "Proxy",
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(120.dp)
                                                            .onGloballyPositioned { coords ->
                                                                nestedDrawerHeight.set(coords.size.height)
                                                            },
                                                    )
                                                }
                                                expandableOption(
                                                    key = "nested_b",
                                                    title = "Retries",
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(80.dp),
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
            }

            awaitCondition("Outer drawer should measure nested collapsed tiles") {
                (outerDrawerHeight.get() ?: 0) > 0
            }
            val initialHeight = checkNotNull(outerDrawerHeight.get())

            scenario.onActivity { innerState.expand("nested_a") }

            awaitCondition("Expanding nested drawer should grow the outer drawer content") {
                val density = densityRef.get() ?: return@awaitCondition false
                val currentHeight = outerDrawerHeight.get() ?: return@awaitCondition false
                val nestedHeight = nestedDrawerHeight.get() ?: return@awaitCondition false
                val minGrowthPx = with(density) { 100.dp.toPx() }
                nestedHeight >= with(density) { 118.dp.roundToPx() } &&
                    currentHeight > initialHeight + minGrowthPx
            }

            scenario.onActivity { innerState.collapse("nested_a") }

            awaitCondition("Collapsing nested drawer should restore outer drawer height") {
                val currentHeight = outerDrawerHeight.get() ?: return@awaitCondition false
                abs(currentHeight - initialHeight) <= 2
            }
        }
    }

    @Test
    fun sampleAppRendersNestedFlowOptionsInBothStyles() {
        val styleCount = AtomicInteger(0)
        for (style in FlowOptionsExpansionStyle.entries) {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { activity ->
                    activity.setContent {
                        FlowOptionsSampleApp(
                            initialExpandedKeys = setOf("nested_options"),
                            initialExpansionStyle = style,
                            initialNestedExpandedKeys = setOf("nested_proxy"),
                        )
                    }
                    styleCount.incrementAndGet()
                }
                SystemClock.sleep(300)
            }
        }
        assertTrue(styleCount.get() == FlowOptionsExpansionStyle.entries.size)
    }

    @Test
    fun openingAndClosingNestedSecondItemKeepsSubsectionHeaderStationaryInReflow() {
        val outerState = FlowOptionsState(
            initialExpandedKeys = setOf("nested_options"),
            initialExpansionMode = FlowOptionsExpansionMode.Single,
        )
        val innerState = FlowOptionsState(
            initialExpansionMode = FlowOptionsExpansionMode.Single,
        )
        val outerCardTop = AtomicReference<Float>()
        val subsectionHeaderTop = AtomicReference<Float>()
        val proxyTop = AtomicReference<Float>()
        val retriesTop = AtomicReference<Float>()
        val tracking = AtomicReference(false)
        val baselineHeaderRelY = AtomicReference<Float>()
        val baselineProxyRelY = AtomicReference<Float>()
        val maxHeaderDrift = AtomicReference(0f)
        val maxProxyDrift = AtomicReference(0f)
        val trace = StringBuilder()

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    MaterialTheme {
                        // Place FlowOptions below a non-zero top sibling (like a TopAppBar or
                        // control strip) so the outer verticalScroll coordinator has a non-zero
                        // positionInParent() — this reproduces Compose's nested LookaheadScope
                        // additionalOffset leak if animateMotionFrameOfReference is false.
                        Column(
                            modifier = Modifier.width(390.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                            )
                            FlowOptions(
                                modifier = Modifier.fillMaxWidth(),
                                state = outerState,
                                expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                                autoBringIntoView = false,
                                contentPadding = PaddingValues(16.dp),
                                scrollable = true,
                            ) {
                                section(key = "advanced", title = "Advanced") {
                                    item(key = "nested_options") {
                                        FlowOptionCard(
                                            title = "Nested options",
                                            isExpanded = isExpanded,
                                            onToggle = ::toggle,
                                            modifier = Modifier.onGloballyPositioned { coords ->
                                                outerCardTop.set(coords.positionInRoot().y)
                                            },
                                        ) {
                                            FlowOptions(
                                                state = innerState,
                                                expansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
                                                scrollable = false,
                                                contentPadding = PaddingValues(0.dp),
                                                sectionSpacing = 12.dp,
                                                headerSpacing = 8.dp,
                                            ) {
                                                section(
                                                    key = "nested_network",
                                                    header = {
                                                        Text(
                                                            text = "Network rules",
                                                            modifier = Modifier.onGloballyPositioned { coords ->
                                                                val y = coords.positionInRoot().y
                                                                subsectionHeaderTop.set(y)
                                                                val oTop = outerCardTop.get()
                                                                if (tracking.get() && oTop != null) {
                                                                    val rel = y - oTop
                                                                    val base = baselineHeaderRelY.get() ?: rel
                                                                    val drift = abs(rel - base)
                                                                    maxHeaderDrift.updateAndGet { prev -> maxOf(prev, drift) }
                                                                    if (drift > 0.5f) {
                                                                        trace.append("hdr rel=$rel base=$base drift=$drift; ")
                                                                    }
                                                                }
                                                            },
                                                        )
                                                    },
                                                ) {
                                                    item(key = "nested_proxy") {
                                                        FlowOptionCard(
                                                            title = "Proxy",
                                                            valueSummary = "System",
                                                            isExpanded = isExpanded,
                                                            onToggle = ::toggle,
                                                            modifier = Modifier.onGloballyPositioned { coords ->
                                                                val y = coords.positionInRoot().y
                                                                proxyTop.set(y)
                                                                val oTop = outerCardTop.get()
                                                                if (tracking.get() && oTop != null) {
                                                                    val rel = y - oTop
                                                                    val base = baselineProxyRelY.get() ?: rel
                                                                    val drift = abs(rel - base)
                                                                    maxProxyDrift.updateAndGet { prev -> maxOf(prev, drift) }
                                                                    if (drift > 0.5f) {
                                                                        trace.append("proxy rel=$rel base=$base drift=$drift; ")
                                                                    }
                                                                }
                                                            },
                                                        ) {
                                                            Box(Modifier.fillMaxWidth().height(120.dp))
                                                        }
                                                    }
                                                    item(key = "nested_retries") {
                                                        FlowOptionCard(
                                                            title = "Retries",
                                                            valueSummary = "3x",
                                                            isExpanded = isExpanded,
                                                            onToggle = ::toggle,
                                                            modifier = Modifier.onGloballyPositioned { coords ->
                                                                retriesTop.set(coords.positionInRoot().y)
                                                            },
                                                        ) {
                                                            Box(Modifier.fillMaxWidth().height(120.dp))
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

            awaitCondition("Initial nested layout ready") {
                outerCardTop.get() != null &&
                    subsectionHeaderTop.get() != null &&
                    proxyTop.get() != null &&
                    retriesTop.get() != null
            }
            SystemClock.sleep(200)

            val baseOuter = checkNotNull(outerCardTop.get())
            baselineHeaderRelY.set(checkNotNull(subsectionHeaderTop.get()) - baseOuter)
            baselineProxyRelY.set(checkNotNull(proxyTop.get()) - baseOuter)
            tracking.set(true)

            scenario.onActivity { innerState.expand("nested_retries") }
            awaitCondition("Retries should expand below Proxy") {
                val pTop = proxyTop.get() ?: return@awaitCondition false
                val rTop = retriesTop.get() ?: return@awaitCondition false
                rTop > pTop + 40f
            }
            SystemClock.sleep(300)
            val openHeaderDrift = maxHeaderDrift.get()
            val openProxyDrift = maxProxyDrift.get()

            maxHeaderDrift.set(0f)
            maxProxyDrift.set(0f)
            trace.append(" | CLOSE: ")

            scenario.onActivity { innerState.collapse("nested_retries") }
            awaitCondition("Retries should collapse beside Proxy") {
                val pTop = proxyTop.get() ?: return@awaitCondition false
                val rTop = retriesTop.get() ?: return@awaitCondition false
                abs(rTop - pTop) < 2f
            }
            SystemClock.sleep(300)
            val closeHeaderDrift = maxHeaderDrift.get()
            val closeProxyDrift = maxProxyDrift.get()

            assertTrue(
                "Header/Proxy drifted! openHeader=$openHeaderDrift openProxy=$openProxyDrift " +
                    "closeHeader=$closeHeaderDrift closeProxy=$closeProxyDrift trace=${trace.take(500)}",
                openHeaderDrift < 1f && openProxyDrift < 1f && closeHeaderDrift < 1f && closeProxyDrift < 1f,
            )
        }
    }

    @Test
    fun sampleAppNestedRetriesOpenAndCloseKeepsSubsectionHeaderStationary() {
        for (style in FlowOptionsExpansionStyle.entries) {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { activity ->
                    activity.setContent {
                        FlowOptionsSampleApp(
                            initialExpandedKeys = setOf("nested_options"),
                            initialExpansionStyle = style,
                        )
                    }
                }
                SystemClock.sleep(500)

                fun findComposeView(v: View): View? {
                    if (v.javaClass.name.contains("AndroidComposeView")) return v
                    if (v is ViewGroup) {
                        for (i in 0 until v.childCount) {
                            findComposeView(v.getChildAt(i))?.let { return it }
                        }
                    }
                    return null
                }

                fun getSemanticsNodes(activity: MainActivity): List<SemanticsNode> {
                    val cv = findComposeView(activity.window.decorView) ?: return emptyList()
                    val owner = cv.javaClass.getMethod("getSemanticsOwner").invoke(cv)
                        as SemanticsOwner
                    val out = mutableListOf<SemanticsNode>()
                    fun walk(n: SemanticsNode) {
                        out.add(n)
                        n.children.forEach { walk(it) }
                    }
                    walk(owner.unmergedRootSemanticsNode)
                    return out
                }

                fun nodeText(n: SemanticsNode): String? {
                    val list = n.config.getOrElseNullable(SemanticsProperties.Text) { null }
                    return list?.joinToString(" ") { it.text }
                }

                fun clickNode(activity: MainActivity, target: String): Boolean {
                    val match = getSemanticsNodes(activity).firstOrNull { nodeText(it) == target }
                    var cur = match
                    while (cur != null) {
                        val action = cur.config.getOrElseNullable(SemanticsActions.OnClick) { null }
                        action?.action?.let { return it() }
                        cur = cur.parent
                    }
                    return false
                }

                fun measureHeaderRelY(activity: MainActivity): Float? {
                    var headerTop: Float? = null
                    var outerTitleTop: Float? = null
                    for (node in getSemanticsNodes(activity)) {
                        when (nodeText(node)) {
                            "Network rules" -> if (headerTop == null) headerTop = node.positionInRoot.y
                            "Nested options" -> if (outerTitleTop == null) outerTitleTop = node.positionInRoot.y
                        }
                    }
                    return if (headerTop != null && outerTitleTop != null) {
                        headerTop - outerTitleTop
                    } else {
                        null
                    }
                }

                fun recordTransitionMaxDrift(phaseName: String): Float {
                    val maxDriftRef = AtomicReference(0f)
                    val missingFrame = AtomicInteger(0)
                    val remainingFrames = AtomicInteger(35)

                    scenario.onActivity { activity ->
                        val baseline = checkNotNull(measureHeaderRelY(activity)) {
                            "Subsection and outer headers should exist before $phaseName in $style"
                        }
                        assertTrue("Should click Retries during $phaseName in $style", clickNode(activity, "Retries"))
                        val choreographer = Choreographer.getInstance()
                        choreographer.postFrameCallback(
                            object : Choreographer.FrameCallback {
                                override fun doFrame(frameTimeNanos: Long) {
                                    val current = measureHeaderRelY(activity)
                                    if (current == null) {
                                        missingFrame.compareAndSet(0, 36 - remainingFrames.get())
                                    } else {
                                        val drift = abs(current - baseline)
                                        maxDriftRef.updateAndGet { prev -> maxOf(prev, drift) }
                                    }
                                    if (remainingFrames.decrementAndGet() > 0) {
                                        choreographer.postFrameCallback(this)
                                    }
                                }
                            },
                        )
                    }
                    awaitCondition("Transition frames should complete for $phaseName in $style") {
                        remainingFrames.get() <= 0
                    }
                    assertTrue(
                        "Subsection or outer header missing at frame ${missingFrame.get()} during $phaseName in $style",
                        missingFrame.get() == 0,
                    )
                    return maxDriftRef.get()
                }

                val openDrift = recordTransitionMaxDrift("open")
                SystemClock.sleep(200)
                val closeDrift = recordTransitionMaxDrift("close")

                assertTrue(
                    "Subsection header drifted in $style: openDrift=$openDrift closeDrift=$closeDrift",
                    openDrift < 1f && closeDrift < 1f,
                )
            }
        }
    }

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun drawerTileAndItsOffscreenStateStayLinkedToTheOwningItem() {
        val outerState = FlowOptionsState(initialExpandedKeys = setOf("outer"))
        val innerState = FlowOptionsState(initialExpandedKeys = setOf("inner"))
        val showOptions = mutableStateOf(true)

        runComposeUiTest {
            setContent {
                if (showOptions.value) {
                    MaterialTheme {
                        FlowOptions(
                            state = outerState,
                            expansionStyle = FlowOptionsExpansionStyle.RowPreservingDrawer,
                            scrollable = false,
                        ) {
                            section(key = "root") {
                                item(key = "outer", fullWidth = true, drawerContent = { Text("Drawer") }) {
                                    FlowOptions(state = innerState, scrollable = false) {
                                        section(key = "nested") {
                                            expandableOption(key = "inner", title = "Inner") {
                                                Text("Inner details")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            onNodeWithText("Inner details").assertExists()
            runOnIdle { outerState.collapse("outer") }
            onNodeWithText("Inner details").assertDoesNotExist()

            runOnIdle {
                outerState.expand("outer")
                innerState.expand("inner")
                showOptions.value = false
            }
            onNodeWithText("Inner").assertDoesNotExist()
            runOnIdle {
                outerState.collapseAll()
                assertTrue("Hoisted child should collapse while offscreen", !innerState.hasExpandedItems)
                showOptions.value = true
            }
            onNodeWithText("Inner").assertExists()
            onNodeWithText("Inner details").assertDoesNotExist()
        }
    }

    @Test
    fun collapsingParentCollapsesNestedChildrenInBothStyles() {
        for (style in FlowOptionsExpansionStyle.entries) {
            val outerState = FlowOptionsState(
                initialExpandedKeys = setOf("outer"),
                initialExpansionMode = FlowOptionsExpansionMode.Single,
            )
            val innerState = FlowOptionsState(
                initialExpansionMode = FlowOptionsExpansionMode.Single,
            )
            val grandchildState = FlowOptionsState(
                initialExpansionMode = FlowOptionsExpansionMode.Single,
            )
            val grandchildVisible = AtomicReference(false)

            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { activity ->
                    activity.setContent {
                        MaterialTheme {
                            FlowOptions(
                                modifier = Modifier.width(360.dp),
                                state = outerState,
                                expansionStyle = style,
                                autoBringIntoView = false,
                                scrollable = true,
                            ) {
                                section(key = "root", title = "Root") {
                                    expandableOption(key = "outer", title = "Outer") {
                                        FlowOptions(
                                            state = innerState,
                                            expansionStyle = style,
                                            scrollable = false,
                                            contentPadding = PaddingValues(0.dp),
                                        ) {
                                            section(key = "nested") {
                                                expandableOption(key = "inner", title = "Inner") {
                                                    FlowOptions(
                                                        state = grandchildState,
                                                        expansionStyle = style,
                                                        scrollable = false,
                                                        contentPadding = PaddingValues(0.dp),
                                                    ) {
                                                        section(key = "deep") {
                                                            expandableOption(key = "grandchild", title = "Grandchild") {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .height(40.dp)
                                                                        .onGloballyPositioned {
                                                                            grandchildVisible.set(true)
                                                                        },
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    expandableOption(key = "sibling", title = "Sibling") {
                                        Box(Modifier.fillMaxWidth().height(40.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Expand inner and grandchild sequentially so each level composes and registers.
                SystemClock.sleep(200)
                scenario.onActivity { innerState.expand("inner") }
                SystemClock.sleep(200)
                scenario.onActivity { grandchildState.expand("grandchild") }
                awaitCondition("Grandchild should be expanded in $style") {
                    grandchildVisible.get() &&
                        innerState.isExpanded("inner") &&
                        grandchildState.isExpanded("grandchild")
                }

                // Direct collapse of parent collapses both child and grandchild.
                scenario.onActivity { outerState.collapse("outer") }
                assertTrue("Inner should collapse when outer collapses in $style", !innerState.hasExpandedItems)
                assertTrue("Grandchild should collapse when outer collapses in $style", !grandchildState.hasExpandedItems)

                // Re-expand outer, expand inner, then expand outer sibling in Single mode.
                SystemClock.sleep(250)
                scenario.onActivity { outerState.expand("outer") }
                SystemClock.sleep(200)
                scenario.onActivity { innerState.expand("inner") }
                awaitCondition("Inner should expand again in $style") {
                    innerState.isExpanded("inner")
                }
                scenario.onActivity { outerState.expand("sibling") }
                assertTrue(
                    "Inner should collapse when outer collapses via sibling expand in $style",
                    !innerState.hasExpandedItems,
                )
            }
        }
    }

    @Test
    fun switchingExpansionStylePreservesNestedExpandedState() {
        val outerState = FlowOptionsState(
            initialExpandedKeys = setOf("outer"),
            initialExpansionMode = FlowOptionsExpansionMode.Single,
        )
        val innerState = FlowOptionsState(
            initialExpandedKeys = setOf("inner"),
            initialExpansionMode = FlowOptionsExpansionMode.Single,
        )
        val styleState = mutableStateOf(FlowOptionsExpansionStyle.InOrderReflow)

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    MaterialTheme {
                        FlowOptions(
                            modifier = Modifier.width(360.dp),
                            state = outerState,
                            expansionStyle = styleState.value,
                            autoBringIntoView = false,
                            scrollable = true,
                        ) {
                            section(key = "root", title = "Root") {
                                expandableOption(key = "outer", title = "Outer") {
                                    FlowOptions(
                                        state = innerState,
                                        expansionStyle = styleState.value,
                                        scrollable = false,
                                        contentPadding = PaddingValues(0.dp),
                                    ) {
                                        section(key = "nested") {
                                            expandableOption(key = "inner", title = "Inner") {
                                                Box(Modifier.fillMaxWidth().height(40.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SystemClock.sleep(250)
            scenario.onActivity { styleState.value = FlowOptionsExpansionStyle.RowPreservingDrawer }
            SystemClock.sleep(250)

            assertTrue("Switching style should preserve inner expanded state", innerState.isExpanded("inner"))

            // And after switching styles, collapsing outer should still collapse inner.
            scenario.onActivity { outerState.collapse("outer") }
            assertTrue("Collapsing outer after style switch should collapse inner", !innerState.hasExpandedItems)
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
