package com.udevel.flow.options

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasParent
import androidx.compose.ui.test.hasText
import androidx.test.platform.app.InstrumentationRegistry
import com.udevel.flow.options.lib.R as FlowR

internal fun optionStateMatcher(expanded: Boolean): SemanticsMatcher {
    val id = if (expanded) FlowR.string.flow_options_expanded else FlowR.string.flow_options_collapsed
    val description = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
    return SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, description)
}

internal fun drawerCloseLabel(title: String): String =
    InstrumentationRegistry.getInstrumentation().targetContext.getString(FlowR.string.flow_options_close, title)

internal fun ComposeUiTest.onOptionChevron(title: String) = onNode(
    SemanticsMatcher.keyIsDefined(SemanticsProperties.HideFromAccessibility) and
        hasParent(hasAnyDescendant(hasText(title))),
    useUnmergedTree = true,
)
