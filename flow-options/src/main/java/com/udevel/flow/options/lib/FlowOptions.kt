package com.udevel.flow.options.lib

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.animateBounds
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.fastForEachIndexed
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.exp
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay

/**
 * Scope passed to an item inside a [FlowOptions] section so it can inspect or mutate its own
 * expansion state.
 */
@Stable
interface FlowOptionItemScope {
    val isExpanded: Boolean
    fun toggle()
    fun expand()
    fun collapse()
}

private class FlowOptionItemScopeImpl(
    private val itemKey: Any,
    private val state: FlowOptionsState,
) : FlowOptionItemScope {
    override val isExpanded: Boolean by computedStateOf {
        state.isExpanded(itemKey)
    }

    override fun toggle() = state.toggle(itemKey)
    override fun expand() = state.expand(itemKey)
    override fun collapse() = state.collapse(itemKey)
}

internal data class FlowOptionItemDefinition(
    val key: Any,
    val forceFullWidth: Boolean,
    val expandedWidth: FlowOptionExpandedWidth = FlowOptionExpandedWidth.FullWidth,
    val reflowContent: @Composable FlowOptionItemScope.() -> Unit,
    val drawerTileContent: @Composable FlowOptionItemScope.() -> Unit,
    val drawerPanelContent: (@Composable FlowOptionItemScope.(anchorCenterXProvider: () -> Float?) -> Unit)? = null,
)

internal data class FlowOptionSectionDefinition(
    val key: Any,
    val header: (@Composable () -> Unit)?,
    val items: List<FlowOptionItemDefinition>,
)

@DslMarker
annotation class FlowOptionsDsl

/**
 * DSL scope for declaring items inside a section of [FlowOptions].
 *
 * Use item keys with stable equality and hash codes. An item key must be unique across all
 * sections of this [FlowOptions], since expansion state is shared across those sections.
 * Use a saveable key such as a String to restore expansion after recreation.
 */
@FlowOptionsDsl
interface FlowOptionSectionScope {
    /**
     * Adds a custom flow item.
     *
     * In [FlowOptionsExpansionStyle.InOrderReflow], [content] is rendered directly and expands to
     * full width whenever [FlowOptionItemScope.isExpanded] or [fullWidth] is true.
     *
     * In [FlowOptionsExpansionStyle.RowPreservingDrawer], [content] stays anchored in its row, and
     * if [drawerContent] is provided it opens as a full-width panel beneath that row when expanded.
     */
    fun item(
        key: Any,
        fullWidth: Boolean = false,
        drawerContent: (@Composable FlowOptionItemScope.(anchorCenterXProvider: () -> Float?) -> Unit)? = null,
        content: @Composable FlowOptionItemScope.() -> Unit,
    )

