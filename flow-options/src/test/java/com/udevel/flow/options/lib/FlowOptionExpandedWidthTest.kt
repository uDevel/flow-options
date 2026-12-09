package com.udevel.flow.options.lib

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FlowOptionExpandedWidthTest {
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
