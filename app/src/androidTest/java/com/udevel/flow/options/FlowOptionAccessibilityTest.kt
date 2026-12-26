package com.udevel.flow.options

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.Locales
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.udevel.flow.options.lib.FlowOptionActionTile
import com.udevel.flow.options.lib.FlowOptionCard
import com.udevel.flow.options.lib.FlowOptionDrawerPanel
import com.udevel.flow.options.lib.FlowOptionDrawerTriggerTile
import com.udevel.flow.options.lib.FlowOptionSectionHeader
import com.udevel.flow.options.lib.FlowOptionToggleTile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FlowOptionAccessibilityTest {
    @Test
    fun spanishHeadersExposeOneLabelAndLocalizedStateAndAction() = runComposeUiTest {
        val expanded = mutableStateOf(false)
        setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.Locales(LocaleList("es"))) {
                MaterialTheme {
                    Column {
                        FlowOptionCard("Tema", expanded.value, { expanded.value = !expanded.value }) {}
                        FlowOptionToggleTile("Vibración", true, {})
                    }
                }
            }
        }
        fun checkHeader(title: String, state: String, action: String) {
            val header = onNodeWithText(title)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state))
                .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
                .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.HideFromAccessibility))
            assertEquals(action, header.fetchSemanticsNode().config[SemanticsActions.OnClick].label)
        }
        checkHeader("Tema", "Contraído", "Expandir")
        onNodeWithText("Tema").performClick()
        checkHeader("Tema", "Expandido", "Contraer")
        onNodeWithText("Tema").performClick()
        checkHeader("Tema", "Contraído", "Expandir")
        val toggle = onNodeWithText("Vibración")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
        assertEquals(listOf("Vibración"), toggle.fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text })
    }

    @Test
    fun shortSpanishToggleReservesBothLabelsAndExposesOnlyTheActiveState() = runComposeUiTest {
        val checked = mutableStateOf(false)
        setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.Locales(LocaleList("es"))) {
                MaterialTheme {
                    FlowOptionToggleTile("GPS", checked.value, { checked.value = it })
                }
            }
        }
        val toggle = onNodeWithText("GPS")
        val before = toggle.fetchSemanticsNode().size
        onNodeWithText("Desactivado", useUnmergedTree = true).assertIsDisplayed()
        toggle.performClick()
        toggle.assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
        onNodeWithText("Activado", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(before, toggle.fetchSemanticsNode().size)
        assertEquals(listOf("GPS"), toggle.fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text })
    }

    @Test
    fun arabicDrawerUsesLocalizedActionAndCloseLabel() = runComposeUiTest {
        setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.Locales(LocaleList("ar"))) {
                MaterialTheme {
                    Column {
                        FlowOptionDrawerTriggerTile("الصوت", true, {})
                        FlowOptionDrawerPanel("التنبيهات", {}, { null }) {}
                    }
                }
            }
        }
        val trigger = onNodeWithText("الصوت")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "موسّع"))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
        assertEquals("طي", trigger.fetchSemanticsNode().config[SemanticsActions.OnClick].label)
        onNodeWithContentDescription("إغلاق التنبيهات").assertExists()
    }

    @Test
    fun narrowTitlesWrapAtDoubleFontScaleWithoutTruncation() = runComposeUiTest {
        val titles = listOf(
            "Notification preferences", "Application appearance", "Schedule reminders",
            "Nested options", "Automatic updates", "Restore defaults",
        )
        setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(2f)) {
                MaterialTheme {
                    Column(Modifier.width(192.dp).verticalScroll(rememberScrollState())) {
                        FlowOptionSectionHeader(titles[0])
                        FlowOptionCard(titles[1], true, {}) {}
                        FlowOptionDrawerTriggerTile(titles[2], false, {})
                        FlowOptionDrawerPanel(titles[3], {}, { null }) {}
                        FlowOptionToggleTile(titles[4], false, {})
                        FlowOptionActionTile(titles[5], {})
                    }
                }
            }
        }
        titles.forEach { title ->
            val results = mutableListOf<TextLayoutResult>()
            onNodeWithText(title, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
            val layout = results.single()
            assertTrue("Expected wrapping for $title", layout.lineCount > 1)
            assertFalse("Overflow for $title", layout.hasVisualOverflow)
            assertFalse("Ellipsis for $title", layout.isLineEllipsized(layout.lineCount - 1))
        }
    }
}
