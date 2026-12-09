package com.udevel.flow.options

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.udevel.flow.options.lib.FlowOptions
import com.udevel.flow.options.lib.FlowOptionsExpansionStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalTestApi::class)
class FlowOptionsCustomOptionTest {

    @Test
    fun customOptionOpensAndClosesInReflow() {
        verifyCustomOption(FlowOptionsExpansionStyle.InOrderReflow)
    }

    @Test
    fun customOptionOpensAndClosesInDrawer() {
        verifyCustomOption(FlowOptionsExpansionStyle.RowPreservingDrawer)
    }

    private fun verifyCustomOption(style: FlowOptionsExpansionStyle) = runComposeUiTest {
        setContent {
            FlowOptions(
                modifier = Modifier.width(280.dp),
                expansionStyle = style,
                contentPadding = PaddingValues(0.dp),
                scrollable = false,
            ) {
                section(key = "preferences") {
                    expandableOption(
                        key = "schedule",
                        tile = {
                            Text("Local time")
                            Button(onClick = { toggle() }) { Text("Schedule") }
                        },
                    ) {
                        Text("Schedule details")
                        TextButton(onClick = { collapse() }) { Text("Done") }
                    }
                    item(key = "neighbor") { Text("Neighbor") }
                }
            }
        }

        val tileLabel = onNodeWithText("Local time")
        val tile = onNodeWithText("Schedule")
        val detail = onNodeWithText("Schedule details")
        val done = onNodeWithText("Done")
        val neighbor = onNodeWithText("Neighbor")
        val collapsedLabel = tileLabel.fetchSemanticsNode().boundsInRoot
        val collapsedTile = tile.fetchSemanticsNode().boundsInRoot
        val collapsedNeighbor = neighbor.fetchSemanticsNode().boundsInRoot
        detail.assertDoesNotExist()

        tile.performClick()

        val expandedTile = tile.fetchSemanticsNode().boundsInRoot
        val expandedDetail = detail.fetchSemanticsNode().boundsInRoot
        val doneBounds = done.fetchSemanticsNode().boundsInRoot
        val expandedNeighbor = neighbor.fetchSemanticsNode().boundsInRoot
        assertTrue("Tile children should stack vertically", collapsedLabel.bottom <= collapsedTile.top)
        assertTrue("Detail children should stack vertically", expandedDetail.bottom <= doneBounds.top)
        assertTrue(expandedDetail.top >= expandedTile.bottom)
        when (style) {
            FlowOptionsExpansionStyle.InOrderReflow -> {
                assertTrue(expandedNeighbor.top > expandedDetail.bottom)
            }

            FlowOptionsExpansionStyle.RowPreservingDrawer -> {
                assertEquals(collapsedTile, expandedTile)
                assertEquals(collapsedNeighbor, expandedNeighbor)
            }
        }

        done.performClick()

        detail.assertDoesNotExist()
        assertEquals(collapsedTile, tile.fetchSemanticsNode().boundsInRoot)
        assertEquals(collapsedNeighbor, neighbor.fetchSemanticsNode().boundsInRoot)
    }
}