    /**
     * Convenience Material 3 expandable option that automatically adapts to both
     * [FlowOptionsExpansionStyle.InOrderReflow] and [FlowOptionsExpansionStyle.RowPreservingDrawer].
     */
    fun expandableOption(
        key: Any,
        title: String,
        valueSummary: String? = null,
        subtitle: String? = null,
        icon: ImageVector? = null,
        compact: Boolean = false,
        enabled: Boolean = true,
        accentColor: Color? = null,
        badge: (@Composable () -> Unit)? = null,
        expandedContent: @Composable FlowOptionItemScope.() -> Unit,
    ) {
        addExpandableOption(
            key = key,
            title = title,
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

    /** Adds an expandable option with a width policy for its expanded content. */
    fun expandableOption(
        key: Any,
        title: String,
        valueSummary: String? = null,
        subtitle: String? = null,
        icon: ImageVector? = null,
        compact: Boolean = false,
        enabled: Boolean = true,
        accentColor: Color? = null,
        badge: (@Composable () -> Unit)? = null,
        expandedWidth: FlowOptionExpandedWidth,
        expandedContent: @Composable FlowOptionItemScope.() -> Unit,
    ) {
        addExpandableOption(
            key = key,
            title = title,
            valueSummary = valueSummary,
            subtitle = subtitle,
            icon = icon,
            compact = compact,
            enabled = enabled,
            accentColor = accentColor,
            badge = badge,
            expandedWidth = expandedWidth,
            expandedContent = expandedContent,
        )
    }

    /**
     * Adds an expandable option with a custom [tile] and [expandedContent]. Each slot lays out
     * its children vertically.
     *
     * In [FlowOptionsExpansionStyle.InOrderReflow] the expanded item spans a row, with
     * [expandedContent] below [tile]. In [FlowOptionsExpansionStyle.RowPreservingDrawer] the
     * [tile] stays in its original row and [expandedContent] appears in a drawer below that row.
     * Wire the tile to [FlowOptionItemScope.toggle] to let users open and close the option.
     */
    fun expandableOption(
        key: Any,
        tile: @Composable FlowOptionItemScope.() -> Unit,
        expandedContent: @Composable FlowOptionItemScope.() -> Unit,
    ) {
        addExpandableOption(
            key = key,
            reflowContent = {
                Column {
                    tile()
                    if (isExpanded) expandedContent()
                }
            },
            drawerTileContent = { Column { tile() } },
            drawerPanelContent = { Column { expandedContent() } },
        )
    }

    /**
     * Convenience Material 3 quick inline toggle option.
     */
    fun toggleOption(
        key: Any,
        title: String,
        checked: Boolean,
        onCheckedChange: (Boolean) -> Unit,
        icon: ImageVector? = null,
        compact: Boolean = false,
        enabled: Boolean = true,
    ) {
        item(key = key) {
            FlowOptionToggleTile(
                title = title,
                checked = checked,
                onCheckedChange = onCheckedChange,
                icon = icon,
                compact = compact,
                enabled = enabled,
            )
        }
    }

    /**
     * Convenience Material 3 clickable action option.
     */
    fun actionOption(
        key: Any,
        title: String,
        onClick: () -> Unit,
        subtitle: String? = null,
        icon: ImageVector? = null,
        compact: Boolean = false,
        enabled: Boolean = true,
        destructive: Boolean = false,
    ) {
        item(key = key) {
            FlowOptionActionTile(
                title = title,
                onClick = onClick,
                subtitle = subtitle,
                icon = icon,
                compact = compact,
                enabled = enabled,
                destructive = destructive,
            )
        }
    }
}

private fun FlowOptionSectionScope.addExpandableOption(
    key: Any,
    title: String,
    valueSummary: String?,
    subtitle: String?,
    icon: ImageVector?,
    compact: Boolean,
    enabled: Boolean,
    accentColor: Color?,
    badge: (@Composable () -> Unit)?,
    expandedWidth: FlowOptionExpandedWidth,
    expandedContent: @Composable FlowOptionItemScope.() -> Unit,
) {
    addExpandableOption(
        key = key,
        expandedWidth = expandedWidth,
        reflowContent = {
            FlowOptionCard(
                title = title,
                isExpanded = isExpanded,
                onToggle = ::toggle,
                valueSummary = valueSummary,
                subtitle = subtitle,
                icon = icon,
                compact = compact,
                enabled = enabled,
                accentColor = accentColor,
                badge = badge,
                expandedWidth = expandedWidth,
                expandedContent = { expandedContent() },
            )
        },
        drawerTileContent = {
            FlowOptionDrawerTriggerTile(
                title = title,
                isExpanded = isExpanded,
                onToggle = ::toggle,
                valueSummary = valueSummary,
                icon = icon,
                compact = compact,
                enabled = enabled,
                accentColor = accentColor,
                badge = badge,
            )
        },
        drawerPanelContent = { anchorCenterXProvider ->
            FlowOptionDrawerPanel(
                title = title,
                onCollapse = ::collapse,
                anchorCenterXProvider = anchorCenterXProvider,
                subtitle = subtitle,
                icon = icon,
                accentColor = accentColor,
                badge = badge,
                expandedWidth = expandedWidth,
                content = { expandedContent() },
            )
        },
    )
}

private fun FlowOptionSectionScope.addExpandableOption(
    key: Any,
    expandedWidth: FlowOptionExpandedWidth = FlowOptionExpandedWidth.FullWidth,
    reflowContent: @Composable FlowOptionItemScope.() -> Unit,
    drawerTileContent: @Composable FlowOptionItemScope.() -> Unit,
    drawerPanelContent: @Composable FlowOptionItemScope.(anchorCenterXProvider: () -> Float?) -> Unit,
) {
    if (this is FlowOptionSectionScopeImpl) {
        items += FlowOptionItemDefinition(
            key = key,
            forceFullWidth = false,
            expandedWidth = expandedWidth,
            reflowContent = reflowContent,
            drawerTileContent = drawerTileContent,
            drawerPanelContent = drawerPanelContent,
        )
    } else {
        item(key = key, content = reflowContent)
    }
}

/**
 * DSL scope for declaring sections inside [FlowOptions].
 *
 * Use section keys with stable equality and hash codes. A section key must be unique among
 * sibling sections. Section keys and item keys have separate namespaces.
 */
@FlowOptionsDsl
interface FlowOptionsScope {
    fun section(
        key: Any,
        header: (@Composable () -> Unit)? = null,
        content: FlowOptionSectionScope.() -> Unit,
    )

    fun section(
        key: Any,
        title: String,
        subtitle: String? = null,
        icon: ImageVector? = null,
        trailing: (@Composable () -> Unit)? = null,
        content: FlowOptionSectionScope.() -> Unit,
    ) {
        section(
            key = key,
            header = {
                FlowOptionSectionHeader(
                    title = title,
                    subtitle = subtitle,
                    icon = icon,
                    trailing = trailing,
                )
            },
            content = content,
        )
    }
}

private class FlowOptionSectionScopeImpl : FlowOptionSectionScope {
    val items = mutableListOf<FlowOptionItemDefinition>()

    override fun item(
        key: Any,
        fullWidth: Boolean,
        drawerContent: (@Composable FlowOptionItemScope.(anchorCenterXProvider: () -> Float?) -> Unit)?,
        content: @Composable FlowOptionItemScope.() -> Unit,
    ) {
        items += FlowOptionItemDefinition(
            key = key,
            forceFullWidth = fullWidth,
            reflowContent = content,
            drawerTileContent = content,
            drawerPanelContent = drawerContent,
        )
    }
}

internal fun buildFlowOptionSections(
    content: FlowOptionsScope.() -> Unit,
): List<FlowOptionSectionDefinition> {
    val sections = FlowOptionsScopeImpl().apply(content).sections
    val sectionKeys = HashSet<Any>(sections.size)
    val itemSections = HashMap<Any, Any>()
    for (section in sections) {
        require(sectionKeys.add(section.key)) {
            "Duplicate FlowOptions section key '${section.key}'."
        }
        for (item in section.items) {
            val previousSection = itemSections.put(item.key, section.key)
            require(previousSection == null) {
                "Duplicate FlowOptions item key '${item.key}' in sections '$previousSection' and '${section.key}'."
            }
        }
    }
    return sections
}

private class FlowOptionsScopeImpl : FlowOptionsScope {
    val sections = mutableListOf<FlowOptionSectionDefinition>()

    override fun section(
        key: Any,
        header: (@Composable () -> Unit)?,
        content: FlowOptionSectionScope.() -> Unit,
    ) {
        val sectionScope = FlowOptionSectionScopeImpl().apply(content)
        sections += FlowOptionSectionDefinition(
            key = key,
            header = header,
            items = sectionScope.items.toList(),
        )
    }
}

// ── On-demand LayoutCoordinates lookup via Modifier.Node (zero onGloballyPositioned callbacks) ───────

@Stable
private class OnDemandCoordinatesRef {
    var node: OnDemandCoordinatesNode? = null

    fun currentCoordinates(): LayoutCoordinates? {
        val attachedNode = node ?: return null
        if (!attachedNode.isAttached) return null
        return attachedNode.requireLayoutCoordinates().takeIf { it.isAttached }
    }

    fun currentSize(): IntSize = currentCoordinates()?.size ?: IntSize.Zero
}

private class OnDemandCoordinatesNode(
    var ref: OnDemandCoordinatesRef,
) : Modifier.Node() {
    override fun onAttach() {
        ref.node = this
    }

    override fun onDetach() {
        if (ref.node === this) {
            ref.node = null
        }
    }
}

private data class OnDemandCoordinatesElement(
    val ref: OnDemandCoordinatesRef,
) : ModifierNodeElement<OnDemandCoordinatesNode>() {
    override fun create(): OnDemandCoordinatesNode = OnDemandCoordinatesNode(ref)

    override fun update(node: OnDemandCoordinatesNode) {
        if (node.ref !== ref) {
            if (node.ref.node === node) {
                node.ref.node = null
            }
            node.ref = ref
            if (node.isAttached) {
                ref.node = node
            }
        }
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "onDemandCoordinates"
    }
}

private fun Modifier.trackCoordinatesOnDemand(ref: OnDemandCoordinatesRef): Modifier =
    this then OnDemandCoordinatesElement(ref)

/**
 * Displays a wrapping flow with reusable [layout] settings.
 *
 * [sectionDivider] is used between sections by default. Use [sectionCard] with
 * [FlowOptionsSectionStyle.Card] to wrap each section. When [scrollable] is true, this
 * container uses the supplied [scrollState] or remembers its own.
 */
@Composable
fun FlowOptions(
    layout: FlowOptionsLayout,
    modifier: Modifier = Modifier,
    state: FlowOptionsState = rememberFlowOptionsState(),
    expansionStyle: FlowOptionsExpansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
    sectionStyle: FlowOptionsSectionStyle = FlowOptionsSectionStyle.Divider,
    sectionDivider: @Composable () -> Unit = FlowOptionsDefaults.SectionDivider,
    sectionCard: @Composable (content: @Composable () -> Unit) -> Unit = FlowOptionsDefaults.SectionCard,
    scrollable: Boolean = true,
    scrollState: ScrollState? = null,
    autoBringIntoView: Boolean = true,
    bringIntoViewPadding: Dp = FlowOptionsDefaults.BringIntoViewPadding,
    boundsTransform: BoundsTransform = FlowOptionsDefaults.BoundsTransform,
    content: FlowOptionsScope.() -> Unit,
) {
    FlowOptions(
        modifier = modifier,
        state = state,
        expansionStyle = expansionStyle,
        autoBringIntoView = autoBringIntoView,
        bringIntoViewPadding = bringIntoViewPadding,
        contentPadding = layout.contentPadding,
        sectionSpacing = layout.sectionSpacing,
        headerSpacing = layout.headerSpacing,
        itemHorizontalSpacing = layout.itemHorizontalSpacing,
        itemVerticalSpacing = layout.itemVerticalSpacing,
        drawerTopSpacing = layout.drawerTopSpacing,
        itemVerticalAlignment = layout.itemVerticalAlignment,
        boundsTransform = boundsTransform,
        scrollable = scrollable,
        scrollState = scrollState,
        sectionStyle = sectionStyle,
        sectionDivider = sectionDivider,
        sectionCard = sectionCard,
        content = content,
    )
}

/** Displays options in a wrapping flow, with an internal scroll state when [scrollable] is `true`. */
@Composable
fun FlowOptions(
    modifier: Modifier = Modifier,
    state: FlowOptionsState = rememberFlowOptionsState(),
    expansionStyle: FlowOptionsExpansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
    autoBringIntoView: Boolean = true,
    bringIntoViewPadding: Dp = FlowOptionsDefaults.BringIntoViewPadding,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    sectionSpacing: Dp = FlowOptionsDefaults.SectionSpacing,
    headerSpacing: Dp = FlowOptionsDefaults.HeaderSpacing,
    itemHorizontalSpacing: Dp = FlowOptionsDefaults.ItemHorizontalSpacing,
    itemVerticalSpacing: Dp = FlowOptionsDefaults.ItemVerticalSpacing,
    drawerTopSpacing: Dp = FlowOptionsDefaults.DrawerTopSpacing,
    itemVerticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    boundsTransform: BoundsTransform = FlowOptionsDefaults.BoundsTransform,
    scrollable: Boolean = true,
    content: FlowOptionsScope.() -> Unit,
) {
    FlowOptions(
        modifier = modifier,
        state = state,
        expansionStyle = expansionStyle,
        autoBringIntoView = autoBringIntoView,
        bringIntoViewPadding = bringIntoViewPadding,
        contentPadding = contentPadding,
        sectionSpacing = sectionSpacing,
        headerSpacing = headerSpacing,
        itemHorizontalSpacing = itemHorizontalSpacing,
        itemVerticalSpacing = itemVerticalSpacing,
        drawerTopSpacing = drawerTopSpacing,
        itemVerticalAlignment = itemVerticalAlignment,
        boundsTransform = boundsTransform,
        scrollable = scrollable,
        scrollState = null,
        sectionStyle = FlowOptionsSectionStyle.Divider,
        sectionDivider = FlowOptionsDefaults.SectionDivider,
        sectionCard = FlowOptionsDefaults.SectionCard,
        content = content,
    )
}

/**
 * Displays options in a wrapping flow using an optional caller-owned [scrollState] when
 * [scrollable] is `true`.
 */
@Composable
fun FlowOptions(
    modifier: Modifier = Modifier,
    state: FlowOptionsState = rememberFlowOptionsState(),
    expansionStyle: FlowOptionsExpansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
    autoBringIntoView: Boolean = true,
    bringIntoViewPadding: Dp = FlowOptionsDefaults.BringIntoViewPadding,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    sectionSpacing: Dp = FlowOptionsDefaults.SectionSpacing,
    headerSpacing: Dp = FlowOptionsDefaults.HeaderSpacing,
    itemHorizontalSpacing: Dp = FlowOptionsDefaults.ItemHorizontalSpacing,
    itemVerticalSpacing: Dp = FlowOptionsDefaults.ItemVerticalSpacing,
    drawerTopSpacing: Dp = FlowOptionsDefaults.DrawerTopSpacing,
    itemVerticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    boundsTransform: BoundsTransform = FlowOptionsDefaults.BoundsTransform,
    scrollable: Boolean = true,
    scrollState: ScrollState?,
    content: FlowOptionsScope.() -> Unit,
) {
    FlowOptions(
        modifier = modifier,
        state = state,
        expansionStyle = expansionStyle,
        autoBringIntoView = autoBringIntoView,
        bringIntoViewPadding = bringIntoViewPadding,
        contentPadding = contentPadding,
        sectionSpacing = sectionSpacing,
        headerSpacing = headerSpacing,
        itemHorizontalSpacing = itemHorizontalSpacing,
        itemVerticalSpacing = itemVerticalSpacing,
        drawerTopSpacing = drawerTopSpacing,
        itemVerticalAlignment = itemVerticalAlignment,
        boundsTransform = boundsTransform,
        scrollable = scrollable,
        scrollState = scrollState,
        sectionStyle = FlowOptionsSectionStyle.Divider,
        sectionDivider = FlowOptionsDefaults.SectionDivider,
        sectionCard = FlowOptionsDefaults.SectionCard,
        content = content,
    )
}

/**
 * A preferences / options container organized into sections with headers, where option items are
 * laid out in a wrapping flow and expand smoothly to full width (with dynamic height) when tapped.
 *
 * Supports both [FlowOptionsExpansionStyle.InOrderReflow] (Model A) and
 * [FlowOptionsExpansionStyle.RowPreservingDrawer] (Model C), with continuous frame-synced
 * auto bring-into-view when an item expands near the edge of the viewport.
 *
 * @param scrollState Optional [ScrollState] used when [scrollable] is `true`, allowing callers to
 *   observe scroll position or programmatically scroll the container (while keeping continuous
 *   frame-synced auto bring-into-view). When `null` and [scrollable] is `true`, an internal
 *   saveable [ScrollState] is remembered automatically. Ignored when [scrollable] is `false`.
 * @param scrollable Whether [FlowOptions] manages its own vertical scrolling. Set to `false` when
 *   embedding inside an external scrollable container such as a `LazyColumn` or parent
 *   `verticalScroll` column.
 * @param sectionStyle Controls visual separation between sections ([FlowOptionsSectionStyle.None],
 *   [FlowOptionsSectionStyle.Divider], or [FlowOptionsSectionStyle.Card]).
 * @param sectionDivider Composable rendered between adjacent sections when [sectionStyle] is
 *   [FlowOptionsSectionStyle.Divider].
 * @param sectionCard Container composable wrapping each section when [sectionStyle] is
 *   [FlowOptionsSectionStyle.Card].
 */
@Composable
fun FlowOptions(
    modifier: Modifier = Modifier,
    state: FlowOptionsState = rememberFlowOptionsState(),
    expansionStyle: FlowOptionsExpansionStyle = FlowOptionsExpansionStyle.InOrderReflow,
    autoBringIntoView: Boolean = true,
    bringIntoViewPadding: Dp = FlowOptionsDefaults.BringIntoViewPadding,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    sectionSpacing: Dp = FlowOptionsDefaults.SectionSpacing,
    headerSpacing: Dp = FlowOptionsDefaults.HeaderSpacing,
    itemHorizontalSpacing: Dp = FlowOptionsDefaults.ItemHorizontalSpacing,
    itemVerticalSpacing: Dp = FlowOptionsDefaults.ItemVerticalSpacing,
    drawerTopSpacing: Dp = FlowOptionsDefaults.DrawerTopSpacing,
    itemVerticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    boundsTransform: BoundsTransform = FlowOptionsDefaults.BoundsTransform,
    scrollable: Boolean = true,
    scrollState: ScrollState? = null,
    sectionStyle: FlowOptionsSectionStyle,
    sectionDivider: @Composable () -> Unit = FlowOptionsDefaults.SectionDivider,
    sectionCard: @Composable (content: @Composable () -> Unit) -> Unit = FlowOptionsDefaults.SectionCard,
    content: FlowOptionsScope.() -> Unit,
) {
    val parentOption = LocalParentFlowOption.current
    DisposableEffect(parentOption, state) {
        if (parentOption == null || parentOption.state === state) {
            state.removeInactiveParentLinks()
            onDispose { }
        } else {
            parentOption.state.registerChildState(parentOption.itemKey, state)
            onDispose {
                parentOption.state.unregisterChildState(parentOption.itemKey, state)
            }
        }
    }

    val sections = buildFlowOptionSections(content)
    val density = LocalDensity.current
    val bringIntoViewPaddingPx = with(density) { bringIntoViewPadding.toPx() }

    val resolvedScrollState = if (scrollable) {
        scrollState ?: rememberScrollState()
    } else {
        null
    }
    val viewportRef = remember { OnDemandCoordinatesRef() }

    val scrollModifier = if (resolvedScrollState != null) {
        Modifier
            .trackCoordinatesOnDemand(viewportRef)
            .verticalScroll(resolvedScrollState)
    } else {
        Modifier
    }

    CompositionLocalProvider(LocalFlowOptionsSectionStyle provides sectionStyle) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .then(scrollModifier),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(
                    if (sectionStyle == FlowOptionsSectionStyle.Divider) {
                        sectionSpacing / 2
                    } else {
                        sectionSpacing
                    },
                ),
            ) {
                sections.fastForEachIndexed { index, section ->
                    key(section.key) {
                        if (index > 0 && sectionStyle == FlowOptionsSectionStyle.Divider) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                sectionDivider()
                            }
                        }

                        // Keep the section subtree in movable content so switching between Card
                        // and None/Divider preserves remembered item and nested-layout state.
                        val movableSectionBody = remember(viewportRef) {
                            movableContentOf<FlowOptionSectionRenderParams> { params ->
                                FlowOptionSectionBody(
                                    params = params,
                                    viewportRef = viewportRef,
                                )
                            }
                        }
                        val sectionParams = FlowOptionSectionRenderParams(
                            section = section,
                            state = state,
                            expansionStyle = expansionStyle,
                            headerSpacing = headerSpacing,
                            itemHorizontalSpacing = itemHorizontalSpacing,
                            itemVerticalSpacing = itemVerticalSpacing,
                            drawerTopSpacing = drawerTopSpacing,
                            itemVerticalAlignment = itemVerticalAlignment,
                            boundsTransform = boundsTransform,
                            autoBringIntoView = autoBringIntoView,
                            resolvedScrollState = resolvedScrollState,
                            bringIntoViewPaddingPx = bringIntoViewPaddingPx,
                        )

                        if (sectionStyle == FlowOptionsSectionStyle.Card) {
                            sectionCard {
                                movableSectionBody(sectionParams)
                            }
                        } else {
                            movableSectionBody(sectionParams)
                        }
                    }
                }
            }
        }
    }
}

