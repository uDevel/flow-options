package com.udevel.flow.options.lib

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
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
    private var _expansionMode by mutableStateOf(initialExpansionMode)
    var expansionMode: FlowOptionsExpansionMode
        get() = _expansionMode
        set(value) {
            if (_expansionMode == value) return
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
        when (_expansionMode) {
            FlowOptionsExpansionMode.Single -> {
                if (currentKeys.size == 1 && key in currentKeys) return
                _expandedKeys = setOf(key)
            }

            FlowOptionsExpansionMode.Multiple -> {
                if (key in currentKeys) return
                _expandedKeys = currentKeys + key
            }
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

    companion object {
        /**
         * Default [Saver] for [FlowOptionsState]. Persists [expansionMode] and every expanded key
         * that can be stored in the active `SaveableStateRegistry` (such as `String`, primitives,
         * enums, `Parcelable`, or `Serializable`), while safely skipping non-saveable custom keys.
         */
        val Saver: Saver<FlowOptionsState, Any> = listSaver(
            save = { state ->
                buildList {
                    add(state.expansionMode.ordinal)
                    state.expandedKeys.forEach { key ->
                        if (canBeSaved(key)) {
                            add(key)
                        }
                    }
                }
            },
            restore = { saved ->
                val modeOrdinal = (saved.firstOrNull() as? Int)
                    ?.coerceIn(0, FlowOptionsExpansionMode.entries.lastIndex)
                    ?: FlowOptionsExpansionMode.Single.ordinal
                val mode = FlowOptionsExpansionMode.entries[modeOrdinal]
                val restoredKeys: Set<Any> = if (saved.size > 1) {
                    LinkedHashSet<Any>(saved.size - 1).apply {
                        for (i in 1 until saved.size) {
                            add(saved[i])
                        }
                    }
                } else {
                    emptySet()
                }
                FlowOptionsState(
                    initialExpandedKeys = restoredKeys,
                    initialExpansionMode = mode,
                )
            },
        )
    }
}

/**
 * Creates and remembers a [FlowOptionsState] that survives configuration changes (such as folding,
 * unfolding, or screen rotation) and process death via [rememberSaveable].
 *
 * Expanded keys that are compatible with Android's `Bundle` / `SaveableStateRegistry` (e.g.
 * `String`, `Int`, enums, `Parcelable`) are restored automatically.
 */
@Composable
fun rememberFlowOptionsState(
    initialExpandedKeys: Set<Any> = emptySet(),
    expansionMode: FlowOptionsExpansionMode = FlowOptionsExpansionMode.Single,
): FlowOptionsState {
    val state = rememberSaveable(saver = FlowOptionsState.Saver) {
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
