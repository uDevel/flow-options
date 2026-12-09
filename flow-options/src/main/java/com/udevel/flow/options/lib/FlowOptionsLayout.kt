package com.udevel.flow.options.lib

import androidx.collection.MutableObjectLongMap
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

// ── Parent data for Model A (InOrderReflow) ──────────────────────────────────────────────────────────

internal enum class FlowOptionRowPlacement {
    Compact,
    ExpandedInline,
    FullWidth,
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

private data class FlowDrawerPanelElement(
    val anchorKey: Any,
    val anchorGeometry: FlowDrawerAnchorGeometry,
    val fullWidth: Boolean,
) : ModifierNodeElement<FlowDrawerPanelNode>() {
    override fun create(): FlowDrawerPanelNode = FlowDrawerPanelNode(this)

    override fun update(node: FlowDrawerPanelNode) {
        node.data = this
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "flowDrawerPanel"
        properties["anchorKey"] = anchorKey
    }
}

private class FlowDrawerPanelNode(
    var data: FlowDrawerPanelElement,
) : Modifier.Node(), ParentDataModifierNode {
    override fun Density.modifyParentData(parentData: Any?): Any = data
}

internal fun Modifier.flowDrawerPanel(
    anchorKey: Any,
    anchorGeometry: FlowDrawerAnchorGeometry,
    fullWidth: Boolean,
): Modifier = this then FlowDrawerPanelElement(anchorKey, anchorGeometry, fullWidth)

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
                val isFullWidth = measurable.parentData == FlowOptionRowPlacement.FullWidth
                val placeable = measurable.measure(if (isFullWidth) fullWidthConstraints else itemConstraints)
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
                    currentLine.hasInlineExpansion = currentLine.hasInlineExpansion ||
                        placement == FlowOptionRowPlacement.ExpandedInline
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

        val tileLines = ArrayList<FlowRowLine>(tileMeasurables.size)
        var currentLine = FlowRowLine()
        val tilePositionByKey = if (drawerMeasurables.isNotEmpty()) {
            MutableObjectLongMap<Any>(tileMeasurables.size)
        } else {
            null
        }

        fun commitCurrentLine() {
            if (currentLine.placeables.isNotEmpty()) {
                tileLines.add(currentLine)
                currentLine = FlowRowLine()
            }
        }

        tileMeasurables.fastForEach { measurable ->
            val parentData = measurable.parentData as? FlowDrawerTileParentData
            val tileKey = parentData?.key
            val isFullWidth = parentData?.fullWidth == true
            val placeable = measurable.measure(if (isFullWidth) fullWidthConstraints else tileConstraints)

            val rowHasTiles = currentLine.placeables.isNotEmpty()
            val projectedWidth = currentLine.width + horizontalSpacingPx + placeable.width
            if (rowHasTiles && (isFullWidth || hasBoundedWidth && projectedWidth > maxWidth)) {
                commitCurrentLine()
            }

            if (tileKey != null && tilePositionByKey != null) {
                tilePositionByKey[tileKey] = packInts(tileLines.size, currentLine.placeables.size)
            }
            currentLine.width += if (currentLine.placeables.isEmpty()) {
                placeable.width
            } else {
                horizontalSpacingPx + placeable.width
            }
            currentLine.height = maxOf(currentLine.height, placeable.height)
            currentLine.placeables.add(placeable)
            if (isFullWidth) commitCurrentLine()
        }
        commitCurrentLine()

        val drawersByRow = tilePositionByKey?.let { positions ->
            val rows = arrayOfNulls<MutableList<OrderedDrawer>>(tileLines.size)
            drawerMeasurables.fastForEach { measurable ->
                val data = measurable.parentData as? FlowDrawerPanelElement ?: return@fastForEach
                val position = positions.getOrDefault(data.anchorKey, -1L)
                if (position == -1L) return@fastForEach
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
        var maxRowWidth = 0
        tileLines.fastForEachIndexed { rowIndex, line ->
            if (rowIndex > 0) totalHeight += verticalSpacingPx
            totalHeight += line.height
            maxRowWidth = maxOf(maxRowWidth, line.width)

            val rowDrawers = drawersByRow?.get(rowIndex)
            if (rowDrawers != null) {
                if (rowDrawers.size > 1) rowDrawers.sortBy { it.tileIndex }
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
            tileLines.fastForEachIndexed { rowIndex, line ->
                if (rowIndex > 0) y += verticalSpacingPx
                val rowDrawers = drawersByRow?.get(rowIndex)
                var x = 0
                var nextDrawerIndex = 0
                line.placeables.fastForEachIndexed { tileIndex, placeable ->
                    val tileTop = y + verticalAlignment.align(size = placeable.height, space = line.height)
                    placeable.placeRelative(x = x, y = tileTop)
                    if (rowDrawers != null) {
                        while (nextDrawerIndex < rowDrawers.size && rowDrawers[nextDrawerIndex].tileIndex == tileIndex) {
                            val drawer = rowDrawers[nextDrawerIndex++]
                            val centerFromStart = x + placeable.width / 2f
                            drawer.anchorCenterX = if (isRtl) layoutWidth - centerFromStart else centerFromStart
                            drawer.anchorTop = tileTop
                        }
                    }
                    x += placeable.width + horizontalSpacingPx
                }
                y += line.height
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