private data class FlowOptionSectionRenderParams(
    val section: FlowOptionSectionDefinition,
    val state: FlowOptionsState,
    val expansionStyle: FlowOptionsExpansionStyle,
    val headerSpacing: Dp,
    val itemHorizontalSpacing: Dp,
    val itemVerticalSpacing: Dp,
    val drawerTopSpacing: Dp,
    val itemVerticalAlignment: Alignment.Vertical,
    val boundsTransform: BoundsTransform,
    val autoBringIntoView: Boolean,
    val resolvedScrollState: ScrollState?,
    val bringIntoViewPaddingPx: Float,
)

@Composable
private fun FlowOptionSectionBody(
    params: FlowOptionSectionRenderParams,
    viewportRef: OnDemandCoordinatesRef,
) {
    val section = params.section
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(params.headerSpacing),
    ) {
        if (section.header != null) {
            Box(modifier = Modifier.fillMaxWidth()) {
                section.header.invoke()
            }
        }

        when (params.expansionStyle) {
            FlowOptionsExpansionStyle.InOrderReflow -> {
                // Scope LookaheadScope per section so sibling sections glide rigidly with the
                // outer Column's animated heights instead of starting an independent animateBounds
                // pass that lags behind their section card or header.
                LookaheadScope {
                    val lookaheadScopeRef = remember { OnDemandCoordinatesRef() }
                    FlowOptionsFlowLayout(
                        modifier = Modifier
                            .fillMaxWidth()
                            .trackCoordinatesOnDemand(lookaheadScopeRef)
                            .animateFlowApproachHeight(params.boundsTransform),
                        horizontalSpacing = params.itemHorizontalSpacing,
                        verticalSpacing = params.itemVerticalSpacing,
                        verticalAlignment = params.itemVerticalAlignment,
                    ) {
                        section.items.fastForEach { item ->
                            key(item.key) {
                                FlowOptionReflowItem(
                                    item = item,
                                    state = params.state,
                                    lookaheadScope = this@LookaheadScope,
                                    lookaheadScopeRef = lookaheadScopeRef,
                                    boundsTransform = params.boundsTransform,
                                    autoBringIntoView = params.autoBringIntoView,
                                    scrollState = params.resolvedScrollState,
                                    viewportRef = viewportRef,
                                    bringIntoViewPaddingPx = params.bringIntoViewPaddingPx,
                                )
                            }
                        }
                    }
                }
            }

            FlowOptionsExpansionStyle.RowPreservingDrawer -> {
                FlowOptionsDrawerLayout(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalSpacing = params.itemHorizontalSpacing,
                    verticalSpacing = params.itemVerticalSpacing,
                    drawerTopSpacing = params.drawerTopSpacing,
                    verticalAlignment = params.itemVerticalAlignment,
                    tilesContent = {
                        section.items.fastForEach { item ->
                            key(item.key) {
                                FlowOptionDrawerTileItem(
                                    item = item,
                                    state = params.state,
                                )
                            }
                        }
                    },
                    drawersContent = {
                        section.items.fastForEachIndexed { anchorIndex, item ->
                            val panelContent = item.drawerPanelContent
                            if (panelContent != null) {
                                key(item.key) {
                                    FlowOptionDrawerPanelItem(
                                        itemKey = item.key,
                                        anchorIndex = anchorIndex,
                                        panelContent = panelContent,
                                        expandedWidth = item.expandedWidth,
                                        state = params.state,
                                        autoBringIntoView = params.autoBringIntoView,
                                        scrollState = params.resolvedScrollState,
                                        viewportRef = viewportRef,
                                        bringIntoViewPaddingPx = params.bringIntoViewPaddingPx,
                                    )
                                }
                            }
                        }
                    },
                )
            }
        }
    }
}

