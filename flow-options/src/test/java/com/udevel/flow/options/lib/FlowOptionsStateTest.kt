package com.udevel.flow.options.lib

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlowOptionsStateTest {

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
}
