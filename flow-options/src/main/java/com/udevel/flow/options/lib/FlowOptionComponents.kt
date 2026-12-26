package com.udevel.flow.options.lib

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ApproachLayoutModifierNode
import androidx.compose.ui.layout.ApproachMeasureScope
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Measured
import androidx.compose.ui.layout.MultiMeasureLayout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import kotlin.math.min

private val CollapsedTileShape = RoundedCornerShape(14.dp)
private val ExpandedCardShape = RoundedCornerShape(20.dp)
private val SectionCardShape = RoundedCornerShape(24.dp)

private class LookaheadSizeNode(
    var preserveBodySize: Boolean,
) : Modifier.Node(), ApproachLayoutModifierNode {
    // Remember the last positive lookahead dimensions so exiting AnimatedVisibility content
    // stays laid out cleanly instead of re-wrapping narrower while the card collapses.
    private var lastPositiveWidth = 0
    private var lastPositiveHeight = 0

    override fun onDetach() {
        lastPositiveWidth = 0
        lastPositiveHeight = 0
    }

    override fun isMeasurementApproachInProgress(lookaheadSize: IntSize): Boolean = false

    override fun ApproachMeasureScope.approachMeasure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        if (lookaheadSize.width > 0) lastPositiveWidth = lookaheadSize.width
        if (lookaheadSize.height > 0) lastPositiveHeight = lookaheadSize.height

        val targetWidth = if (lookaheadSize.width > 0) lookaheadSize.width else lastPositiveWidth
        val targetHeight = if (lookaheadSize.height > 0) lookaheadSize.height else lastPositiveHeight
        // Measure the body at its destination width even when the outer card is still wider.
        val maxWidth = constraints.maxWidth
        val overrideWidth = targetWidth > 0 &&
            (maxWidth < targetWidth || preserveBodySize && maxWidth > targetWidth)
        val overrideHeight = preserveBodySize &&
            targetHeight > 0 &&
            constraints.hasBoundedHeight &&
            constraints.maxHeight < targetHeight

        if (!overrideWidth && !overrideHeight) {
            val placeable = measurable.measure(constraints)
            return layout(placeable.width, placeable.height) {
                placeable.place(0, 0)
            }
        }
        val childConstraints = constraints.copy(
            minWidth = if (overrideWidth) targetWidth else constraints.minWidth,
            maxWidth = if (overrideWidth) targetWidth else constraints.maxWidth,
            maxHeight = if (overrideHeight) targetHeight else constraints.maxHeight,
        )
        val placeable = measurable.measure(childConstraints)
        val layoutWidth = constraints.constrainWidth(placeable.width)
        val layoutHeight = constraints.constrainHeight(placeable.height)
        return layout(layoutWidth, layoutHeight) {
            placeable.placeRelative(0, 0)
        }
    }
}

private data class LookaheadSizeElement(
    val preserveBodySize: Boolean,
) : ModifierNodeElement<LookaheadSizeNode>() {
    override fun create(): LookaheadSizeNode = LookaheadSizeNode(preserveBodySize)

    override fun update(node: LookaheadSizeNode) {
        node.preserveBodySize = preserveBodySize
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "measureAtLookaheadSize"
        properties["preserveBodySize"] = preserveBodySize
    }
}

private fun Modifier.measureAtLookaheadWidth(): Modifier =
    this then LookaheadSizeElement(preserveBodySize = false)

private fun Modifier.measureAtLookaheadSize(): Modifier =
    this then LookaheadSizeElement(preserveBodySize = true)

private fun Modifier.expandedWidth(width: FlowOptionExpandedWidth): Modifier = when (width) {
    FlowOptionExpandedWidth.FullWidth -> fillMaxWidth()
    is FlowOptionExpandedWidth.MaxWidth -> widthIn(max = width.maxWidth)
    is FlowOptionExpandedWidth.Adaptive -> widthIn(min = width.minWidth, max = width.maxWidth)
}