/**
 * Isolated non-inline composable so reading expansion state via [computedStateOf] only recomposes
 * the item whose expansion state actually flipped—never the outer [FlowOptions] container or
 * unrelated sibling tiles.
 */
@Composable
private fun FlowOptionReflowItem(
    item: FlowOptionItemDefinition,
    state: FlowOptionsState,
    lookaheadScope: LookaheadScope,
    lookaheadScopeRef: OnDemandCoordinatesRef,
    boundsTransform: BoundsTransform,
    autoBringIntoView: Boolean,
    scrollState: ScrollState?,
    viewportRef: OnDemandCoordinatesRef,
    bringIntoViewPaddingPx: Float,
) {
    val isExpanded by remember(state, item.key) {
        computedStateOf { state.isExpanded(item.key) }
    }
    val itemScope = remember(state, item.key) {
        FlowOptionItemScopeImpl(itemKey = item.key, state = state)
    }
    // The capped card applies its width inside animateBounds so the approach pass can still
    // measure and place the card at its in-flight width.
    val placement = when {
        item.forceFullWidth -> FlowOptionRowPlacement.FullWidth
        !isExpanded -> FlowOptionRowPlacement.Compact
        item.expandedWidth == FlowOptionExpandedWidth.FullWidth -> FlowOptionRowPlacement.FullWidth
        item.expandedWidth is FlowOptionExpandedWidth.Adaptive ->
            FlowOptionRowPlacement.Adaptive(item.expandedWidth.minWidth)
        else -> FlowOptionRowPlacement.ExpandedInline
    }
    val bringIntoViewHandle = rememberBringIntoViewOnExpand(
        isExpanded = isExpanded,
        enabled = autoBringIntoView,
        scrollState = scrollState,
        viewportRef = viewportRef,
        paddingPx = bringIntoViewPaddingPx,
    )

    val parentOption = remember(state, item.key) {
        ParentFlowOption(state = state, itemKey = item.key)
    }
    val isCollapsing = rememberIsCollapsingTransition(
        isExpanded = isExpanded,
        lookaheadScope = lookaheadScope,
        lookaheadScopeRef = lookaheadScopeRef,
        itemRef = bringIntoViewHandle.itemRef,
    )
    val itemZIndex = when {
        isExpanded -> 2f
        isCollapsing -> 1f
        else -> 0f
    }

    Box(
        propagateMinConstraints = true,
        modifier = Modifier
            .flowOptionRowPlacement(placement)
            .zIndex(itemZIndex)
            .animateBounds(
                lookaheadScope = lookaheadScope,
                boundsTransform = boundsTransform,
                animateMotionFrameOfReference = true,
            )
            .trackCoordinatesOnDemand(bringIntoViewHandle.itemRef)
            .then(
                if (scrollState == null && autoBringIntoView) {
                    Modifier.bringIntoViewRequester(bringIntoViewHandle.requester)
                } else {
                    Modifier
                }
            ),
    ) {
        CompositionLocalProvider(LocalParentFlowOption provides parentOption) {
            item.reflowContent.invoke(itemScope)
        }
    }
}

