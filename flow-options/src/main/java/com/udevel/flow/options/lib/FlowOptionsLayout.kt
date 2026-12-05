package com.udevel.flow.options.lib

import androidx.collection.MutableObjectLongMap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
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
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.fastForEachIndexed
import androidx.compose.ui.util.packFloats
import androidx.compose.ui.util.unpackFloat1
import androidx.compose.ui.util.unpackFloat2

// ── Parent data for Model A (InOrderReflow) ──────────────────────────────────────────────────────────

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

// ── Parent data & anchor registry for Model C (RowPreservingDrawer) ──────────────────────────────────

internal data class FlowDrawerTileParentData(
    val key: Any,
    val fullWidth: Boolean = false,
)

private class FlowDrawerTileNode(
    var key: Any,
    var fullWidth: Boolean,
) : Modifier.Node(), ParentDataModifierNode {
    override fun Density.modifyParentData(parentData: Any?): Any {
        return FlowDrawerTileParentData(key = key, fullWidth = fullWidth)
    }
}

private data class FlowDrawerTileElement(
    val key: Any,
    val fullWidth: Boolean,
) : ModifierNodeElement<FlowDrawerTileNode>() {
    override fun create(): FlowDrawerTileNode = FlowDrawerTileNode(key = key, fullWidth = fullWidth)

    override fun update(node: FlowDrawerTileNode) {
        node.key = key
        node.fullWidth = fullWidth
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "flowDrawerTile"
        properties["key"] = key
        properties["fullWidth"] = fullWidth
    }
}

internal fun Modifier.flowDrawerTile(key: Any, fullWidth: Boolean = false): Modifier =
    this then FlowDrawerTileElement(key = key, fullWidth = fullWidth)

internal data class FlowDrawerPanelParentData(
    val anchorKey: Any,
)

private class FlowDrawerPanelNode(
    var anchorKey: Any,
) : Modifier.Node(), ParentDataModifierNode {
    override fun Density.modifyParentData(parentData: Any?): Any {
        return FlowDrawerPanelParentData(anchorKey = anchorKey)
    }
}

private data class FlowDrawerPanelElement(
    val anchorKey: Any,
) : ModifierNodeElement<FlowDrawerPanelNode>() {
    override fun create(): FlowDrawerPanelNode = FlowDrawerPanelNode(anchorKey = anchorKey)

    override fun update(node: FlowDrawerPanelNode) {
        node.anchorKey = anchorKey
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "flowDrawerPanel"
        properties["anchorKey"] = anchorKey
    }
}

internal fun Modifier.flowDrawerPanel(anchorKey: Any): Modifier =
    this then FlowDrawerPanelElement(anchorKey = anchorKey)

/**
 * Tracks each tile's horizontal center X and height packed into a primitive `Long` (zero boxing /
 * zero per-tile object allocations during placement) so attached drawers align their pointer caret
 * in the same frame and include the anchor tile in bring-into-view calculations.
 */
@Stable
internal class FlowDrawerAnchorRegistry {
    private val packedMetricsByKey = MutableObjectLongMap<Any>()

    fun recordAnchor(key: Any, centerX: Float, height: Float) {
        packedMetricsByKey[key] = packFloats(centerX, height)
    }

    fun getCenterX(key: Any): Float? =
        if (packedMetricsByKey.containsKey(key)) unpackFloat1(packedMetricsByKey[key]) else null

    fun getHeight(key: Any): Float? =
        if (packedMetricsByKey.containsKey(key)) unpackFloat2(packedMetricsByKey[key]) else null
}

// ── Shared line model ────────────────────────────────────────────────────────────────────────────────

private class FlowRowLine(
    val placeables: MutableList<Placeable> = mutableListOf(),
    val keys: MutableList<Any?> = mutableListOf(),
    var width: Int = 0,
    var height: Int = 0,
)

private class OrderedDrawer(
    val order: Int,
    val placeable: Placeable,
)

