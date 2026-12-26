package com.udevel.flow.options.lib

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector4D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ApproachLayoutModifierNode
import androidx.compose.ui.layout.ApproachMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.ParentDataModifierNode
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.fastForEachIndexed
import androidx.compose.ui.util.packInts
import androidx.compose.ui.util.unpackInt1
import androidx.compose.ui.util.unpackInt2
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// ── Tile row placement ─────────────────────────────────────────────────────────────────────────────

internal sealed interface FlowOptionRowPlacement {
    data object Compact : FlowOptionRowPlacement
    data object ExpandedInline : FlowOptionRowPlacement
    data object FullWidth : FlowOptionRowPlacement
    data class Adaptive(val minWidth: Dp) : FlowOptionRowPlacement
}

private class FlowOptionRowPlacementNode(
    var placement: FlowOptionRowPlacement,
) : Modifier.Node(), ParentDataModifierNode {
    override fun Density.modifyParentData(parentData: Any?): Any = placement
}

private data class FlowOptionRowPlacementElement(
    val placement: FlowOptionRowPlacement,
) : ModifierNodeElement<FlowOptionRowPlacementNode>() {
    override fun create(): FlowOptionRowPlacementNode = FlowOptionRowPlacementNode(placement)

    override fun update(node: FlowOptionRowPlacementNode) {
        node.placement = placement
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "flowOptionRowPlacement"
        properties["placement"] = placement
    }
}

internal fun Modifier.flowOptionRowPlacement(placement: FlowOptionRowPlacement): Modifier =
    this then FlowOptionRowPlacementElement(placement)

/**
 * Marks a child inside [FlowOptionsFlowLayout] to span the full available width on its own line.
 */
fun Modifier.flowOptionFullWidth(fullWidth: Boolean = true): Modifier =
    flowOptionRowPlacement(if (fullWidth) FlowOptionRowPlacement.FullWidth else FlowOptionRowPlacement.Compact)

// ── Parent data for Model C (RowPreservingDrawer) ──────────────────────────────────

private data class FlowDrawerPanelElement(
    val anchorIndex: Int,
    val anchorGeometry: FlowDrawerAnchorGeometry,
    val fullWidth: Boolean,
) : ModifierNodeElement<FlowDrawerPanelNode>() {
    override fun create(): FlowDrawerPanelNode = FlowDrawerPanelNode(this)

    override fun update(node: FlowDrawerPanelNode) {
        node.data = this
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "flowDrawerPanel"
        properties["anchorIndex"] = anchorIndex
    }
}

private class FlowDrawerPanelNode(
    var data: FlowDrawerPanelElement,
) : Modifier.Node(), ParentDataModifierNode {
    override fun Density.modifyParentData(parentData: Any?): Any = data
}

internal fun Modifier.flowDrawerPanel(
    anchorIndex: Int,
    anchorGeometry: FlowDrawerAnchorGeometry,
    fullWidth: Boolean,
): Modifier = this then FlowDrawerPanelElement(anchorIndex, anchorGeometry, fullWidth)

/** Geometry belongs to one keyed drawer, so removing it also releases its anchor. */
@Stable
internal class FlowDrawerAnchorGeometry {
    // Read by the pointer's draw modifier, so moving the anchor invalidates drawing only.
    private var centerX by mutableFloatStateOf(Float.NaN)
    val centerXInPanel: Float? get() = centerX.takeUnless { it.isNaN() }

    var topOffsetFromPanelPx by mutableIntStateOf(0)
        private set

    fun update(centerXInPanel: Float, topOffsetFromPanelPx: Int) {
        centerX = centerXInPanel
        this.topOffsetFromPanelPx = topOffsetFromPanelPx
    }
}

private class FlowRowLine(
    val placeables: MutableList<Placeable> = mutableListOf(),
    var width: Int = 0,
    var height: Int = 0,
    var hasInlineExpansion: Boolean = false,
) {
    fun alignment(default: Alignment.Vertical): Alignment.Vertical =
        if (hasInlineExpansion) Alignment.Top else default
}

private class OrderedDrawer(
    val tileIndex: Int,
    val placeable: Placeable,
    val anchorGeometry: FlowDrawerAnchorGeometry,
    val fullWidth: Boolean,
) {
    var anchorCenterX = 0f
    var anchorTop = 0
}

private class FlowLookaheadPositions {
    var hasLookahead = false
    var itemCount = 0
    var maxWidth = 0
    var layoutWidth = 0
    var layoutHeight = 0
    var x = IntArray(0)
    var y = IntArray(0)