@Composable
private fun ExpandablePanelLayout(
    modifier: Modifier,
    wrapWidth: Boolean,
    header: @Composable () -> Unit,
    divider: @Composable () -> Unit = {},
    body: @Composable () -> Unit,
) {
    val measurePolicy = MeasurePolicy { measurables, constraints ->
        val (headerMeasurable, dividerMeasurable) = measurables
        val bodyMeasurable = measurables.getOrNull(2)
        val childConstraints = constraints.copy(minHeight = 0)
        val wrap = wrapWidth && !constraints.hasFixedWidth
        val initialHeader = if (!wrap || constraints.hasBoundedHeight) {
            headerMeasurable.measure(childConstraints)
        } else {
            null
        }
        val body = bodyMeasurable?.measure(
            childConstraints
                .copy(minWidth = if (wrap) 0 else constraints.minWidth)
                .offset(vertical = -(initialHeader?.height ?: 0)),
        )
        val bodyHeight = body?.height ?: 0
        val bodyWidth = body?.takeIf { it.height > 0 }?.width ?: 0
        val header = if (initialHeader != null && (!wrap || initialHeader.width >= bodyWidth)) {
            initialHeader
        } else {
            // The header rows keep their child constraints when only the minimum width grows.
            headerMeasurable.measure(childConstraints.copy(minWidth = maxOf(constraints.minWidth, bodyWidth)))
        }

        val width = constraints.constrainWidth(maxOf(header.width, bodyWidth))
        val height = constraints.constrainHeight(header.height + bodyHeight)
        // The body reserves this space so the divider follows its height animation.
        val dividerHeight = minOf(bodyHeight, height - header.height)
        val divider = if (dividerHeight > 0) {
            dividerMeasurable.measure(Constraints(minWidth = width, maxWidth = width, maxHeight = dividerHeight))
        } else {
            null
        }
        layout(width, height) {
            header.placeRelative(0, 0)
            body?.placeRelative(0, header.height)
            divider?.placeRelative(0, header.height)
        }
    }
    val content: @Composable () -> Unit = {
        header()
        Box(propagateMinConstraints = true) { divider() }
        body()
    }
    if (wrapWidth) {
        // Only a bounded header whose body is wider needs a second measure. The body is measured once.
        @Suppress("DEPRECATION")
        MultiMeasureLayout(modifier, content, measurePolicy)
    } else {
        Layout(content, modifier, measurePolicy)
    }
}

@Composable
private fun FlowOptionPanelDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        modifier = Modifier.padding(horizontal = 14.dp),
    )
}

@Composable
private fun FlowOptionPanelBody(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface, content = content)
    }
}

/**
 * Spaces leading items by [spacing] and pins the trailing item (e.g., chevron) to the end edge
 * when the row is stretched wider than its intrinsic content during collapse/expand animation.
 */
internal class EndAnchoredSpacedArrangement(
    override val spacing: Dp,
) : Arrangement.Horizontal {
    override fun Density.arrange(
        totalSize: Int,
        sizes: IntArray,
        layoutDirection: LayoutDirection,
        outPositions: IntArray,
    ) {
        if (sizes.isEmpty()) return
        val spacingPx = spacing.roundToPx()
        val lastIndex = sizes.lastIndex
        if (layoutDirection == LayoutDirection.Ltr) {
            var cursor = 0
            for (i in 0 until lastIndex) {
                outPositions[i] = cursor
                cursor += sizes[i] + spacingPx
            }
            outPositions[lastIndex] = totalSize - sizes[lastIndex]
        } else {
            var cursor = totalSize
            for (i in 0 until lastIndex) {
                cursor -= sizes[i]
                outPositions[i] = cursor
                cursor -= spacingPx
            }
            outPositions[lastIndex] = 0
        }
    }
}

private val CardHeaderArrangement = EndAnchoredSpacedArrangement(10.dp)

private val TileTitleVerticalCenter = HorizontalAlignmentLine(merger = ::min)

private val VerticalCenterAlignmentBlock: (Measured) -> Int = { it.measuredHeight / 2 }

private class TileTitleVerticalCenterNode : Modifier.Node(), LayoutModifierNode {
    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(
            width = placeable.width,
            height = placeable.height,
            alignmentLines = mapOf(TileTitleVerticalCenter to placeable.height / 2),
        ) {
            placeable.placeRelative(0, 0)
        }
    }
}

private data object TileTitleVerticalCenterElement : ModifierNodeElement<TileTitleVerticalCenterNode>() {
    override fun create(): TileTitleVerticalCenterNode = TileTitleVerticalCenterNode()
    override fun update(node: TileTitleVerticalCenterNode) = Unit
    override fun InspectorInfo.inspectableProperties() {
        name = "provideTileTitleVerticalCenter"
    }
}

private fun Modifier.provideTileTitleVerticalCenter(): Modifier =
    this then TileTitleVerticalCenterElement

/**
 * Color configuration for [FlowOptionSectionHeader].
 */
@Immutable
data class FlowOptionSectionHeaderColors(
    val titleColor: Color,
    val subtitleColor: Color,
    val iconTint: Color,
)

object FlowOptionsDefaults {
    val SectionSpacing: Dp = 24.dp
    val HeaderSpacing: Dp = 10.dp
    val ItemHorizontalSpacing: Dp = 8.dp
    val ItemVerticalSpacing: Dp = 8.dp
    val DrawerTopSpacing: Dp = 2.dp
    val DrawerPointerWidth: Dp = 18.dp
    val DrawerPointerHeight: Dp = 8.dp
    val BringIntoViewPadding: Dp = 16.dp

    val SectionDivider: @Composable () -> Unit = {
        FlowOptionSectionDivider()
    }

    val SectionCard: @Composable (content: @Composable () -> Unit) -> Unit = { content ->
        FlowOptionSectionCard(content = content)
    }

