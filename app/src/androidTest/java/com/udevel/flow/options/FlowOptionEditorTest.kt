package com.udevel.flow.options

import androidx.activity.compose.setContent
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.MutableWindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.udevel.flow.options.lib.flowOptionEditor
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalLayoutApi::class)
class FlowOptionEditorTest {
    private val scroll = ScrollState(0)
    private val focus = FocusRequester()
    private val keyboard = MutableWindowInsets()

    @Test
    fun instantInsetJumpRevealsActionsOnAndroidFrameClock() {
        // ActivityScenario leaves Compose on the Android dispatcher instead of the UI test clock.
        val placed = CountDownLatch(1)
        val revealed = CountDownLatch(1)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    Editors()
                    val minimumScroll = with(LocalDensity.current) { 56.dp.roundToPx() } - 2
                    LaunchedEffect(Unit) {
                        snapshotFlow { scroll.viewportSize }.first { it > 0 }
                        placed.countDown()
                        snapshotFlow { scroll.value }.first { it >= minimumScroll }
                        revealed.countDown()
                    }
                }
            }
            assertTrue("Editor was never placed", placed.await(10, TimeUnit.SECONDS))
            scenario.onActivity { assertTrue(focus.requestFocus()) }
            scenario.onActivity {
                assertEquals(0, scroll.value)
                keyboard.insets = WindowInsets(bottom = 80.dp)
                Snapshot.sendApplyNotifications()
            }
            assertTrue("Actions stayed below the resized viewport", revealed.await(5, TimeUnit.SECONDS))
        }
    }

    @Test
    fun instantKeyboardOpenRevealsActionsBelowFocusedField() = runComposeUiTest {
        setContent { Editors() }
        runOnIdle { focus.requestFocus() }
        runOnIdle { assertEquals(0, scroll.value) }
        resizeKeyboard(80.dp)
        assertActionsVisible()
    }

    @Test
    fun growingVisibleKeyboardRevealsActionsWithoutRecomposition() = runComposeUiTest {
        keyboard.insets = WindowInsets(bottom = 16.dp)
        setContent { Editors() }
        runOnIdle { focus.requestFocus() }
        runOnIdle {
            assertEquals(0, scroll.value)
            keyboard.insets = WindowInsets(bottom = 80.dp)
            // Deliver the jump before the next frame, while the old viewport is still placed.
            Snapshot.sendApplyNotifications()
        }
        assertActionsVisible()
    }

    @Test
    fun focusingWithKeyboardAlreadyVisibleRevealsActions() = runComposeUiTest {
        keyboard.insets = WindowInsets(bottom = 80.dp)
        setContent { Editors() }
        runOnIdle { focus.requestFocus() }
        assertActionsVisible()
    }

    @Test
    fun shrinkingAndClosingKeyboardPreservesManualScrollWhileFocused() = runComposeUiTest {
        keyboard.insets = WindowInsets(bottom = 80.dp)
        setContent { Editors() }
        runOnIdle { focus.requestFocus() }
        assertActionsVisible()
        val away = runOnIdle {
            scroll.dispatchRawDelta(with(density) { 140.dp.toPx() })
            scroll.value
        }
        for (height in listOf(64.dp, 32.dp, 0.dp)) {
            resizeKeyboard(height)
            runOnIdle { assertEquals("Keyboard height $height", away, scroll.value) }
        }
    }

    @Test
    fun shrinkingBeforePendingRevealPreservesManualScroll() = runComposeUiTest {
        keyboard.insets = WindowInsets(bottom = 64.dp)
        setContent { Editors() }
        runOnIdle { focus.requestFocus() }
        waitForIdle()
        val away = runOnIdle {
            scroll.dispatchRawDelta(with(density) { 140.dp.toPx() })
            scroll.value
        }
        mainClock.autoAdvance = false
        runOnIdle {
            keyboard.insets = WindowInsets(bottom = 80.dp)
            Snapshot.sendApplyNotifications()
        }
        mainClock.advanceTimeByFrame()
        runOnIdle {
            keyboard.insets = WindowInsets(bottom = 72.dp)
            Snapshot.sendApplyNotifications()
        }
        mainClock.autoAdvance = true
        runOnIdle { assertEquals(away, scroll.value) }
    }

    @Test
    fun sharedModifierRevealsOnlyTheFocusedEditor() = runComposeUiTest {
        keyboard.insets = WindowInsets(bottom = 80.dp)
        setContent { Editors(reuseModifier = true) }
        runOnIdle { focus.requestFocus() }
        assertActionsVisible()
    }

    private fun ComposeUiTest.resizeKeyboard(height: Dp) {
        runOnIdle { keyboard.insets = WindowInsets(bottom = height) }
        waitForIdle()
    }

    private fun ComposeUiTest.assertActionsVisible() {
        waitForIdle()
        onNodeWithTag("actions").assertIsDisplayed()
        runOnIdle {
            val minimumScroll = with(density) { 56.dp.roundToPx() } - 2
            val maximumScroll = with(density) { 80.dp.roundToPx() }
            assertTrue("Editor scrolled to ${scroll.value}", scroll.value in minimumScroll..maximumScroll)
        }
    }

    @Composable
    private fun Editors(reuseModifier: Boolean = false) {
        val editor = Modifier.flowOptionEditor(keyboard)
        Column(Modifier.height(200.dp).windowInsetsPadding(keyboard).verticalScroll(scroll)) {
            Spacer(Modifier.height(80.dp))
            Column(editor) {
                Box(Modifier.size(32.dp).focusRequester(focus).focusable())
                Spacer(Modifier.height(48.dp))
                Box(Modifier.size(16.dp).testTag("actions"))
            }
            Column(if (reuseModifier) editor else Modifier.flowOptionEditor(keyboard)) {
                Box(Modifier.size(96.dp).focusable())
            }
            Spacer(Modifier.height(160.dp))
        }
    }
}