@Composable
private fun rememberIsCollapsingTransition(
    isExpanded: Boolean,
    lookaheadScope: LookaheadScope,
    lookaheadScopeRef: OnDemandCoordinatesRef,
    itemRef: OnDemandCoordinatesRef,
): Boolean {
    var settledExpanded by remember { mutableStateOf(isExpanded) }
    val isCollapsing = !isExpanded && settledExpanded

    LaunchedEffect(isExpanded) {
        if (isExpanded) {
            settledExpanded = true
            return@LaunchedEffect
        }
        if (!settledExpanded) return@LaunchedEffect
        val motionScale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
        if (motionScale <= 0f) {
            settledExpanded = false
            return@LaunchedEffect
        }

        var lastTargetX = Float.NaN
        var lastTargetY = Float.NaN
        var lastTargetSize = IntSize.Zero
        var settledFrames = 0

        // Wait one frame so lookahead computes the collapsed target bounds and animateBounds
        // starts before checking whether current bounds have reached target bounds.
        while (true) {
            withFrameNanos { }
            val scopeCoords = lookaheadScopeRef.currentCoordinates() ?: break
            val itemCoords = itemRef.currentCoordinates() ?: break
            val targetSize: IntSize
            val targetPos: Offset
            with(lookaheadScope) {
                targetSize = itemCoords.toLookaheadCoordinates().size
                targetPos = scopeCoords.localLookaheadPositionOf(
                    sourceCoordinates = itemCoords,
                    includeMotionFrameOfReference = true,
                )
            }
            val currentPos = scopeCoords.localPositionOf(
                sourceCoordinates = itemCoords,
                relativeToSource = Offset.Zero,
                includeMotionFrameOfReference = true,
            )
            val currentSize = itemCoords.size

            val atTarget = abs(currentPos.x - targetPos.x) < 0.5f &&
                abs(currentPos.y - targetPos.y) < 0.5f &&
                currentSize == targetSize
            val targetStable = !lastTargetX.isNaN() &&
                abs(targetPos.x - lastTargetX) < 0.5f &&
                abs(targetPos.y - lastTargetY) < 0.5f &&
                targetSize == lastTargetSize

            if (atTarget && targetStable) {
                settledFrames++
                if (settledFrames >= 2) break
            } else {
                settledFrames = 0
            }

            lastTargetX = targetPos.x
            lastTargetY = targetPos.y
            lastTargetSize = targetSize
        }
        settledExpanded = false
    }

    return isCollapsing
}