    @Composable
    fun sectionHeaderColors(
        titleColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
        subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        iconTint: Color = titleColor,
    ): FlowOptionSectionHeaderColors = FlowOptionSectionHeaderColors(
        titleColor = titleColor,
        subtitleColor = subtitleColor,
        iconTint = iconTint,
    )

    val BoundsTransform: BoundsTransform = BoundsTransform { _, _ ->
        spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        )
    }
}

/**
 * Default Material 3 hairline divider rendered between sections when using
 * [FlowOptionsSectionStyle.Divider].
 */
@Composable
fun FlowOptionSectionDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = 1.dp,
    color: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
) {
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = thickness,
        color = color,
    )
}

/**
 * Default Material 3 rounded container card wrapping each section when using
 * [FlowOptionsSectionStyle.Card].
 */
@Composable
fun FlowOptionSectionCard(
    modifier: Modifier = Modifier,
    shape: Shape = SectionCardShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    borderColor: Color = Color.Transparent,
    borderWidth: Dp = 0.dp,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = containerColor,
        border = if (borderColor.alpha > 0f && borderWidth >= 0.dp) {
            BorderStroke(borderWidth, borderColor)
        } else {
            null
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
        ) {
            CompositionLocalProvider(
                LocalFlowOptionsSectionStyle provides FlowOptionsSectionStyle.Card,
                content = content,
            )
        }
    }
}

/**
 * Default Material 3 section header for a [FlowOptions] section.
 */
@Composable
fun FlowOptionSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    FlowOptionSectionHeader(
        title = title,
        modifier = modifier,
        subtitle = subtitle,
        icon = icon,
        colors = FlowOptionsDefaults.sectionHeaderColors(),
        trailing = trailing,
    )
}

/**
 * Default Material 3 section header for a [FlowOptions] section with customizable [colors].
 */
@Composable
fun FlowOptionSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    colors: FlowOptionSectionHeaderColors,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.iconTint,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) { heading() },
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.subtitleColor,
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * Model A (`InOrderReflow`) morphing Material 3 preference card: sits compactly in the flow when
 * collapsed, and expands to full width with dynamic height to reveal [expandedContent] when tapped.
 *
 * Animated visual properties (container color, border color, corner radius, chevron rotation) are
 * read by draw and graphics layer modifiers, keeping animated values out of composition.
 */
@Composable
fun FlowOptionCard(
    title: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    valueSummary: String? = null,
    subtitle: String? = null,
    icon: ImageVector? = null,
    compact: Boolean = false,
    enabled: Boolean = true,
    accentColor: Color? = null,
    badge: (@Composable () -> Unit)? = null,
    expandedContent: @Composable () -> Unit,
) {
    FlowOptionCard(
        title = title,
        isExpanded = isExpanded,
        onToggle = onToggle,
        modifier = modifier,
        valueSummary = valueSummary,
        subtitle = subtitle,
        icon = icon,
        compact = compact,
        enabled = enabled,
        accentColor = accentColor,
        badge = badge,
        expandedWidth = FlowOptionExpandedWidth.FullWidth,
        expandedContent = expandedContent,
    )
}

