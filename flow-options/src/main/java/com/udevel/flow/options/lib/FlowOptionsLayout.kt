package com.udevel.flow.options.lib

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.ParentDataModifierNode
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal data class FlowOptionParentData(
    val fullWidth: Boolean = false,
)

private class FlowOptionFullWidthNode(
    var fullWidth: Boolean,
) : Modifier.Node(), ParentDataModifierNode {
    override fun Density.modifyParentData(parentData: Any?): Any {
        return FlowOptionParentData(fullWidth = fullWidth)
    }
}

private data class FlowOptionFullWidthElement(
    val fullWidth: Boolean,
) : ModifierNodeElement<FlowOptionFullWidthNode>() {
    override fun create(): FlowOptionFullWidthNode = FlowOptionFullWidthNode(fullWidth)

    override fun update(node: FlowOptionFullWidthNode) {
        node.fullWidth = fullWidth
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "flowOptionFullWidth"
        properties["fullWidth"] = fullWidth
    }
}

/**
 * Marks a child inside [FlowOptionsFlowLayout] to span the full available width on its own line.
 */
fun Modifier.flowOptionFullWidth(fullWidth: Boolean = true): Modifier =
    this then FlowOptionFullWidthElement(fullWidth)

private class FlowRowLine(
    val placeables: MutableList<Placeable> = mutableListOf(),
    var width: Int = 0,
    var height: Int = 0,
)

/**
 * Flow layout where compact items wrap horizontally across rows, while any item marked with
 * [flowOptionFullWidth] breaks onto its own full-width row and expands to fit its intrinsic height.
 */
@Composable
fun FlowOptionsFlowLayout(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 8.dp,
    verticalSpacing: Dp = 8.dp,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    content: @Composable () -> Unit,
) {
    Layout(
        content = content,
        modifier = modifier,
    ) { measurables, constraints ->
        val horizontalSpacingPx = horizontalSpacing.roundToPx()
        val verticalSpacingPx = verticalSpacing.roundToPx()
        val hasBoundedWidth = constraints.hasBoundedWidth
        val maxWidth = constraints.maxWidth

        val itemConstraints = Constraints(
            minWidth = 0,
            maxWidth = maxWidth,
            minHeight = 0,
            maxHeight = Constraints.Infinity,
        )
        val fullWidthConstraints = if (hasBoundedWidth) {
            Constraints(
                minWidth = maxWidth,
                maxWidth = maxWidth,
                minHeight = 0,
                maxHeight = Constraints.Infinity,
            )
        } else {
            itemConstraints
        }

        val lines = mutableListOf<FlowRowLine>()
        var currentLine = FlowRowLine()

        fun commitCurrentLine() {
            if (currentLine.placeables.isNotEmpty()) {
                lines.add(currentLine)
                currentLine = FlowRowLine()
            }
        }

        measurables.forEach { measurable ->
            val parentData = measurable.parentData as? FlowOptionParentData
            val isFullWidth = parentData?.fullWidth == true

            if (isFullWidth) {
                commitCurrentLine()
                val placeable = measurable.measure(fullWidthConstraints)
                lines.add(
                    FlowRowLine(
                        placeables = mutableListOf(placeable),
                        width = placeable.width,
                        height = placeable.height,
                    )
                )
            } else {
                val placeable = measurable.measure(itemConstraints)
                val projectedWidth = if (currentLine.placeables.isEmpty()) {
                    placeable.width
                } else {
                    currentLine.width + horizontalSpacingPx + placeable.width
                }

                if (hasBoundedWidth && currentLine.placeables.isNotEmpty() && projectedWidth > maxWidth) {
                    commitCurrentLine()
                }

                if (currentLine.placeables.isEmpty()) {
                    currentLine.width = placeable.width
                } else {
                    currentLine.width += horizontalSpacingPx + placeable.width
                }
                currentLine.height = maxOf(currentLine.height, placeable.height)
                currentLine.placeables.add(placeable)
            }
        }
        commitCurrentLine()

        val totalHeight = if (lines.isEmpty()) {
            0
        } else {
            lines.sumOf { it.height } + verticalSpacingPx * (lines.size - 1)
        }

        val layoutWidth = if (hasBoundedWidth) {
            maxWidth
        } else {
            (lines.maxOfOrNull { it.width } ?: 0).coerceIn(constraints.minWidth, constraints.maxWidth)
        }
        val layoutHeight = totalHeight.coerceIn(constraints.minHeight, constraints.maxHeight)

        layout(layoutWidth, layoutHeight) {
            var y = 0
            lines.forEach { line ->
                var x = 0
                line.placeables.forEach { placeable ->
                    val yOffset = verticalAlignment.align(
                        size = placeable.height,
                        space = line.height,
                    )
                    placeable.placeRelative(x = x, y = y + yOffset)
                    x += placeable.width + horizontalSpacingPx
                }
                y += line.height + verticalSpacingPx
            }
        }
    }
}
