package com.udevel.flow.options.lib

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * Controls how many option items may be expanded at the same time.
 */
enum class FlowOptionsExpansionMode {
    /** Only one item can be expanded at a time (accordion behavior). */
    Single,

    /** Multiple items can remain expanded simultaneously. */
    Multiple,
}

/**
 * State holder managing expansion state for a [FlowOptions] layout.
 */
@Stable
class FlowOptionsState(
    initialExpandedKeys: Set<Any> = emptySet(),
    initialExpansionMode: FlowOptionsExpansionMode = FlowOptionsExpansionMode.Single,
) {
    private var _expansionMode by mutableStateOf(initialExpansionMode)
    var expansionMode: FlowOptionsExpansionMode
        get() = _expansionMode
        set(value) {
            _expansionMode = value
            if (value == FlowOptionsExpansionMode.Single && _expandedKeys.size > 1) {
                _expandedKeys = setOf(_expandedKeys.last())
            }
        }

    private var _expandedKeys by mutableStateOf(
        if (initialExpansionMode == FlowOptionsExpansionMode.Single && initialExpandedKeys.size > 1) {
            setOf(initialExpandedKeys.last())
        } else {
            initialExpandedKeys
        }
    )

    val expandedKeys: Set<Any>
        get() = _expandedKeys

    val hasExpandedItems: Boolean
        get() = _expandedKeys.isNotEmpty()

    fun isExpanded(key: Any): Boolean = key in _expandedKeys

    fun toggle(key: Any) {
        if (isExpanded(key)) {
            collapse(key)
        } else {
            expand(key)
        }
    }

    fun expand(key: Any) {
        _expandedKeys = when (_expansionMode) {
            FlowOptionsExpansionMode.Single -> setOf(key)
            FlowOptionsExpansionMode.Multiple -> _expandedKeys + key
        }
    }

    fun collapse(key: Any) {
        if (key in _expandedKeys) {
            _expandedKeys = _expandedKeys - key
        }
    }

    fun collapseAll() {
        if (_expandedKeys.isNotEmpty()) {
            _expandedKeys = emptySet()
        }
    }
}

@Composable
fun rememberFlowOptionsState(
    initialExpandedKeys: Set<Any> = emptySet(),
    expansionMode: FlowOptionsExpansionMode = FlowOptionsExpansionMode.Single,
): FlowOptionsState {
    val state = remember {
        FlowOptionsState(
            initialExpandedKeys = initialExpandedKeys,
            initialExpansionMode = expansionMode,
        )
    }
    if (state.expansionMode != expansionMode) {
        state.expansionMode = expansionMode
    }
    return state
}
