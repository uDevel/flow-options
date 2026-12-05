package com.udevel.flow.options.lib

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.snapshots.Snapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FlowOptionsStateTest {

    @Test
    fun discardedSnapshot_keepsSingleExpansionMode() {
        val state = FlowOptionsState(initialExpandedKeys = setOf("theme"))
        val snapshot = Snapshot.takeMutableSnapshot()
        try {
            snapshot.enter { state.expansionMode = FlowOptionsExpansionMode.Multiple }
        } finally {
            snapshot.dispose()
        }

        state.expand("accent")

        assertEquals(FlowOptionsExpansionMode.Single, state.expansionMode)
        assertEquals(setOf<Any>("accent"), state.expandedKeys)
    }

    @Test
    fun singleMode_expandingSecondItemCollapsesFirst() {
        val state = FlowOptionsState(initialExpansionMode = FlowOptionsExpansionMode.Single)

        state.toggle("theme")
        assertTrue(state.isExpanded("theme"))
        assertEquals(setOf<Any>("theme"), state.expandedKeys)

        state.toggle("accent")
        assertFalse(state.isExpanded("theme"))
        assertTrue(state.isExpanded("accent"))
        assertEquals(setOf<Any>("accent"), state.expandedKeys)

        state.toggle("accent")
        assertFalse(state.hasExpandedItems)
    }

    @Test
    fun multipleMode_keepsMultipleItemsExpandedAndTrimsOnModeSwitch() {
        val state = FlowOptionsState(initialExpansionMode = FlowOptionsExpansionMode.Multiple)

        state.expand("theme")
        state.expand("accent")
        assertEquals(setOf<Any>("theme", "accent"), state.expandedKeys)

        state.expansionMode = FlowOptionsExpansionMode.Single
        assertEquals(setOf<Any>("accent"), state.expandedKeys)
    }

    @Test
    fun expand_alreadyExpandedKey_isIdempotent() {
        val singleState = FlowOptionsState(initialExpansionMode = FlowOptionsExpansionMode.Single)
        singleState.expand("theme")
        val singleKeysBefore = singleState.expandedKeys
        singleState.expand("theme")
        assertTrue(singleKeysBefore === singleState.expandedKeys)

        val multiState = FlowOptionsState(initialExpansionMode = FlowOptionsExpansionMode.Multiple)
        multiState.expand("theme")
        multiState.expand("accent")
        val multiKeysBefore = multiState.expandedKeys
        multiState.expand("theme")
        assertTrue(multiKeysBefore === multiState.expandedKeys)
    }

    @Test
    fun saver_roundTripsModeAndOrderedExpandedKeys() {
        val original = FlowOptionsState(initialExpansionMode = FlowOptionsExpansionMode.Multiple)
        original.expand("theme")
        original.expand("accent")
        original.expand(42)

        val scope = SaverScope { true }
        val saved = with(FlowOptionsState.Saver) { scope.save(original) }
        assertNotNull(saved)

        val restored = FlowOptionsState.Saver.restore(saved!!)
        assertNotNull(restored)
        assertEquals(FlowOptionsExpansionMode.Multiple, restored!!.expansionMode)
        assertEquals(listOf<Any>("theme", "accent", 42), restored.expandedKeys.toList())

        // Switching to Single keeps the last key in insertion order
        restored.expansionMode = FlowOptionsExpansionMode.Single
        assertEquals(setOf<Any>(42), restored.expandedKeys)
    }

    @Test
    fun saver_skipsNonSaveableKeysWithoutThrowing() {
        class CustomNonSaveableKey

        val original = FlowOptionsState(initialExpansionMode = FlowOptionsExpansionMode.Multiple)
        original.expand("theme")
        original.expand(CustomNonSaveableKey())
        original.expand("sync")

        val scope = SaverScope { it !is CustomNonSaveableKey }
        val saved = with(FlowOptionsState.Saver) { scope.save(original) }
        assertNotNull(saved)

        val restored = FlowOptionsState.Saver.restore(saved!!)
        assertNotNull(restored)
        assertEquals(setOf<Any>("theme", "sync"), restored!!.expandedKeys)
    }

    @Test
    fun saver_restoresEmptyExpandedKeys() {
        val original = FlowOptionsState(initialExpansionMode = FlowOptionsExpansionMode.Single)

        val scope = SaverScope { true }
        val saved = with(FlowOptionsState.Saver) { scope.save(original) }
        val restored = FlowOptionsState.Saver.restore(saved!!)

        assertNotNull(restored)
        assertEquals(FlowOptionsExpansionMode.Single, restored!!.expansionMode)
        assertFalse(restored.hasExpandedItems)
    }
}
