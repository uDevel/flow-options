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

    @Test
    fun collapsingParentKey_collapsesRegisteredChildrenRecursively() {
        val grandparent = FlowOptionsState(
            initialExpandedKeys = setOf("gp", "gp_sibling"),
            initialExpansionMode = FlowOptionsExpansionMode.Multiple,
        )
        val parent = FlowOptionsState(initialExpandedKeys = setOf("p"))
        val child = FlowOptionsState(initialExpandedKeys = setOf("c"))

        grandparent.registerChildState("gp", parent)
        parent.registerChildState("p", child)

        // Collapsing an unrelated sibling key leaves registered children untouched.
        grandparent.collapse("gp_sibling")
        assertTrue(parent.isExpanded("p"))
        assertTrue(child.isExpanded("c"))

        // Collapsing the parent key cascades recursively to descendants.
        grandparent.collapse("gp")
        assertFalse(parent.hasExpandedItems)
        assertFalse(child.hasExpandedItems)

        // Single-mode sibling expansion collapses the previously expanded parent's children.
        grandparent.expansionMode = FlowOptionsExpansionMode.Single
        grandparent.expand("gp")
        parent.expand("p")
        child.expand("c")
        grandparent.expand("gp_other")
        assertFalse(parent.hasExpandedItems)
        assertFalse(child.hasExpandedItems)

        // Switching from Multiple to Single collapses children of evicted parent keys.
        grandparent.expansionMode = FlowOptionsExpansionMode.Multiple
        grandparent.expand("gp")
        parent.expand("p")
        grandparent.expand("gp_keep")
        grandparent.expansionMode = FlowOptionsExpansionMode.Single
        assertEquals(setOf<Any>("gp_keep"), grandparent.expandedKeys)
        assertFalse(parent.hasExpandedItems)

        // Moving a detached state to a different owner retires its previous association.
        grandparent.expand("gp")
        parent.expand("p")
        grandparent.unregisterChildState("gp", parent)
        val newOwner = FlowOptionsState(initialExpandedKeys = setOf("new"))
        newOwner.registerChildState("new", parent)
        grandparent.collapseAll()
        assertTrue(parent.isExpanded("p"))
        newOwner.collapseAll()
        assertFalse(parent.hasExpandedItems)
    }

    @Test
    fun discardedSnapshot_revertsCascadedChildCollapse() {
        val parent = FlowOptionsState(initialExpandedKeys = setOf("outer"))
        val child = FlowOptionsState(initialExpandedKeys = setOf("inner"))
        parent.registerChildState("outer", child)
        parent.unregisterChildState("outer", child)

        val snapshot = Snapshot.takeMutableSnapshot()
        try {
            snapshot.enter { parent.collapse("outer") }
        } finally {
            snapshot.dispose()
        }

        assertTrue(parent.isExpanded("outer"))
        assertTrue(child.isExpanded("inner"))

        parent.collapse("outer")
        assertFalse(child.hasExpandedItems)
    }

    @Test
    fun overlappingOwnerTransfer_retiresPreviousOwnerOnUnregister() {
        val previousOwner = FlowOptionsState(initialExpandedKeys = setOf("old"))
        val newOwner = FlowOptionsState(initialExpandedKeys = setOf("new"))
        val child = FlowOptionsState(initialExpandedKeys = setOf("inner"))

        previousOwner.registerChildState("old", child)
        // New owner registers before previous owner disposes (e.g. during an animated transition).
        newOwner.registerChildState("new", child)
        previousOwner.unregisterChildState("old", child)

        previousOwner.collapse("old")
        assertTrue(child.isExpanded("inner"))

        newOwner.collapse("new")
        assertFalse(child.hasExpandedItems)
    }

    @Test
    fun unbalancedUnregister_doesNotPreventSubsequentRegistration() {
        val parent = FlowOptionsState(initialExpandedKeys = setOf("outer"))
        val otherParent = FlowOptionsState(initialExpandedKeys = setOf("other"))
        val child = FlowOptionsState(initialExpandedKeys = setOf("inner"))

        parent.registerChildState("outer", child)
        parent.unregisterChildState("outer", child)
        // Extra unregister should not drive compositionCount below zero.
        parent.unregisterChildState("outer", child)
        parent.registerChildState("outer", child)

        // With parent active again, registering under another parent should not drop parent's link.
        otherParent.registerChildState("other", child)
        otherParent.unregisterChildState("other", child)

        parent.collapse("outer")
        assertFalse(child.hasExpandedItems)
    }

    @Test
    fun cyclicRegistration_collapsesWithoutConcurrentModification() {
        val stateA = FlowOptionsState(
            initialExpandedKeys = setOf("a1", "a2"),
            initialExpansionMode = FlowOptionsExpansionMode.Multiple,
        )
        val stateB = FlowOptionsState(initialExpandedKeys = setOf("b1"))

        stateA.registerChildState("a1", stateB)
        stateB.registerChildState("b1", stateA)

        stateA.collapse("a1")

        assertFalse(stateA.hasExpandedItems)
        assertFalse(stateB.hasExpandedItems)
    }
}
