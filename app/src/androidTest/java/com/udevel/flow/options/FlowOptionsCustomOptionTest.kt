package com.udevel.flow.options

import androidx.compose.foundation.layout.Column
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
                            Button(onClick = { toggle() }) { Text("Schedule") }
                        },
                    ) {
                        Column {
                            Text("Schedule details")
                            TextButton(onClick = { collapse() }) { Text("Done") }
                        }
                    }
                    item(key = "neighbor") { Text("Neighbor") }
                }
            }
        }

        val tile = onNodeWithText("Schedule")
        val detail = onNodeWithText("Schedule details")
        val neighbor = onNodeWithText("Neighbor")
        val collapsedTile = tile.fetchSemanticsNode().boundsInRoot
        val collapsedNeighbor = neighbor.fetchSemanticsNode().boundsInRoot
        detail.assertDoesNotExist()

        tile.performClick()

        val expandedTile = tile.fetchSemanticsNode().boundsInRoot
        val expandedDetail = detail.fetchSemanticsNode().boundsInRoot
        val expandedNeighbor = neighbor.fetchSemanticsNode().boundsInRoot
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

        onNodeWithText("Done").performClick()

        detail.assertDoesNotExist()
        assertEquals(collapsedTile, tile.fetchSemanticsNode().boundsInRoot)
        assertEquals(collapsedNeighbor, neighbor.fetchSemanticsNode().boundsInRoot)
    }
}