@Composable
private fun FlowOptionDrawerTileItem(
    item: FlowOptionItemDefinition,
    state: FlowOptionsState,
) {
    val itemScope = remember(state, item.key) {
        FlowOptionItemScopeImpl(itemKey = item.key, state = state)
    }
    val parentOption = remember(state, item.key) {
        ParentFlowOption(state = state, itemKey = item.key)
    }
    // Drawer panels animate their own approach height via AnimatedVisibility, so drawer tiles
    // intentionally omit animateBounds to move in lockstep with their row and section card.
    Box(modifier = Modifier.flowOptionFullWidth(item.forceFullWidth)) {
        CompositionLocalProvider(LocalParentFlowOption provides parentOption) {
            item.drawerTileContent.invoke(itemScope)
        }
    }
}

@Composable
private fun FlowOptionDrawerPanelItem(
    itemKey: Any,
    anchorIndex: Int,
    panelContent: @Composable FlowOptionItemScope.(anchorCenterXProvider: () -> Float?) -> Unit,
    expandedWidth: FlowOptionExpandedWidth,
    state: FlowOptionsState,
    autoBringIntoView: Boolean,
    scrollState: ScrollState?,
    viewportRef: OnDemandCoordinatesRef,
    bringIntoViewPaddingPx: Float,
) {
    val isExpanded by remember(state, itemKey) {
        computedStateOf { state.isExpanded(itemKey) }
    }
    val itemScope = remember(state, itemKey) {
        FlowOptionItemScopeImpl(itemKey = itemKey, state = state)
    }
    val anchorGeometry = remember(itemKey) { FlowDrawerAnchorGeometry() }
    // Keep expansion tracking alive while the animated panel is hidden.
    val bringIntoViewHandle = rememberBringIntoViewOnExpand(
        isExpanded = isExpanded,
        enabled = autoBringIntoView,
        scrollState = scrollState,
        viewportRef = viewportRef,
        paddingPx = bringIntoViewPaddingPx,
        extraTopPx = { anchorGeometry.topOffsetFromPanelPx.toFloat() },
    )

    val parentOption = remember(state, itemKey) {
        ParentFlowOption(state = state, itemKey = itemKey)
    }

    val fullWidth = expandedWidth == FlowOptionExpandedWidth.FullWidth
    AnimatedVisibility(
        visible = isExpanded,
        modifier = Modifier
            .flowDrawerPanel(anchorIndex, anchorGeometry, fullWidth)
            .trackCoordinatesOnDemand(bringIntoViewHandle.itemRef)
            .then(
                if (scrollState == null && autoBringIntoView) {
                    Modifier.bringIntoViewRequester(bringIntoViewHandle.requester)
                } else {
                    Modifier
                }
            ),
        enter = fadeIn(
            animationSpec = spring(
                stiffness = Spring.StiffnessMediumLow,
            ),
        ) + expandVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        ),
        exit = fadeOut(
            animationSpec = spring(
                stiffness = Spring.StiffnessMedium,
            ),
        ) + shrinkVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
        ),
    ) {
        Box(modifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier) {
            CompositionLocalProvider(LocalParentFlowOption provides parentOption) {
                panelContent.invoke(itemScope) { anchorGeometry.centerXInPanel }
            }
        }
    }
}

