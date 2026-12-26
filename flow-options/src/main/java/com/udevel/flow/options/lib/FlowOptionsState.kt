package com.udevel.flow.options.lib

import android.os.Parcel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import java.lang.ref.WeakReference
import java.util.WeakHashMap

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
     * Model A: The tapped item itself expands, reflowing neighboring items in declaration order.
     * By default the expanded item occupies its own full-width row.
     */
    InOrderReflow,

    /**
     * Model C: The tapped tile remains anchored in its original row (zero horizontal reflow),
     * while a detail drawer opens directly beneath that row pointing to the tile.
     */
    RowPreservingDrawer,
}

/** Controls the width of an expanded option. */
@Immutable
sealed interface FlowOptionExpandedWidth {
    /** Occupies the full available width. */
    data object FullWidth : FlowOptionExpandedWidth

    /**
     * Wraps content up to [maxWidth] and the available width. [Dp.Infinity] uses the available
     * width as the only limit. Content that fills its available width can reach that limit.
     */
    @Immutable
    data class MaxWidth(val maxWidth: Dp) : FlowOptionExpandedWidth {
        init {
            require(maxWidth.isSpecified && maxWidth >= 0.dp) {
                "maxWidth must be specified and non-negative"
            }
        }
    }

    /**
     * Wraps content between [minWidth] and [maxWidth], limited by the container.
     * Reflow uses the remaining row space if it can fit [minWidth], otherwise starts a new row.
     * Drawers and standalone panels use the same bounds against the whole container.
     */
    @Immutable
    data class Adaptive(val minWidth: Dp, val maxWidth: Dp = Dp.Infinity) : FlowOptionExpandedWidth {
        init {
            require(minWidth.isSpecified && minWidth > 0.dp && minWidth < Dp.Infinity) {
                "minWidth must be positive and finite"
            }
            require(maxWidth.isSpecified && maxWidth >= minWidth) {
                "maxWidth must be at least minWidth"
            }
        }
    }
}

/**
 * Controls how sections are visually separated inside [FlowOptions].
 */
enum class FlowOptionsSectionStyle {
    /** Sections are separated only by vertical whitespace (`sectionSpacing`). */
    None,

    /** Sections are separated by an animated hairline divider. */
    Divider,

    /** Each section is enclosed in a rounded Material 3 container card. */
    Card,
}

