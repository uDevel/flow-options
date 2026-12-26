package com.udevel.flow.options.lib

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FlowOptionExpandedWidthTest {
    @Test
    fun adaptiveWidthAcceptsEqualBoundsAndDefaultsToNoCap() {
        assertEquals(Dp.Infinity, FlowOptionExpandedWidth.Adaptive(120.dp).maxWidth)
        assertEquals(120.dp, FlowOptionExpandedWidth.Adaptive(120.dp, 120.dp).maxWidth)
    }

    @Test
    fun adaptiveWidthRequiresAFinitePositiveMinimumAndOrderedBounds() {
        for (minimum in listOf((-1).dp, 0.dp, Dp.Unspecified, Dp.Infinity)) {
            assertThrows(IllegalArgumentException::class.java) {
                FlowOptionExpandedWidth.Adaptive(minimum)
            }
        }
        for (maximum in listOf(119.dp, Dp.Unspecified)) {
            assertThrows(IllegalArgumentException::class.java) {
                FlowOptionExpandedWidth.Adaptive(120.dp, maximum)
            }
        }
    }

    @Test
    fun maxWidthAcceptsZeroPositiveAndInfinity() {
        for (width in listOf(0.dp, 120.dp, Dp.Infinity)) {
            assertEquals(width, FlowOptionExpandedWidth.MaxWidth(width).maxWidth)
        }
    }

    @Test
    fun maxWidthRejectsNegativeAndUnspecifiedValues() {
        for (width in listOf((-1).dp, Dp(Float.NEGATIVE_INFINITY), Dp.Unspecified)) {
            assertThrows(IllegalArgumentException::class.java) {
                FlowOptionExpandedWidth.MaxWidth(width)
            }
        }
    }
}
