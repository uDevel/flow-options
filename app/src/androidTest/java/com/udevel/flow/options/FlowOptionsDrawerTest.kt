package com.udevel.flow.options

import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.udevel.flow.options.lib.FlowOptions
import com.udevel.flow.options.lib.FlowOptionsExpansionMode
import com.udevel.flow.options.lib.FlowOptionsExpansionStyle
import com.udevel.flow.options.lib.FlowOptionsState
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FlowOptionsDrawerTest {
    @Test
    fun rtlCaretFollowsAnchorWhenASiblingChangesWidth() {
        val siblingWidth = mutableIntStateOf(40)
        val drawnCenter = AtomicReference<Float>()
        val panelLeft = AtomicReference<Float>()
        val anchorCenter = AtomicReference<Float>()
        val state = FlowOptionsState(initialExpandedKeys = setOf("anchor"))

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        FlowOptions(
                            modifier = Modifier.width(280.dp),
                            state = state,
                            expansionStyle = FlowOptionsExpansionStyle.RowPreservingDrawer,
                            autoBringIntoView = false,
                            contentPadding = PaddingValues(0.dp),
                            scrollable = false,
                        ) {
                            section(key = "section") {
                                item(key = "sibling") {
                                    Box(
                                        Modifier.layout { measurable, constraints ->
                                            val width = siblingWidth.intValue.dp.roundToPx()
                                            val tile = measurable.measure(
                                                constraints.copy(minWidth = width, maxWidth = width),
                                            )
                                            layout(tile.width, tile.height) { tile.place(0, 0) }
                                        }.height(40.dp),
                                    )
                                }
                                item(
                                    key = "anchor",
                                    drawerContent = { centerInPanel ->
                                        Box(
                                            Modifier.fillMaxWidth().height(40.dp)
                                                .onGloballyPositioned { panelLeft.set(it.positionInRoot().x) }
                                                .graphicsLayer()
                                                .drawBehind { drawnCenter.set(centerInPanel()) },
                                        )
                                    },
                                ) {
                                    Box(
                                        Modifier.width(80.dp).height(40.dp).onGloballyPositioned {
                                            anchorCenter.set(it.positionInRoot().x + it.size.width / 2f)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            fun caretPointsToAnchor(): Boolean {
                val drawn = drawnCenter.get() ?: return false
                val left = panelLeft.get() ?: return false
                val anchor = anchorCenter.get() ?: return false
                return abs(left + drawn - anchor) < 1f
            }

            awaitCondition("The caret should use the anchor's physical RTL position", ::caretPointsToAnchor)
            val initialCenter = checkNotNull(anchorCenter.get())
            scenario.onActivity { siblingWidth.intValue = 80 }
            awaitCondition("The caret should redraw as the sibling pushes the anchor left") {
                val center = anchorCenter.get() ?: return@awaitCondition false
                center < initialCenter - 1f && caretPointsToAnchor()
            }
        }
    }

    @Test
    fun openingSecondDrawerKeepsItsAnchorInView() {
        val viewportTop = AtomicReference<Float>()
        val anchorTop = AtomicReference<Float>()
        val secondPanelTop = AtomicReference<Float>()
        val state = FlowOptionsState(
            initialExpandedKeys = setOf("first"),
            initialExpansionMode = FlowOptionsExpansionMode.Multiple,
        )

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    FlowOptions(
                        modifier = Modifier.width(280.dp).height(180.dp).onGloballyPositioned {
                            viewportTop.set(it.positionInRoot().y)
                        },
                        state = state,
                        expansionStyle = FlowOptionsExpansionStyle.RowPreservingDrawer,
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        section(key = "section") {
                            item(key = "spacer", fullWidth = true) {
                                Box(Modifier.height(212.dp))
                            }
                            item(
                                key = "first",
                                drawerContent = { Box(Modifier.height(220.dp)) },
                            ) {
                                Box(Modifier.width(80.dp).height(56.dp))
                            }
                            item(
                                key = "second",
                                drawerContent = {
                                    Box(Modifier.height(72.dp).onGloballyPositioned {
                                        secondPanelTop.set(it.positionInRoot().y)
                                    })
                                },
                            ) {
                                Box(Modifier.width(80.dp).height(40.dp).onGloballyPositioned {
                                    anchorTop.set(it.positionInRoot().y)
                                })
                            }
                        }
                    }
                }
            }

            awaitCondition("The anchor should initially be below the viewport") {
                val viewport = viewportTop.get() ?: return@awaitCondition false
                val anchor = anchorTop.get() ?: return@awaitCondition false
                anchor > viewport + 100f
            }
            scenario.onActivity { state.expand("second") }
            // The anchor can pass through the viewport before an incorrect scroll comes to rest.
            SystemClock.sleep(1_000)
            awaitCondition("The scroll target should include the anchor above the first drawer") {
                val viewport = viewportTop.get() ?: return@awaitCondition false
                val anchor = anchorTop.get() ?: return@awaitCondition false
                val secondPanel = secondPanelTop.get() ?: return@awaitCondition false
                anchor >= viewport - 1f && anchor < viewport + 100f && secondPanel > anchor + 100f
            }
        }
    }

    @Test
    fun sparseDrawersFollowTileOrderAcrossWrappedAndFullWidthRows() = runComposeUiTest {
        val state = FlowOptionsState(
            initialExpandedKeys = linkedSetOf("after-full", "second", "wrapped", "first"),
            initialExpansionMode = FlowOptionsExpansionMode.Multiple,
        )
        setDrawerContent(state) {
            listOf(
                DrawerTestItem("first", hasDrawer = true),
                DrawerTestItem("plain"),
                DrawerTestItem("second", hasDrawer = true),
                DrawerTestItem("wraps"),
                DrawerTestItem("wrapped", hasDrawer = true),
                DrawerTestItem("full", fullWidth = true),
                DrawerTestItem("after-full", hasDrawer = true),
            )
        }

        assertEquals(bounds("first-tile").top, bounds("second-tile").top, 1f)
        assertBelow("first-tile", "first-drawer")
        assertBelow("first-drawer", "second-drawer")
        assertBelow("second-drawer", "wraps-tile")
        assertEquals(bounds("wraps-tile").top, bounds("wrapped-tile").top, 1f)
        assertBelow("wrapped-tile", "wrapped-drawer")
        assertBelow("wrapped-drawer", "full-tile")
        assertBelow("full-tile", "after-full-tile")
        assertBelow("after-full-tile", "after-full-drawer")
    }

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun keyedDrawersFollowReorderedTilesAndKeepTheirAnchorDuringExit() {
        val animationScale = object : MotionDurationScale {
            override val scaleFactor = 1f
        }

        runComposeUiTest(ComposeUiTestConfig(effectContext = animationScale)) {
            val state = FlowOptionsState(
                initialExpandedKeys = setOf("first", "second"),
                initialExpansionMode = FlowOptionsExpansionMode.Multiple,
            )
            val first = DrawerTestItem("first", hasDrawer = true)
            val second = DrawerTestItem("second", hasDrawer = true)
            val full = DrawerTestItem("full", fullWidth = true)
            val items = mutableStateOf(listOf(first, second, full))
            setDrawerContent(state) { items.value }

            assertBelow("first-drawer", "second-drawer")

            runOnIdle { items.value = listOf(DrawerTestItem("inserted"), second, full, first) }
            assertBelow("second-tile", "second-drawer")
            assertBelow("second-drawer", "full-tile")
            assertBelow("full-tile", "first-tile")
            assertBelow("first-tile", "first-drawer")
            val expandedHeight = bounds("first-drawer").height

            mainClock.autoAdvance = false
            runOnIdle { state.collapse("first") }
            repeat(4) { mainClock.advanceTimeByFrame() }
            val exitingHeight = bounds("first-drawer").height
            assertTrue(
                "The first drawer should be shrinking: $exitingHeight",
                exitingHeight in 1f..<expandedHeight,
            )
            assertBelow("first-tile", "first-drawer")

            mainClock.autoAdvance = true
            onNodeWithTag("first-drawer").assertDoesNotExist()
            assertBelow("second-tile", "second-drawer")
            assertBelow("second-drawer", "full-tile")
        }
    }

    private data class DrawerTestItem(
        val key: String,
        val hasDrawer: Boolean = false,
        val fullWidth: Boolean = false,
    )

    private fun ComposeUiTest.setDrawerContent(state: FlowOptionsState, items: () -> List<DrawerTestItem>) {
        setContent {
            FlowOptions(
                modifier = Modifier.width(280.dp),
                state = state,
                expansionStyle = FlowOptionsExpansionStyle.RowPreservingDrawer,
                contentPadding = PaddingValues(0.dp),
                autoBringIntoView = false,
                scrollable = false,
            ) {
                section(key = "section") {
                    items().forEach { item ->
                        item(
                            key = item.key,
                            fullWidth = item.fullWidth,
                            drawerContent = if (item.hasDrawer) {
                                { Box(Modifier.fillMaxWidth().height(48.dp).testTag("${item.key}-drawer")) }
                            } else {
                                null
                            },
                        ) {
                            Box(Modifier.width(80.dp).height(32.dp).testTag("${item.key}-tile"))
                        }
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.bounds(tag: String): Rect =
        onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun ComposeUiTest.assertBelow(upper: String, lower: String) {
        val upperBottom = bounds(upper).bottom
        val lowerTop = bounds(lower).top
        assertTrue("$lower should be below $upper: $lowerTop < $upperBottom", lowerTop >= upperBottom)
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