/**
 * State holder managing expansion state for a [FlowOptions] layout.
 *
 * Expansion is keyed by item key across all sections. Use separate instances for containers
 * that should expand independently.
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
                updateExpandedKeys(setOf(currentKeys.last()))
            }
        }

    private var _expandedKeys by mutableStateOf(
        if (initialExpansionMode == FlowOptionsExpansionMode.Single && initialExpandedKeys.size > 1) {
            setOf(initialExpandedKeys.last())
        } else {
            initialExpandedKeys
        }
    )

    private class ParentLink(parent: FlowOptionsState, val key: Any) {
        val parent = WeakReference(parent)
        var compositionCount = 0
    }

    private val parentLinks = mutableListOf<ParentLink>()
    private val childLinks = WeakHashMap<FlowOptionsState, MutableList<ParentLink>>()

    val expandedKeys: Set<Any>
        get() = _expandedKeys

    val hasExpandedItems: Boolean by computedStateOf { _expandedKeys.isNotEmpty() }

    fun isExpanded(key: Any): Boolean = key in _expandedKeys

    fun toggle(key: Any) {
        val currentKeys = _expandedKeys
        if (key in currentKeys) {
            updateExpandedKeys(currentKeys - key)
        } else {
            expand(key)
        }
    }

    fun expand(key: Any) {
        val currentKeys = _expandedKeys
        when (_expansionMode) {
            FlowOptionsExpansionMode.Single -> {
                if (currentKeys.size == 1 && key in currentKeys) return
                updateExpandedKeys(setOf(key))
            }

            FlowOptionsExpansionMode.Multiple -> {
                if (key in currentKeys) return
                updateExpandedKeys(currentKeys + key)
            }
        }
    }

    fun collapse(key: Any) {
        val currentKeys = _expandedKeys
        if (key in currentKeys) {
            updateExpandedKeys(currentKeys - key)
        }
    }

    fun collapseAll() {
        if (_expandedKeys.isNotEmpty()) {
            updateExpandedKeys(emptySet())
        }
    }

    internal fun registerChildState(parentKey: Any, childState: FlowOptionsState) {
        if (childState === this) return
        childState.removeInactiveParentLinks(this, parentKey)
        val links = childLinks.getOrPut(childState) { mutableListOf() }
        val link = links.firstOrNull { it.key == parentKey } ?: ParentLink(this, parentKey).also {
            links.add(it)
            childState.parentLinks.add(it)
        }
        link.compositionCount++
    }

    internal fun unregisterChildState(parentKey: Any, childState: FlowOptionsState) {
        val link = childLinks[childState]?.firstOrNull { it.key == parentKey } ?: return
        // Hoisted state can survive disposal when an item goes offscreen. Keep its weak link
        // so a collapse still reaches it, and discard the link if the state gains a new owner.
        if (link.compositionCount > 0) {
            link.compositionCount--
        }
        if (link.compositionCount == 0 && childState.parentLinks.any { it.compositionCount > 0 }) {
            childState.removeInactiveParentLinks()
        }
    }

    internal fun removeInactiveParentLinks(
        currentParent: FlowOptionsState? = null,
        currentKey: Any? = null,
    ) {
        parentLinks.removeAll { link ->
            val parent = link.parent.get()
            when {
                parent == null -> true
                link.compositionCount > 0 -> false
                parent === currentParent && link.key == currentKey -> false
                else -> {
                    val links = parent.childLinks[this]
                    links?.remove(link)
                    if (links.isNullOrEmpty()) parent.childLinks.remove(this)
                    true
                }
            }
        }
    }

    private fun updateExpandedKeys(newKeys: Set<Any>) {
        val previousKeys = _expandedKeys
        if (previousKeys == newKeys) return
        _expandedKeys = newKeys
        if (childLinks.isEmpty()) return
        val collapsedKeys = previousKeys - newKeys
        if (collapsedKeys.isEmpty()) return
        val childrenToCollapse = childLinks.entries.mapNotNull { (child, links) ->
            if (links.any { it.key in collapsedKeys }) child else null
        }
        childrenToCollapse.forEach { it.collapseAll() }
    }

    companion object {
        /**
         * Default [Saver] for [FlowOptionsState]. Persists [expansionMode] and every expanded key
         * that is accepted by the active `SaveableStateRegistry` and can be written to an Android
         * parcel. Keys should compare equal to their restored copies.
         */
        val Saver: Saver<FlowOptionsState, Any> = listSaver(
            save = { state ->
                buildList {
                    add(state.expansionMode.ordinal)
                    state.expandedKeys.forEach { key ->
                        if (canBeSaved(key) && canWriteKeyToParcel(key)) {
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

private fun canWriteKeyToParcel(key: Any): Boolean {
    // Scalar keys are safe after the registry check. Containers and custom classes can pass it
    // even when a nested value cannot be serialized.
    when (key) {
        is String, is Boolean, is Byte, is Short, is Int, is Long,
        is Float, is Double, is Char, is Enum<*> -> return true
    }
    val parcel = Parcel.obtain()
    return try {
        parcel.writeValue(key)
        !parcel.hasFileDescriptors()
    } catch (_: RuntimeException) {
        false
    } finally {
        parcel.recycle()
    }
}

/**
 * Creates and remembers a [FlowOptionsState] that survives configuration changes (such as folding,
 * unfolding, or screen rotation) and process death via [rememberSaveable].
 *
 * Expanded keys supported by [FlowOptionsState.Saver] are restored automatically.
 *
 * @param expansionMode The caller-controlled mode, applied even when restoring. When `null`, the
 *   state starts in [FlowOptionsExpansionMode.Single] on first use and retains its own mode across
 *   recreation. Set [FlowOptionsState.expansionMode] to change that mode directly.
 */
@Composable
fun rememberFlowOptionsState(
    initialExpandedKeys: Set<Any> = emptySet(),
    expansionMode: FlowOptionsExpansionMode? = null,
): FlowOptionsState {
    val state = rememberSaveable(saver = FlowOptionsState.Saver) {
        FlowOptionsState(
            initialExpandedKeys = initialExpandedKeys,
            initialExpansionMode = expansionMode ?: FlowOptionsExpansionMode.Single,
        )
    }
    if (expansionMode != null) {
        SideEffect { state.expansionMode = expansionMode }
    }
    return state
}