/** An expandable card with a configurable width for its expanded content. */
@Composable
fun FlowOptionCard(
    title: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    valueSummary: String? = null,
    subtitle: String? = null,
    icon: ImageVector? = null,
    compact: Boolean = false,
    enabled: Boolean = true,
    accentColor: Color? = null,
    badge: (@Composable () -> Unit)? = null,
    expandedWidth: FlowOptionExpandedWidth,
    expandedContent: @Composable () -> Unit,
) {
    val wrapWidth = expandedWidth != FlowOptionExpandedWidth.FullWidth
    val colorScheme = MaterialTheme.colorScheme
    val isInSectionCard = LocalFlowOptionsSectionStyle.current == FlowOptionsSectionStyle.Card
    val cornerRadiusState = animateDpAsState(
        targetValue = if (isExpanded) 20.dp else 14.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "FlowOptionCardCornerRadius",
    )
    val containerColorState = animateColorAsState(
        targetValue = when {
            isInSectionCard && isExpanded -> colorScheme.surfaceContainerHighest
            isInSectionCard -> colorScheme.surfaceContainerHigh
            isExpanded -> colorScheme.surfaceContainerHigh
            else -> colorScheme.surfaceContainerLow
        },
        label = "FlowOptionCardContainerColor",
    )
    val expandedBorderColor = accentColor ?: colorScheme.primary.copy(alpha = 0.55f)
    val borderColorState = animateColorAsState(
        targetValue = when {
            isExpanded -> expandedBorderColor
            isInSectionCard -> expandedBorderColor.copy(alpha = 0f)
            else -> colorScheme.outlineVariant.copy(alpha = 0.7f)
        },
        label = "FlowOptionCardBorderColor",
    )
    val chevronRotationState = animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "FlowOptionChevronRotation",
    )
    val iconHaloAlphaState = animateFloatAsState(
        targetValue = if (isExpanded) 0.14f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "FlowOptionIconHaloAlpha",
    )
    val borderWidthDp = if (isExpanded) 1.5.dp else 1.dp
    val clipShape = remember(cornerRadiusState) {
        computedStateOf {
            when (val radius = cornerRadiusState.value) {
                14.dp -> CollapsedTileShape
                20.dp -> ExpandedCardShape
                else -> RoundedCornerShape(radius)
            }
        }
    }
    val verticalPadding = if (compact) 8.dp else 12.dp
    val horizontalPadding = if (compact) 12.dp else 14.dp

    val panelModifier =
        modifier
            .then(if (isExpanded) Modifier.expandedWidth(expandedWidth) else Modifier)
            .semantics { isTraversalGroup = true }
            .graphicsLayer {
                shadowElevation = if (isExpanded) 2.dp.toPx() else 0f
                shape = clipShape.value
                clip = true
            }
            .drawWithCache {
                val strokePx = borderWidthDp.toPx()
                val halfStroke = strokePx / 2f
                val borderTopLeft = Offset(halfStroke, halfStroke)
                val borderSize = Size(
                    (size.width - strokePx).coerceAtLeast(0f),
                    (size.height - strokePx).coerceAtLeast(0f),
                )
                val borderStroke = Stroke(width = strokePx)
                onDrawBehind {
                    val radiusPx = cornerRadiusState.value.toPx()
                    val innerRadiusPx = (radiusPx - halfStroke).coerceAtLeast(0f)
                    drawRoundRect(
                        color = containerColorState.value,
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                    )
                    val borderColor = borderColorState.value
                    if (borderColor.alpha > 0f) {
                        drawRoundRect(
                            color = borderColor,
                            topLeft = borderTopLeft,
                            size = borderSize,
                            cornerRadius = CornerRadius(innerRadiusPx, innerRadiusPx),
                            style = borderStroke,
                        )
                    }
                }
            }
    val header: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .graphicsLayer {
                    shape = clipShape.value
                    clip = true
                }
                .semantics {
                    stateDescription = if (isExpanded) "Expanded" else "Collapsed"
                    if (enabled) {
                        if (isExpanded) {
                            collapse {
                                onToggle()
                                true
                            }
                        } else {
                            expand {
                                onToggle()
                                true
                            }
                        }
                    }
                }
                .clickable(
                    enabled = enabled,
                    onClickLabel = if (isExpanded) "Collapse" else "Expand",
                    role = Role.Button,
                    onClick = onToggle,
                )
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = CardHeaderArrangement,
        ) {
            if (icon != null) {
                val iconTint = accentColor ?: if (isExpanded) {
                    colorScheme.primary
                } else {
                    colorScheme.onSurfaceVariant
                }
                // Keep the leading icon anchored to the title line with a fixed 18.dp layout
                // footprint so neither multi-line expanded subtitles nor early expansion frames
                // shift the icon or clip the title against the trailing chevron.
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier
                        .alignBy(VerticalCenterAlignmentBlock)
                        .size(18.dp)
                        .drawBehind {
                            val haloAlpha = iconHaloAlphaState.value
                            if (haloAlpha > 0f) {
                                drawCircle(
                                    color = iconTint.copy(alpha = haloAlpha),
                                    radius = 14.dp.toPx(),
                                )
                            }
                        },
                )
            }

            Column(
                modifier = Modifier
                    .alignBy(TileTitleVerticalCenter)
                    .then(
                        if (isExpanded) {
                            Modifier
                                .weight(1f, fill = !wrapWidth)
                                .clipToBounds()
                                .measureAtLookaheadWidth()
                        } else {
                            Modifier.weight(1f, fill = false)
                        },
                    ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = title,
                        modifier = (if (badge != null) {
                            Modifier.weight(1f, fill = false)
                        } else {
                            Modifier
                        }).provideTileTitleVerticalCenter(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = if (enabled) {
                            colorScheme.onSurface
                        } else {
                            colorScheme.onSurface.copy(alpha = 0.38f)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (badge != null) {
                        CompositionLocalProvider(LocalContentColor provides colorScheme.onSurface, content = badge)
                    }
                }

                val isShowingSubtitle = isExpanded && !subtitle.isNullOrBlank()
                val secondaryLine = when {
                    isShowingSubtitle -> subtitle
                    !valueSummary.isNullOrBlank() -> valueSummary
                    else -> null
                }
                if (secondaryLine != null) {
                    Text(
                        text = secondaryLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isExpanded) {
                            colorScheme.onSurfaceVariant
                        } else {
                            accentColor ?: colorScheme.primary
                        },
                        maxLines = if (isShowingSubtitle) Int.MAX_VALUE else 1,
                        overflow = if (isShowingSubtitle) TextOverflow.Clip else TextOverflow.Ellipsis,
                    )
                }
            }

            Icon(
                imageVector = FlowOptionIcons.ExpandMore,
                contentDescription = if (isExpanded) "Collapse $title" else "Expand $title",
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .alignBy(VerticalCenterAlignmentBlock)
                    .size(18.dp)
                    .graphicsLayer {
                        rotationZ = chevronRotationState.value
                    },
            )
        }
    }
    val body: @Composable () -> Unit = {
        AnimatedVisibility(
            visible = isExpanded,
            // Keep the reveal anchored while animateBounds changes the card's width.
            enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                expandIn(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    expandFrom = Alignment.TopStart,
                    initialSize = { IntSize(it.width, 0) },
                ),
            exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium)) +
                shrinkOut(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    shrinkTowards = Alignment.TopStart,
                    targetSize = { IntSize(it.width, 0) },
                ),
        ) {
            Column(
                modifier = Modifier
                    .then(if (wrapWidth) Modifier else Modifier.fillMaxWidth())
                    .clipToBounds()
                    .measureAtLookaheadSize(),
            ) {
                if (wrapWidth) {
                    Spacer(Modifier.height(DividerDefaults.Thickness))
                } else {
                    FlowOptionPanelDivider()
                }
                FlowOptionPanelBody(
                    modifier = if (wrapWidth) Modifier else Modifier.fillMaxWidth(),
                    content = expandedContent,
                )
            }
        }
    }

    ExpandablePanelLayout(
        modifier = panelModifier,
        wrapWidth = wrapWidth,
        header = header,
        divider = { if (wrapWidth) FlowOptionPanelDivider() },
        body = body,
    )
}

