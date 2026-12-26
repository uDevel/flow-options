package com.udevel.flow.options

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.udevel.flow.options.lib.flowOptionEditor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FlowOptionEditorTest {
    @Test
    fun keyboardRevealsActionsBelowFocusedFieldOnlyForTheActiveEditor() = runComposeUiTest {
        val scroll = ScrollState(0)
        val focus = FocusRequester()
        val keyboard = mutableStateOf(false)
        setContent {
            val insets = WindowInsets(bottom = if (keyboard.value) 80.dp else 0.dp)
            Column(Modifier.height(200.dp).windowInsetsPadding(insets).verticalScroll(scroll)) {
                Spacer(Modifier.height(80.dp))
                Column(Modifier.flowOptionEditor(insets)) {
                    Box(Modifier.size(32.dp).focusRequester(focus).focusable())
                    Spacer(Modifier.height(48.dp))
                    Box(Modifier.size(16.dp).testTag("actions"))
                }
                Column(Modifier.flowOptionEditor(insets)) {
                    Box(Modifier.size(96.dp).focusable())
                }
            }
        }

        runOnIdle { focus.requestFocus() }
        runOnIdle {
            assertEquals(0, scroll.value)
            keyboard.value = true
        }
        waitForIdle()
        onNodeWithTag("actions").assertIsDisplayed()
        runOnIdle { assertTrue(scroll.value in 1 until scroll.maxValue) }
    }
}
