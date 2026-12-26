package com.udevel.flow.options.lib

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.ObserverModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.observeReads
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.relocation.bringIntoView
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Requests the whole editor when the keyboard grows or focus enters with the keyboard visible.
 * Apply to a field and its actions inside a scrolling parent that accounts for the keyboard
 * (for example, via Modifier.imePadding()). Keep the group small enough to fit above the keyboard.
 */
@Composable
fun Modifier.flowOptionEditor(): Modifier = flowOptionEditor(WindowInsets.ime)

/** Uses the same [imeInsets] as the scrolling parent when it supplies custom keyboard insets. */
fun Modifier.flowOptionEditor(imeInsets: WindowInsets): Modifier =
    this.then(FlowOptionEditorElement(imeInsets)).focusGroup()

private data class FlowOptionEditorElement(
    val imeInsets: WindowInsets,
) : ModifierNodeElement<FlowOptionEditorNode>() {
    override fun create() = FlowOptionEditorNode(imeInsets)

    override fun update(node: FlowOptionEditorNode) = node.updateInsets(imeInsets)

    override fun InspectorInfo.inspectableProperties() {
        name = "flowOptionEditor"
        properties["imeInsets"] = imeInsets
    }
}

private class FlowOptionEditorNode(
    private var imeInsets: WindowInsets,
) : Modifier.Node(), FocusEventModifierNode, ObserverModifierNode, CompositionLocalConsumerModifierNode {
    private var focused = false
    private var lastBottom = 0
    private var request: Job? = null

    fun updateInsets(insets: WindowInsets) {
        imeInsets = insets
        if (focused) observeKeyboard()
    }

    override fun onFocusEvent(focusState: FocusState) {
        if (focused == focusState.hasFocus) return
        focused = focusState.hasFocus
        if (focused) observeKeyboard() else reset()
    }

    override fun onObservedReadsChanged() {
        if (focused) observeKeyboard()
    }

    private fun observeKeyboard() {
        var bottom = 0
        observeReads { bottom = imeInsets.getBottom(currentValueOf(LocalDensity)) }
        val previous = lastBottom
        lastBottom = bottom
        if (bottom < previous) {
            request?.cancel()
            request = null
        } else if (bottom > previous) {
            request?.cancel()
            request = coroutineScope.launch {
                // An inset jump can arrive before traversal. Leave a layout pass between frame
                // callbacks so bringIntoView sees the resized scroll viewport.
                withFrameNanos { }
                withFrameNanos { }
                bringIntoView()
            }
        }
    }

    override fun onDetach() = reset()

    private fun reset() {
        focused = false
        lastBottom = 0
        request?.cancel()
        request = null
    }
}