@Stable
private data class ParentFlowOption(
    val state: FlowOptionsState,
    val itemKey: Any,
)

private val LocalParentFlowOption = staticCompositionLocalOf<ParentFlowOption?> { null }

internal val LocalFlowOptionsSectionStyle = compositionLocalOf { FlowOptionsSectionStyle.Divider }

@Stable
private class BringIntoViewHandle(
    val requester: BringIntoViewRequester,
    val itemRef: OnDemandCoordinatesRef,
)

/**
 * Continuously glides the viewport in lockstep with an expanding item's animation frames so
 * scrolling happens in one uninterrupted motion (with zero recompositions and zero
 * `onGloballyPositioned` callbacks during scroll or animation).
 */
@Composable
private fun rememberBringIntoViewOnExpand(
    isExpanded: Boolean,
    enabled: Boolean,
    scrollState: ScrollState?,
    viewportRef: OnDemandCoordinatesRef,
    paddingPx: Float,
    extraTopPx: () -> Float = { 0f },
): BringIntoViewHandle {
    val handle = remember {
        BringIntoViewHandle(
            requester = BringIntoViewRequester(),
            itemRef = OnDemandCoordinatesRef(),
        )
    }
    var wasExpanded by remember { mutableStateOf(isExpanded) }

    LaunchedEffect(isExpanded, enabled, scrollState) {
        if (!enabled) {
            wasExpanded = isExpanded
            return@LaunchedEffect
        }

        if (isExpanded && !wasExpanded) {
            wasExpanded = true

            if (scrollState != null) {
                glideIntoView(
                    scrollState = scrollState,
                    viewportRef = viewportRef,
                    itemRef = handle.itemRef,
                    paddingPx = paddingPx,
                    extraTopPx = extraTopPx,
                )
            } else {
                fallbackBringIntoView(
                    handle = handle,
                    paddingPx = paddingPx,
                    extraTopPx = extraTopPx,
                )
            }
        } else {
            wasExpanded = isExpanded
        }
    }

    return handle
}