    fun prepare(count: Int, maxWidth: Int, layoutWidth: Int, layoutHeight: Int) {
        if (x.size < count) {
            x = IntArray(count)
            y = IntArray(count)
        }
        itemCount = count
        this.maxWidth = maxWidth
        this.layoutWidth = layoutWidth
        this.layoutHeight = layoutHeight
        hasLookahead = true
    }
}

private class FlowApproachHeightNode(
    var boundsTransform: BoundsTransform,
) : Modifier.Node(), ApproachLayoutModifierNode {
    private var animatable: Animatable<Rect, AnimationVector4D>? = null
    private var animationJob: Job? = null
    private var currentHeight = -1f
    private var targetHeight = -1
    private var targetWidth = -1
    private var isPending = false

    override fun onDetach() {
        animationJob?.cancel()
        animationJob = null
        animatable = null
        currentHeight = -1f
        targetHeight = -1
        targetWidth = -1
        isPending = false
    }

    override fun isMeasurementApproachInProgress(lookaheadSize: IntSize): Boolean {
        val newHeight = lookaheadSize.height
        val newWidth = lookaheadSize.width
        if (targetHeight < 0) {
            currentHeight = newHeight.toFloat()
            targetHeight = newHeight
            targetWidth = newWidth
            return false
        }
        if (targetWidth != newWidth) {
            animationJob?.cancel()
            animationJob = null
            animatable = null
            isPending = false
            currentHeight = newHeight.toFloat()
            targetHeight = newHeight
            targetWidth = newWidth
            return false
        }
        if (newHeight != targetHeight) {
            isPending = true
            targetHeight = newHeight
        }
        return isPending || (animatable?.isRunning == true)
    }

    override fun ApproachMeasureScope.approachMeasure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        val desiredHeight = lookaheadSize.height
        val widthFloat = lookaheadSize.width.toFloat()

        if (isPending) {
            isPending = false
            val startHeight = animatable?.value?.height ?: currentHeight
            val initialRect = Rect(0f, 0f, widthFloat, startHeight)
            val targetRect = Rect(0f, 0f, widthFloat, desiredHeight.toFloat())
            val activeAnim = animatable ?: Animatable(
                initialValue = initialRect,
                typeConverter = Rect.VectorConverter,
                visibilityThreshold = Rect.VisibilityThreshold,
            ).also { animatable = it }
            animationJob = coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                activeAnim.animateTo(
                    targetValue = targetRect,
                    animationSpec = boundsTransform.createAnimationSpec(initialRect, targetRect),
                )
            }
        }

        val activeHeight = animatable?.value?.height ?: desiredHeight.toFloat()
        currentHeight = activeHeight
        val animatedHeight = activeHeight.roundToInt()
            .coerceIn(constraints.minHeight, constraints.maxHeight)

        return layout(placeable.width, animatedHeight) {
            placeable.place(0, 0)
        }
    }
}

private data class FlowApproachHeightElement(
    val boundsTransform: BoundsTransform,
) : ModifierNodeElement<FlowApproachHeightNode>() {
    override fun create(): FlowApproachHeightNode = FlowApproachHeightNode(boundsTransform)

    override fun update(node: FlowApproachHeightNode) {
        node.boundsTransform = boundsTransform
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "flowApproachHeight"
        properties["boundsTransform"] = boundsTransform
    }
}