/**
 * Model C (`RowPreservingDrawer`) anchored tile: stays permanently in its original row while
 * highlighting its selected state when its attached full-width drawer is open beneath the row.
 *
 * Container/border color and chevron rotation are deferred to the Draw phase to avoid per-frame
 * recompositions during transitions.
 */
@Composable
fun FlowOptionDrawerTriggerTile(
    title: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    valueSummary: String? = null,
    icon: ImageVector? = null,
    compact: Boolean = false,
    enabled: Boolean = true,
    accentColor: Color? = null,
    badge: (@Composable () -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isInSectionCard = LocalFlowOptionsSectionStyle.current == FlowOptionsSectionStyle.Card
    val activeAccent = accentColor ?: colorScheme.primary
    val containerColorState = animateColorAsState(
        targetValue = when {
            isInSectionCard && isExpanded -> colorScheme.surfaceContainerHighest
            isInSectionCard -> colorScheme.surfaceContainerHigh
            isExpanded -> activeAccent.copy(alpha = 0.14f)
            else -> colorScheme.surfaceContainerLow
        },
        label = "DrawerTriggerContainerColor",
    )
    val borderColorState = animateColorAsState(
        targetValue = when {
            isExpanded -> activeAccent.copy(alpha = 0.7f)
            isInSectionCard -> activeAccent.copy(alpha = 0f)
            else -> colorScheme.outlineVariant.copy(alpha = 0.7f)
        },
        label = "DrawerTriggerBorderColor",
    )
    val chevronRotationState = animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "DrawerTriggerChevronRotation",
    )
    val borderWidthDp = if (isExpanded) 1.5.dp else 1.dp

    Row(
        modifier = modifier
            .clip(CollapsedTileShape)
            .drawWithCache {
                val radiusPx = 14.dp.toPx()
                val strokePx = borderWidthDp.toPx()
                val halfStroke = strokePx / 2f
                val outerCorner = CornerRadius(radiusPx, radiusPx)
                val innerRadiusPx = (radiusPx - halfStroke).coerceAtLeast(0f)
                val innerCorner = CornerRadius(innerRadiusPx, innerRadiusPx)
                val borderTopLeft = Offset(halfStroke, halfStroke)
                val borderSize = Size(
                    (size.width - strokePx).coerceAtLeast(0f),
                    (size.height - strokePx).coerceAtLeast(0f),
                )
                val borderStroke = Stroke(width = strokePx)
                onDrawBehind {
                    drawRoundRect(
                        color = containerColorState.value,
                        cornerRadius = outerCorner,
                    )
                    val borderColor = borderColorState.value
                    if (borderColor.alpha > 0f) {
                        drawRoundRect(
                            color = borderColor,
                            topLeft = borderTopLeft,
                            size = borderSize,
                            cornerRadius = innerCorner,
                            style = borderStroke,
                        )
                    }
                }
            }
            .semantics {
                stateDescription = if (isExpanded) "Expanded" else "Collapsed"
                if (enabled) {
                    if (isExpanded) {
                        collapse {
                            onToggle()
                            true
                        }
                    } else {
                        expand {
                            onToggle()
                            true
                        }
                    }
                }
            }
            .clickable(
                enabled = enabled,
                onClickLabel = if (isExpanded) "Collapse" else "Expand",
                role = Role.Button,
                onClick = onToggle,
            )
            .padding(
                horizontal = if (compact) 12.dp else 14.dp,
                vertical = if (compact) 8.dp else 12.dp,
            ),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isExpanded) {
                    activeAccent
                } else {
                    accentColor ?: colorScheme.onSurfaceVariant
                },
                modifier = Modifier
                    .alignBy(VerticalCenterAlignmentBlock)
                    .size(18.dp),
            )
        }

        Column(
            modifier = Modifier
                .alignBy(TileTitleVerticalCenter)
                .weight(1f, fill = false),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    modifier = (if (badge != null) Modifier.weight(1f, fill = false) else Modifier)
                        .provideTileTitleVerticalCenter(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) {
                        colorScheme.onSurface
                    } else {
                        colorScheme.onSurface.copy(alpha = 0.38f)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (badge != null) {
                    CompositionLocalProvider(LocalContentColor provides colorScheme.onSurface, content = badge)
                }
            }
            if (!valueSummary.isNullOrBlank()) {
                Text(
                    text = valueSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = activeAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Icon(
            imageVector = FlowOptionIcons.ExpandMore,
            contentDescription = if (isExpanded) "Collapse $title" else "Expand $title",
            tint = if (isExpanded) activeAccent else colorScheme.onSurfaceVariant,
            modifier = Modifier
                .alignBy(VerticalCenterAlignmentBlock)
                .size(18.dp)
                .graphicsLayer {
                    rotationZ = chevronRotationState.value
                },
        )
    }
}

/**
 * Model C (`RowPreservingDrawer`) full-width detail panel drawn as a single continuous rounded
 * container with an upward pointer caret aligned directly beneath its anchor tile.
 *
 * Uses [Modifier.drawWithCache] and [Path.rewind] to cache the stroke and retain internal native
 * path buffers across frames.
 */
@Composable
fun FlowOptionDrawerPanel(
    title: String,
    onCollapse: () -> Unit,
    anchorCenterXProvider: () -> Float?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accentColor: Color? = null,
    badge: (@Composable () -> Unit)? = null,
    pointerWidth: Dp = FlowOptionsDefaults.DrawerPointerWidth,
    pointerHeight: Dp = FlowOptionsDefaults.DrawerPointerHeight,
    cornerRadius: Dp = 20.dp,
    content: @Composable () -> Unit,
) {
    FlowOptionDrawerPanel(
        title = title,
        onCollapse = onCollapse,
        anchorCenterXProvider = anchorCenterXProvider,
        modifier = modifier,
        subtitle = subtitle,
        icon = icon,
        accentColor = accentColor,
        badge = badge,
        pointerWidth = pointerWidth,
        pointerHeight = pointerHeight,
        cornerRadius = cornerRadius,
        expandedWidth = FlowOptionExpandedWidth.FullWidth,
        content = content,
    )
}

/** A drawer panel with a configurable width. */
@Composable
fun FlowOptionDrawerPanel(
    title: String,
    onCollapse: () -> Unit,
    anchorCenterXProvider: () -> Float?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accentColor: Color? = null,
    badge: (@Composable () -> Unit)? = null,
    pointerWidth: Dp = FlowOptionsDefaults.DrawerPointerWidth,
    pointerHeight: Dp = FlowOptionsDefaults.DrawerPointerHeight,
    cornerRadius: Dp = 20.dp,
    expandedWidth: FlowOptionExpandedWidth,
    content: @Composable () -> Unit,
) {
    val wrapWidth = expandedWidth != FlowOptionExpandedWidth.FullWidth
    val colorScheme = MaterialTheme.colorScheme
    val isInSectionCard = LocalFlowOptionsSectionStyle.current == FlowOptionsSectionStyle.Card
    val activeAccent = accentColor ?: colorScheme.primary
    val containerColor = if (isInSectionCard) {
        colorScheme.surfaceContainerHighest
    } else {
        colorScheme.surfaceContainerHigh
    }
    val borderColor = activeAccent.copy(alpha = 0.55f)
    val bodyShape = if (cornerRadius == 20.dp) ExpandedCardShape else remember(cornerRadius) {
        RoundedCornerShape(cornerRadius)
    }
    val cachedPath = remember { Path() }

    val panelModifier =
        modifier
            .expandedWidth(expandedWidth)
            .semantics { isTraversalGroup = true }
            .drawWithCache {
                val strokeWidthPx = 1.5.dp.toPx()
                val stroke = Stroke(width = strokeWidthPx)
                val inset = strokeWidthPx / 2f
                val pointerH = pointerHeight.toPx()
                val bodyTop = pointerH + inset
                val left = inset
                val right = size.width - inset
                val bottom = size.height - inset
                val r = minOf(cornerRadius.toPx(), (bottom - bodyTop) / 2f, (right - left) / 2f)
                    .coerceAtLeast(0f)
                val halfPointerW = minOf(pointerWidth.toPx() / 2f, (right - left) / 2f - r)
                val hasPointer = halfPointerW > 0f && pointerH > 0f
                val minTipX = left + r + halfPointerW
                val maxTipX = (right - r - halfPointerW).coerceAtLeast(minTipX)

                var builtTipX = Float.NaN

                onDrawBehind {
                    if (right <= left || bottom <= bodyTop) return@onDrawBehind
                    val tipX = if (hasPointer) {
                        (anchorCenterXProvider() ?: (size.width / 2f)).coerceIn(minTipX, maxTipX)
                    } else {
                        0f
                    }

                    if (tipX != builtTipX) {
                        builtTipX = tipX
                        cachedPath.rewind()
                        cachedPath.moveTo(left + r, bodyTop)
                        if (hasPointer) {
                            cachedPath.lineTo(tipX - halfPointerW, bodyTop)
                            cachedPath.lineTo(tipX, inset)
                            cachedPath.lineTo(tipX + halfPointerW, bodyTop)
                        }
                        cachedPath.lineTo(right - r, bodyTop)
                        cachedPath.arcTo(
                            rect = Rect(right - 2 * r, bodyTop, right, bodyTop + 2 * r),
                            startAngleDegrees = -90f,
                            sweepAngleDegrees = 90f,
                            forceMoveTo = false,
                        )
                        cachedPath.lineTo(right, bottom - r)
                        cachedPath.arcTo(
                            rect = Rect(right - 2 * r, bottom - 2 * r, right, bottom),
                            startAngleDegrees = 0f,
                            sweepAngleDegrees = 90f,
                            forceMoveTo = false,
                        )
                        cachedPath.lineTo(left + r, bottom)
                        cachedPath.arcTo(
                            rect = Rect(left, bottom - 2 * r, left + 2 * r, bottom),
                            startAngleDegrees = 90f,
                            sweepAngleDegrees = 90f,
                            forceMoveTo = false,
                        )
                        cachedPath.lineTo(left, bodyTop + r)
                        cachedPath.arcTo(
                            rect = Rect(left, bodyTop, left + 2 * r, bodyTop + 2 * r),
                            startAngleDegrees = 180f,
                            sweepAngleDegrees = 90f,
                            forceMoveTo = false,
                        )
                        cachedPath.close()
                    }

                    drawPath(path = cachedPath, color = containerColor)
                    drawPath(path = cachedPath, color = borderColor, style = stroke)
                }
            }
            .padding(top = pointerHeight)
            .clip(bodyShape)
    val header: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (wrapWidth) CardHeaderArrangement else Arrangement.spacedBy(10.dp),
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .drawBehind {
                            drawCircle(color = activeAccent.copy(alpha = 0.14f))
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = activeAccent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f, fill = !wrapWidth)) {
                Text(
                    text = title,
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }

            val closeButton: @Composable (Modifier) -> Unit = { buttonModifier ->
                IconButton(onClick = onCollapse, modifier = buttonModifier.size(36.dp)) {
                    Icon(
                        imageVector = FlowOptionIcons.Close,
                        contentDescription = "Close $title",
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (wrapWidth && badge != null) {
                Row(
                    modifier = Modifier.align(Alignment.Top),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CompositionLocalProvider(LocalContentColor provides colorScheme.onSurface, content = badge)
                    closeButton(Modifier)
                }
            } else {
                if (badge != null) {
                    CompositionLocalProvider(LocalContentColor provides colorScheme.onSurface, content = badge)
                }
                closeButton(Modifier.align(Alignment.Top))
            }
        }
    }

    ExpandablePanelLayout(
        modifier = panelModifier,
        wrapWidth = wrapWidth,
        header = header,
        divider = { FlowOptionPanelDivider() },
        body = {
            FlowOptionPanelBody(
                modifier = Modifier
                    .then(if (wrapWidth) Modifier else Modifier.fillMaxWidth())
                    .padding(top = DividerDefaults.Thickness),
                content = content,
            )
        },
    )
}

/**
 * Compact inline toggle preference tile for quick boolean options that don't require expansion.
 * Container and border colors animate directly in the Draw phase with zero per-frame recompositions.
 */
@Composable
fun FlowOptionToggleTile(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    compact: Boolean = false,
    enabled: Boolean = true,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isInSectionCard = LocalFlowOptionsSectionStyle.current == FlowOptionsSectionStyle.Card
    val containerColorState = animateColorAsState(
        targetValue = when {
            checked -> colorScheme.primaryContainer
            isInSectionCard -> colorScheme.surfaceContainerHigh
            else -> colorScheme.surfaceContainerLow
        },
        label = "FlowOptionToggleContainerColor",
    )
    val borderColorState = animateColorAsState(
        targetValue = when {
            isInSectionCard -> Color.Transparent
            checked -> colorScheme.primary.copy(alpha = 0.45f)
            else -> colorScheme.outlineVariant.copy(alpha = 0.7f)
        },
        label = "FlowOptionToggleBorderColor",
    )
    val checkProgressState = animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "FlowOptionToggleCheckProgress",
    )
    val contentColor = if (checked) {
        colorScheme.onPrimaryContainer
    } else {
        colorScheme.onSurface
    }

    Row(
        modifier = modifier
            .clip(CollapsedTileShape)
            .drawWithCache {
                val radiusPx = 14.dp.toPx()
                val strokePx = 1.dp.toPx()
                val halfStroke = strokePx / 2f
                val outerCorner = CornerRadius(radiusPx, radiusPx)
                val innerRadiusPx = (radiusPx - halfStroke).coerceAtLeast(0f)
                val innerCorner = CornerRadius(innerRadiusPx, innerRadiusPx)
                val borderTopLeft = Offset(halfStroke, halfStroke)
                val borderSize = Size(
                    (size.width - strokePx).coerceAtLeast(0f),
                    (size.height - strokePx).coerceAtLeast(0f),
                )
                val borderStroke = Stroke(width = strokePx)
                onDrawBehind {
                    drawRoundRect(
                        color = containerColorState.value,
                        cornerRadius = outerCorner,
                    )
                    val borderColor = borderColorState.value
                    if (borderColor.alpha > 0f) {
                        drawRoundRect(
                            color = borderColor,
                            topLeft = borderTopLeft,
                            size = borderSize,
                            cornerRadius = innerCorner,
                            style = borderStroke,
                        )
                    }
                }
            }
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(
                horizontal = if (compact) 12.dp else 14.dp,
                vertical = if (compact) 8.dp else 12.dp,
            ),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) {
                    colorScheme.primary
                } else {
                    colorScheme.onSurfaceVariant
                },
                modifier = Modifier
                    .alignBy(VerticalCenterAlignmentBlock)
                    .size(18.dp),
            )
        }

        Column(
            modifier = Modifier
                .alignBy(TileTitleVerticalCenter)
                .weight(1f, fill = false),
        ) {
            Text(
                text = title,
                modifier = Modifier.provideTileTitleVerticalCenter(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (checked) "On" else "Off",
                style = MaterialTheme.typography.bodySmall,
                color = if (checked) {
                    colorScheme.primary
                } else {
                    colorScheme.onSurfaceVariant
                },
            )
        }

        // Always reserve the 18.dp indicator slot so toggling checked state never steals width
        // from the title or shifts sibling tiles horizontally in the flow row.
        Box(
            modifier = Modifier
                .alignBy(VerticalCenterAlignmentBlock)
                .size(18.dp)
                .drawWithCache {
                    val strokePx = 1.5.dp.toPx()
                    val ringStroke = Stroke(width = strokePx)
                    val ringRadius = (size.minDimension - strokePx) / 2f
                    val fillRadius = size.minDimension / 2f
                    onDrawBehind {
                        val progress = checkProgressState.value.coerceIn(0f, 1f)
                        if (progress < 1f) {
                            drawCircle(
                                color = colorScheme.outlineVariant.copy(alpha = (1f - progress) * 0.85f),
                                radius = ringRadius,
                                style = ringStroke,
                            )
                        }
                        if (progress > 0f) {
                            drawCircle(
                                color = colorScheme.primary.copy(alpha = progress),
                                radius = fillRadius * (0.6f + 0.4f * progress),
                            )
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = FlowOptionIcons.Check,
                contentDescription = null,
                tint = colorScheme.onPrimary,
                modifier = Modifier
                    .size(12.dp)
                    .graphicsLayer {
                        val progress = checkProgressState.value.coerceIn(0f, 1f)
                        alpha = progress
                        val scale = 0.6f + 0.4f * progress
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }
    }
}

/**
 * Compact clickable action tile for non-expandable actions inside a flow options section.
 */
@Composable
fun FlowOptionActionTile(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    compact: Boolean = false,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isInSectionCard = LocalFlowOptionsSectionStyle.current == FlowOptionsSectionStyle.Card
    val containerColor = when {
        destructive -> colorScheme.errorContainer.copy(alpha = 0.45f)
        isInSectionCard -> colorScheme.surfaceContainerHigh
        else -> colorScheme.surfaceContainerLow
    }
    val border = if (isInSectionCard) {
        null
    } else {
        val borderColor = if (destructive) {
            colorScheme.error.copy(alpha = 0.4f)
        } else {
            colorScheme.outlineVariant.copy(alpha = 0.7f)
        }
        BorderStroke(1.dp, borderColor)
    }
    val tint = if (destructive) {
        colorScheme.error
    } else {
        colorScheme.onSurface
    }

    Surface(
        modifier = modifier,
        shape = CollapsedTileShape,
        color = containerColor,
        border = border,
    ) {
        Row(
            modifier = Modifier
                .clip(CollapsedTileShape)
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(
                    horizontal = if (compact) 12.dp else 14.dp,
                    vertical = if (compact) 8.dp else 12.dp,
                ),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier
                        .alignBy(VerticalCenterAlignmentBlock)
                        .size(18.dp),
                )
            }
            Column(modifier = Modifier.alignBy(TileTitleVerticalCenter)) {
                Text(
                    text = title,
                    modifier = Modifier.provideTileTitleVerticalCenter(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (destructive) {
                            colorScheme.onErrorContainer
                        } else {
                            colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
