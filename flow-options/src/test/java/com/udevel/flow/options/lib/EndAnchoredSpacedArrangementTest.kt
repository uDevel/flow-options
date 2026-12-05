package com.udevel.flow.options.lib

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertArrayEquals
import org.junit.Test

class EndAnchoredSpacedArrangementTest {

    private val density = Density(density = 1f)
    private val arrangement = EndAnchoredSpacedArrangement(10.dp)

    @Test
    fun narrowRowWhereSpacingCannotFit_anchorsTrailingChildToEndEdgeInLtrAndRtl() {
        val sizes = intArrayOf(0, 18)

        val ltrPositions = IntArray(sizes.size)
        with(arrangement) {
            density.arrange(
                totalSize = 18,
                sizes = sizes,
                layoutDirection = LayoutDirection.Ltr,
                outPositions = ltrPositions,
            )
        }
        assertArrayEquals(intArrayOf(0, 0), ltrPositions)

        val rtlPositions = IntArray(sizes.size)
        with(arrangement) {
            density.arrange(
                totalSize = 18,
                sizes = sizes,
                layoutDirection = LayoutDirection.Rtl,
                outPositions = rtlPositions,
            )
        }
        assertArrayEquals(intArrayOf(18, 0), rtlPositions)
    }

    @Test
    fun narrowRowWithLeadingIconAndChevron_keepsBothWithinBoundsInLtrAndRtl() {
        val sizes = intArrayOf(18, 0, 18)

        val ltrPositions = IntArray(sizes.size)
        with(arrangement) {
            density.arrange(
                totalSize = 36,
                sizes = sizes,
                layoutDirection = LayoutDirection.Ltr,
                outPositions = ltrPositions,
            )
        }
        assertArrayEquals(intArrayOf(0, 28, 18), ltrPositions)

        val rtlPositions = IntArray(sizes.size)
        with(arrangement) {
            density.arrange(
                totalSize = 36,
                sizes = sizes,
                layoutDirection = LayoutDirection.Rtl,
                outPositions = rtlPositions,
            )
        }
        assertArrayEquals(intArrayOf(18, 8, 0), rtlPositions)
    }

    @Test
    fun exactFitAndStretchedRow_spacesLeadingItemsAndPinsTrailingChildToEnd() {
        val sizes = intArrayOf(50, 18)

        val exactLtr = IntArray(sizes.size)
        with(arrangement) {
            density.arrange(
                totalSize = 78,
                sizes = sizes,
                layoutDirection = LayoutDirection.Ltr,
                outPositions = exactLtr,
            )
        }
        assertArrayEquals(intArrayOf(0, 60), exactLtr)

        val stretchedLtr = IntArray(sizes.size)
        with(arrangement) {
            density.arrange(
                totalSize = 120,
                sizes = sizes,
                layoutDirection = LayoutDirection.Ltr,
                outPositions = stretchedLtr,
            )
        }
        assertArrayEquals(intArrayOf(0, 102), stretchedLtr)

        val stretchedRtl = IntArray(sizes.size)
        with(arrangement) {
            density.arrange(
                totalSize = 120,
                sizes = sizes,
                layoutDirection = LayoutDirection.Rtl,
                outPositions = stretchedRtl,
            )
        }
        assertArrayEquals(intArrayOf(70, 0), stretchedRtl)
    }
}