/**
 * Model A layout: compact items wrap horizontally across rows, while any item marked with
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

        val lines = ArrayList<FlowRowLine>(measurables.size)
        var currentLine = FlowRowLine()

        fun commitCurrentLine() {
            if (currentLine.placeables.isNotEmpty()) {
                lines.add(currentLine)
                currentLine = FlowRowLine()
            }
        }

        measurables.fastForEach { measurable ->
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

        var totalHeight = 0
        var maxRowWidth = 0
        lines.fastForEachIndexed { index, line ->
            totalHeight += line.height
            if (index > 0) totalHeight += verticalSpacingPx
            if (line.width > maxRowWidth) maxRowWidth = line.width
        }

        val layoutWidth = if (hasBoundedWidth) {
            maxWidth
        } else {
            maxRowWidth.coerceIn(constraints.minWidth, constraints.maxWidth)
        }
        val layoutHeight = totalHeight.coerceIn(constraints.minHeight, constraints.maxHeight)

        layout(layoutWidth, layoutHeight) {
            var y = 0
            lines.fastForEach { line ->
                var x = 0
                line.placeables.fastForEach { placeable ->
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

private sealed interface DrawerBlock {
    val height: Int
    val topGapPx: Int

    class TileRow(
        val line: FlowRowLine,
        override val topGapPx: Int,
    ) : DrawerBlock {
        override val height: Int get() = line.height
    }

    class Panel(
        val placeable: Placeable,
        override val topGapPx: Int,
    ) : DrawerBlock {
        override val height: Int get() = placeable.height
    }
}

/**
 * Model C layout: tiles remain permanently anchored in their wrapping rows (zero horizontal
 * reflow), while any active full-width drawer panels are inserted directly beneath the row
 * containing their anchor tile.
 */
