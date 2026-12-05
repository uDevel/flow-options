package com.udevel.flow.options.lib

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.computedStateOf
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
 * Controls how expanded items are laid out relative to neighboring tiles in a flow section.
 */
enum class FlowOptionsExpansionStyle {
    /**
     * Model A: The tapped item itself widens to full width on its own row, reflowing neighboring
     * items around it in strict declaration order.
     */
    InOrderReflow,

    /**
     * Model C: The tapped tile remains anchored in its original row (zero horizontal reflow),
     * while a full-width detail drawer opens directly beneath that row pointing to the tile.
     */
    RowPreservingDrawer,
}

/**
 * State holder managing expansion state for a [FlowOptions] layout.
 */
@Stable
class FlowOptionsState(
    initialExpandedKeys: Set<Any> = emptySet(),
    initialExpansionMode: FlowOptionsExpansionMode = FlowOptionsExpansionMode.Single,
) {
    private var _expansionModeRaw: FlowOptionsExpansionMode = initialExpansionMode
    private var _expansionMode by mutableStateOf(initialExpansionMode)
    var expansionMode: FlowOptionsExpansionMode
        get() = _expansionMode
        set(value) {
            if (_expansionModeRaw == value) return
            _expansionModeRaw = value
            _expansionMode = value
            val currentKeys = _expandedKeys
            if (value == FlowOptionsExpansionMode.Single && currentKeys.size > 1) {
                _expandedKeys = setOf(currentKeys.last())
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

    val hasExpandedItems: Boolean by computedStateOf { _expandedKeys.isNotEmpty() }

    fun isExpanded(key: Any): Boolean = key in _expandedKeys

    fun toggle(key: Any) {
        val currentKeys = _expandedKeys
        if (key in currentKeys) {
            _expandedKeys = currentKeys - key
        } else {
            expand(key)
        }
    }

    fun expand(key: Any) {
        val currentKeys = _expandedKeys
        _expandedKeys = when (_expansionModeRaw) {
            FlowOptionsExpansionMode.Single -> setOf(key)
            FlowOptionsExpansionMode.Multiple -> currentKeys + key
        }
    }

    fun collapse(key: Any) {
        val currentKeys = _expandedKeys
        if (key in currentKeys) {
            _expandedKeys = currentKeys - key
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
    SideEffect {
        state.expansionMode = expansionMode
    }
    return state
}