private suspend fun glideIntoView(
    scrollState: ScrollState,
    viewportRef: OnDemandCoordinatesRef,
    itemRef: OnDemandCoordinatesRef,
    paddingPx: Float,
    extraTopPx: () -> Float,
) {
    val motionScale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
    var sampledTop = 0f
    var sampledBottom = 0f
    var sampledDelta = 0f

    fun sampleBounds(): Boolean {
        val viewport = viewportRef.currentCoordinates() ?: return false
        val item = itemRef.currentCoordinates() ?: return false
        if (item.size.height <= 0) return false

        val viewportHeight = viewport.size.height.toFloat()
        if (viewportHeight <= 0f) return false

        val bounds = viewport.localBoundingBoxOf(item, clipBounds = false)
        val desiredTop = bounds.top - extraTopPx() - paddingPx
        val desiredBottom = bounds.bottom + paddingPx
        val desiredHeight = desiredBottom - desiredTop

        val rawDelta = when {
            desiredHeight > viewportHeight -> desiredTop
            desiredBottom > viewportHeight -> desiredBottom - viewportHeight
            desiredTop < 0f -> desiredTop
            else -> 0f
        }

        val canScroll =
            (rawDelta > 0f && scrollState.value < scrollState.maxValue) ||
                (rawDelta < 0f && scrollState.value > 0)

        sampledTop = bounds.top
        sampledBottom = bounds.bottom
        sampledDelta = if (canScroll) rawDelta else 0f
        return true
    }

    if (motionScale <= 0f) {
        // Respect system "Remove animations" accessibility setting with a single jump once laid out.
        repeat(3) {
            withFrameNanos { }
            if (sampleBounds() && abs(sampledDelta) >= 1f) {
                scrollState.scroll(MutatePriority.Default) {
                    scrollBy(sampledDelta)
                }
            }
        }
        return
    }

    val effectiveMotionScale = motionScale.coerceAtLeast(0.25f)
    val maxDurationNanos = (900_000_000.0 * effectiveMotionScale).toLong()
    val phase1StableNanos = (100_000_000.0 * effectiveMotionScale).toLong()
    val phase2StableNanos = (65_000_000.0 * effectiveMotionScale).toLong()
    val startNanos = withFrameNanos { it }
    var lastFrameNanos: Long
    var stableAnchorTop = Float.NaN
    var stableAnchorBottom = Float.NaN
    var stableSinceNanos = startNanos

    // Phase 1: Observe frames until either scrolling is actually needed or expansion settles in-view.
    while (true) {
        val frameNanos = withFrameNanos { it }
        if (frameNanos - startNanos >= maxDurationNanos) return

        if (sampleBounds()) {
            if (abs(sampledDelta) >= 1f) {
                lastFrameNanos = frameNanos
                stableAnchorTop = sampledTop
                stableAnchorBottom = sampledBottom
                stableSinceNanos = frameNanos
                break
            }
            val boundsStable = !stableAnchorTop.isNaN() &&
                abs(sampledTop - stableAnchorTop) < 0.5f &&
                abs(sampledBottom - stableAnchorBottom) < 0.5f
            if (boundsStable) {
                if (frameNanos - stableSinceNanos >= phase1StableNanos) return
            } else {
                stableAnchorTop = sampledTop
                stableAnchorBottom = sampledBottom
                stableSinceNanos = frameNanos
            }
        }
    }

    // Phase 2: Hold one ScrollScope transaction so user touch (UserInput) cancels us cleanly,
    // and glide smoothly in lockstep with the expanding bounds until settled.
    val smoothingRate = 20f / effectiveMotionScale
    scrollState.scroll(MutatePriority.Default) {
        while (true) {
            val frameNanos = withFrameNanos { it }
            if (frameNanos - startNanos >= maxDurationNanos) break

            val dtSeconds = ((frameNanos - lastFrameNanos).coerceIn(1_000_000L, 50_000_000L)) / 1_000_000_000f
            lastFrameNanos = frameNanos

            if (!sampleBounds()) break

            if (abs(sampledDelta) >= 0.5f) {
                // Frame-rate-independent exponential smoothing (fast lockstep tracking, no jump).
                val alpha = 1f - exp(-smoothingRate * dtSeconds)
                val step = if (abs(sampledDelta) < 1.5f) sampledDelta else sampledDelta * alpha
                scrollBy(step)
            }

            val boundsStable = !stableAnchorTop.isNaN() &&
                abs(sampledTop - stableAnchorTop) < 0.5f &&
                abs(sampledBottom - stableAnchorBottom) < 0.5f

            if (boundsStable && abs(sampledDelta) < 1f) {
                if (frameNanos - stableSinceNanos >= phase2StableNanos) break
            } else {
                stableAnchorTop = sampledTop
                stableAnchorBottom = sampledBottom
                stableSinceNanos = frameNanos
            }
        }
    }
}

private suspend fun fallbackBringIntoView(
    handle: BringIntoViewHandle,
    paddingPx: Float,
    extraTopPx: () -> Float,
) {
    val motionScale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
    if (motionScale <= 0f) {
        var lastRequestedRect: Rect? = null
        var lastSize = IntSize.Zero
        var stableFrames = 0
        repeat(8) {
            withFrameNanos { }
            val size = handle.itemRef.currentSize()
            if (size.height > 0) {
                val rect = buildBringIntoViewRect(
                    size = size,
                    extraTopPx = extraTopPx(),
                    paddingPx = paddingPx,
                )
                if (rect != lastRequestedRect) {
                    lastRequestedRect = rect
                    handle.requester.bringIntoView(rect)
                }
                if (size == lastSize) {
                    stableFrames++
                    if (stableFrames >= 2) return
                } else {
                    stableFrames = 0
                }
            }
            lastSize = size
        }
        return
    }

    val effectiveMotionScale = motionScale.coerceAtLeast(0.25f)
    delay(90.milliseconds)
    val initialSize = handle.itemRef.currentSize()
    if (initialSize.height > 0) {
        handle.requester.bringIntoView(
            buildBringIntoViewRect(
                size = initialSize,
                extraTopPx = extraTopPx(),
                paddingPx = paddingPx,
            )
        )
    }

    var observedHeight = handle.itemRef.currentSize().height
    var stableChecks = 0
    var elapsedMs = 90L
    val pollIntervalMs = (50.0 * effectiveMotionScale).toLong().coerceIn(50L, 250L)
    val maxElapsedMs = (650.0 * effectiveMotionScale).toLong()
    while (elapsedMs < maxElapsedMs && stableChecks < 2) {
        delay(pollIntervalMs.milliseconds)
        elapsedMs += pollIntervalMs
        val height = handle.itemRef.currentSize().height
        if (height > 0 && height == observedHeight) {
            stableChecks++
        } else {
            observedHeight = height
            stableChecks = 0
        }
    }

    val finalSize = handle.itemRef.currentSize()
    if (finalSize.height > 0) {
        handle.requester.bringIntoView(
            buildBringIntoViewRect(
                size = finalSize,
                extraTopPx = extraTopPx(),
                paddingPx = paddingPx,
            )
        )
    }
}

private fun buildBringIntoViewRect(
    size: IntSize,
    extraTopPx: Float,
    paddingPx: Float,
): Rect = Rect(
    left = 0f,
    top = -(extraTopPx + paddingPx),
    right = size.width.toFloat(),
    bottom = size.height.toFloat() + paddingPx,
)