internal fun Modifier.animateFlowApproachHeight(boundsTransform: BoundsTransform): Modifier =
    this then FlowApproachHeightElement(boundsTransform)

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
    val lookaheadPositions = remember { FlowLookaheadPositions() }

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

        if (!isLookingAhead &&
            lookaheadPositions.hasLookahead &&
            lookaheadPositions.itemCount == measurables.size &&
            lookaheadPositions.maxWidth == maxWidth
        ) {
            // Keep approach placements locked to the lookahead layout so stationary siblings
            // (whose animateBounds is idle) are not transiently shifted by a shrinking item
            // rejoining their row with an in-flight animated height.
            val placeables = ArrayList<Placeable>(measurables.size)
            var maxBottom = 0
            measurables.fastForEachIndexed { index, measurable ->
                val childConstraints = when (measurable.parentData) {
                    FlowOptionRowPlacement.FullWidth -> fullWidthConstraints
                    is FlowOptionRowPlacement.Adaptive if hasBoundedWidth ->
                        itemConstraints.copy(maxWidth = (maxWidth - lookaheadPositions.x[index]).coerceAtLeast(0))
                    else -> itemConstraints
                }
                val placeable = measurable.measure(childConstraints)
                placeables.add(placeable)
                val bottom = lookaheadPositions.y[index] + placeable.height
                if (bottom > maxBottom) maxBottom = bottom
            }

            val layoutWidth = if (hasBoundedWidth) {
                maxWidth
            } else {
                lookaheadPositions.layoutWidth.coerceIn(constraints.minWidth, constraints.maxWidth)
            }
            val layoutHeight = maxOf(lookaheadPositions.layoutHeight, maxBottom)
                .coerceIn(constraints.minHeight, constraints.maxHeight)

            layout(layoutWidth, layoutHeight) {
                placeables.fastForEachIndexed { index, placeable ->
                    placeable.placeRelative(
                        x = lookaheadPositions.x[index],
                        y = lookaheadPositions.y[index],
                    )
                }
            }
        } else {
            val lines = ArrayList<FlowRowLine>(measurables.size)
            var currentLine = FlowRowLine()

            fun commitCurrentLine() {
                if (currentLine.placeables.isNotEmpty()) {
                    lines.add(currentLine)
                    currentLine = FlowRowLine()
                }
            }

            measurables.fastForEach { measurable ->
                val placement = measurable.parentData as? FlowOptionRowPlacement

                if (placement == FlowOptionRowPlacement.FullWidth) {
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
                    var childConstraints = itemConstraints
                    if (placement is FlowOptionRowPlacement.Adaptive &&
                        hasBoundedWidth && currentLine.placeables.isNotEmpty()
                    ) {
                        val remaining = maxWidth - currentLine.width - horizontalSpacingPx
                        if (remaining < placement.minWidth.roundToPx().coerceAtLeast(1)) {
                            commitCurrentLine()
                        } else {
                            childConstraints = itemConstraints.copy(maxWidth = remaining)
                        }
                    }
                    val placeable = measurable.measure(childConstraints)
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
                    currentLine.hasInlineExpansion = currentLine.hasInlineExpansion ||
                        placement == FlowOptionRowPlacement.ExpandedInline ||
                        placement is FlowOptionRowPlacement.Adaptive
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

            if (isLookingAhead) {
                lookaheadPositions.prepare(
                    count = measurables.size,
                    maxWidth = maxWidth,
                    layoutWidth = layoutWidth,
                    layoutHeight = layoutHeight,
                )
                var y = 0
                var itemIndex = 0
                lines.fastForEach { line ->
                    var x = 0
                    val alignment = line.alignment(verticalAlignment)
                    line.placeables.fastForEach { placeable ->
                        val yOffset = alignment.align(
                            size = placeable.height,
                            space = line.height,
                        )
                        lookaheadPositions.x[itemIndex] = x
                        lookaheadPositions.y[itemIndex] = y + yOffset
                        itemIndex++
                        x += placeable.width + horizontalSpacingPx
                    }
                    y += line.height + verticalSpacingPx
                }
                layout(layoutWidth, layoutHeight) {
                    var idx = 0
                    lines.fastForEach { line ->
                        line.placeables.fastForEach { placeable ->
                            placeable.placeRelative(
                                x = lookaheadPositions.x[idx],
                                y = lookaheadPositions.y[idx],
                            )
                            idx++
                        }
                    }
                }
            } else {
                layout(layoutWidth, layoutHeight) {
                    var y = 0
                    lines.fastForEach { line ->
                        var x = 0
                        val alignment = line.alignment(verticalAlignment)
                        line.placeables.fastForEach { placeable ->
                            val yOffset = alignment.align(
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
    }
}

/**
 * Model C layout: tiles remain permanently anchored in their wrapping rows (zero horizontal
 * reflow), while any active drawer panels are inserted directly beneath the row
 * containing their anchor tile.
 */
@Composable
internal fun FlowOptionsDrawerLayout(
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

        val tileCount = tileMeasurables.size
        val tiles = arrayOfNulls<Placeable>(tileCount)
        // Each row occupies a contiguous range of tiles. Store its exclusive end and height.
        val tileRows = LongArray(tileCount)
        val tilePositions = if (drawerMeasurables.isNotEmpty()) LongArray(tileCount) else null

        var completedRows = 0
        var rowStart = 0
        var rowWidth = 0
        var rowHeight = 0
        var maxRowWidth = 0
        var previousTileFullWidth = false
        tileMeasurables.fastForEachIndexed { index, measurable ->
            val isFullWidth = measurable.parentData == FlowOptionRowPlacement.FullWidth
            val placeable = measurable.measure(if (isFullWidth) fullWidthConstraints else tileConstraints)

            val projectedWidth = rowWidth + horizontalSpacingPx + placeable.width
            val wraps = hasBoundedWidth && projectedWidth > maxWidth
            if (index > rowStart && (previousTileFullWidth || isFullWidth || wraps)) {
                tileRows[completedRows++] = packInts(index, rowHeight)
                maxRowWidth = maxOf(maxRowWidth, rowWidth)
                rowStart = index
                rowWidth = 0
                rowHeight = 0
            }

            tilePositions?.set(index, packInts(completedRows, index - rowStart))
            rowWidth += if (index == rowStart) placeable.width else horizontalSpacingPx + placeable.width
            rowHeight = maxOf(rowHeight, placeable.height)
            tiles[index] = placeable
            previousTileFullWidth = isFullWidth
        }
        val rowCount = if (rowStart < tileCount) {
            tileRows[completedRows] = packInts(tileCount, rowHeight)
            maxRowWidth = maxOf(maxRowWidth, rowWidth)
            completedRows + 1
        } else {
            completedRows
        }

        val drawersByRow = tilePositions?.let { positions ->
            val rows = arrayOfNulls<MutableList<OrderedDrawer>>(rowCount)
            // Panels use their tile's declaration index and arrive in that same order, including exits.
            drawerMeasurables.fastForEach { measurable ->
                val data = measurable.parentData as? FlowDrawerPanelElement ?: return@fastForEach
                val position = positions[data.anchorIndex]
                val placeable = measurable.measure(if (data.fullWidth) fullWidthConstraints else tileConstraints)
                if (placeable.height > 0) {
                    val rowIndex = unpackInt1(position)
                    val bucket = rows[rowIndex] ?: ArrayList<OrderedDrawer>(2).also { rows[rowIndex] = it }
                    bucket.add(OrderedDrawer(unpackInt2(position), placeable, data.anchorGeometry, data.fullWidth))
                }
            }
            rows
        }

        var totalHeight = 0
        for (rowIndex in 0 until rowCount) {
            if (rowIndex > 0) totalHeight += verticalSpacingPx
            totalHeight += unpackInt2(tileRows[rowIndex])

            val rowDrawers = drawersByRow?.get(rowIndex)
            if (rowDrawers != null) {
                rowDrawers.fastForEachIndexed { drawerIndex, drawer ->
                    val gap = if (drawerIndex == 0) drawerTopSpacingPx else verticalSpacingPx
                    totalHeight += gap + drawer.placeable.height
                    if (!drawer.fullWidth) maxRowWidth = maxOf(maxRowWidth, drawer.placeable.width)
                }
            }
        }

        val layoutWidth = if (hasBoundedWidth) {
            maxWidth
        } else {
            maxRowWidth.coerceIn(constraints.minWidth, constraints.maxWidth)
        }
        val layoutHeight = totalHeight.coerceIn(constraints.minHeight, constraints.maxHeight)
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val publishAnchorGeometry = !isLookingAhead

        layout(layoutWidth, layoutHeight) {
            var y = 0
            var firstTile = 0
            for (rowIndex in 0 until rowCount) {
                val row = tileRows[rowIndex]
                val rowEnd = unpackInt1(row)
                val height = unpackInt2(row)
                if (rowIndex > 0) y += verticalSpacingPx
                val rowDrawers = drawersByRow?.get(rowIndex)
                var x = 0
                var nextDrawerIndex = 0
                for (index in firstTile until rowEnd) {
                    val placeable = checkNotNull(tiles[index])
                    val tileTop = y + verticalAlignment.align(size = placeable.height, space = height)
                    placeable.placeRelative(x = x, y = tileTop)
                    if (rowDrawers != null) {
                        val tileIndex = index - firstTile
                        while (nextDrawerIndex < rowDrawers.size && rowDrawers[nextDrawerIndex].tileIndex == tileIndex) {
                            val drawer = rowDrawers[nextDrawerIndex++]
                            val centerFromStart = x + placeable.width / 2f
                            drawer.anchorCenterX = if (isRtl) layoutWidth - centerFromStart else centerFromStart
                            drawer.anchorTop = tileTop
                        }
                    }
                    x += placeable.width + horizontalSpacingPx
                }
                firstTile = rowEnd
                y += height
                rowDrawers?.fastForEachIndexed { drawerIndex, drawer ->
                    y += if (drawerIndex == 0) drawerTopSpacingPx else verticalSpacingPx
                    val rightmostLeft = layoutWidth - drawer.placeable.width
                    val panelLeft = if (drawer.fullWidth) {
                        if (isRtl) rightmostLeft else 0
                    } else {
                        (drawer.anchorCenterX - drawer.placeable.width / 2f)
                            .roundToInt()
                            .coerceIn(0, rightmostLeft)
                    }
                    if (publishAnchorGeometry) {
                        drawer.anchorGeometry.update(drawer.anchorCenterX - panelLeft, y - drawer.anchorTop)
                    }
                    drawer.placeable.place(x = panelLeft, y = y)
                    y += drawer.placeable.height
                }
            }
        }
    }
}