@Composable
internal fun FlowOptionsDrawerLayout(
    anchorRegistry: FlowDrawerAnchorRegistry,
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 8.dp,
    verticalSpacing: Dp = 8.dp,
    drawerTopSpacing: Dp = 2.dp,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    tilesContent: @Composable () -> Unit,
    drawersContent: @Composable () -> Unit,
) {
    Layout(
        contents = listOf(tilesContent, drawersContent),
        modifier = modifier,
    ) { (tileMeasurables, drawerMeasurables), constraints ->
        val horizontalSpacingPx = horizontalSpacing.roundToPx()
        val verticalSpacingPx = verticalSpacing.roundToPx()
        val drawerTopSpacingPx = drawerTopSpacing.roundToPx()
        val hasBoundedWidth = constraints.hasBoundedWidth
        val maxWidth = constraints.maxWidth

        val tileConstraints = Constraints(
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
            tileConstraints
        }

        // 1. Measure tiles into wrapping rows and index each tile's row & order.
        val tileLines = ArrayList<FlowRowLine>(tileMeasurables.size)
        var currentLine = FlowRowLine()
        val tileRowByKey = HashMap<Any, Int>(tileMeasurables.size)
        val tileOrderByKey = HashMap<Any, Int>(tileMeasurables.size)

        fun commitCurrentLine() {
            if (currentLine.placeables.isNotEmpty()) {
                tileLines.add(currentLine)
                currentLine = FlowRowLine()
            }
        }

        tileMeasurables.fastForEachIndexed { index, measurable ->
            val parentData = measurable.parentData as? FlowDrawerTileParentData
            val tileKey = parentData?.key
            val isFullWidth = parentData?.fullWidth == true

            if (isFullWidth) {
                commitCurrentLine()
                val placeable = measurable.measure(fullWidthConstraints)
                val rowIndex = tileLines.size
                tileLines.add(
                    FlowRowLine(
                        placeables = mutableListOf(placeable),
                        keys = mutableListOf(tileKey),
                        width = placeable.width,
                        height = placeable.height,
                    )
                )
                if (tileKey != null) {
                    tileRowByKey[tileKey] = rowIndex
                    tileOrderByKey[tileKey] = index
                }
            } else {
                val placeable = measurable.measure(tileConstraints)
                val projectedWidth = if (currentLine.placeables.isEmpty()) {
                    placeable.width
                } else {
                    currentLine.width + horizontalSpacingPx + placeable.width
                }

                if (hasBoundedWidth && currentLine.placeables.isNotEmpty() && projectedWidth > maxWidth) {
                    commitCurrentLine()
                }

                val rowIndex = tileLines.size
                if (currentLine.placeables.isEmpty()) {
                    currentLine.width = placeable.width
                } else {
                    currentLine.width += horizontalSpacingPx + placeable.width
                }
                currentLine.height = maxOf(currentLine.height, placeable.height)
                currentLine.placeables.add(placeable)
                currentLine.keys.add(tileKey)

                if (tileKey != null) {
                    tileRowByKey[tileKey] = rowIndex
                    tileOrderByKey[tileKey] = index
                }
            }
        }
        commitCurrentLine()

        // 2. Measure visible drawers at full width and bucket them by their anchor tile's row.
        val drawersByRow = if (drawerMeasurables.isNotEmpty()) {
            Array<MutableList<OrderedDrawer>?>(tileLines.size) { null }
        } else {
            null
        }
        if (drawersByRow != null) {
            drawerMeasurables.fastForEach { measurable ->
                val anchorKey = (measurable.parentData as? FlowDrawerPanelParentData)?.anchorKey
                    ?: return@fastForEach
                val targetRow = tileRowByKey[anchorKey] ?: return@fastForEach
                val placeable = measurable.measure(fullWidthConstraints)
                if (placeable.height > 0) {
                    val order = tileOrderByKey[anchorKey] ?: Int.MAX_VALUE
                    val bucket = drawersByRow[targetRow]
                        ?: ArrayList<OrderedDrawer>(2).also { drawersByRow[targetRow] = it }
                    bucket.add(OrderedDrawer(order = order, placeable = placeable))
                }
            }
        }

        // 3. Interleave tile rows with their attached drawers.
        val blocks = ArrayList<DrawerBlock>(tileLines.size + drawerMeasurables.size)
        var totalHeight = 0
        var maxRowWidth = 0

        tileLines.fastForEachIndexed { rowIndex, line ->
            val topGap = if (blocks.isEmpty()) 0 else verticalSpacingPx
            blocks.add(DrawerBlock.TileRow(line = line, topGapPx = topGap))
            totalHeight += topGap + line.height
            if (line.width > maxRowWidth) maxRowWidth = line.width

            val rowDrawers = drawersByRow?.get(rowIndex)
            if (rowDrawers != null && rowDrawers.isNotEmpty()) {
                if (rowDrawers.size > 1) {
                    rowDrawers.sortBy { it.order }
                }
                rowDrawers.fastForEachIndexed { drawerIdx, orderedDrawer ->
                    val drawerGap = if (drawerIdx == 0) drawerTopSpacingPx else verticalSpacingPx
                    blocks.add(DrawerBlock.Panel(placeable = orderedDrawer.placeable, topGapPx = drawerGap))
                    totalHeight += drawerGap + orderedDrawer.placeable.height
                }
            }
        }

        val layoutWidth = if (hasBoundedWidth) {
            maxWidth
        } else {
            maxRowWidth.coerceIn(constraints.minWidth, constraints.maxWidth)
        }
        val layoutHeight = totalHeight.coerceIn(constraints.minHeight, constraints.maxHeight)

        // 4. Place rows, record exact anchor center X & height for every tile, then place drawers.
        layout(layoutWidth, layoutHeight) {
            var y = 0
            blocks.fastForEach { block ->
                y += block.topGapPx
                when (block) {
                    is DrawerBlock.TileRow -> {
                        var x = 0
                        block.line.placeables.fastForEachIndexed { idx, placeable ->
                            val yOffset = verticalAlignment.align(
                                size = placeable.height,
                                space = block.line.height,
                            )
                            placeable.placeRelative(x = x, y = y + yOffset)
                            block.line.keys.getOrNull(idx)?.let { key ->
                                anchorRegistry.recordAnchor(
                                    key = key,
                                    centerX = x + placeable.width / 2f,
                                    height = placeable.height.toFloat(),
                                )
                            }
                            x += placeable.width + horizontalSpacingPx
                        }
                    }

                    is DrawerBlock.Panel -> {
                        block.placeable.placeRelative(x = 0, y = y)
                    }
                }
                y += block.height
            }
        }
    }
}
