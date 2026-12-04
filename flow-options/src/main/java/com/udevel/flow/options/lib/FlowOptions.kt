package com.udevel.flow.options.lib

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.animateBounds
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
    override val isExpanded: Boolean
        get() = state.isExpanded(itemKey)

    override fun toggle() = state.toggle(itemKey)
    override fun expand() = state.expand(itemKey)
    override fun collapse() = state.collapse(itemKey)
}

internal data class FlowOptionItemDefinition(
    val key: Any,
    val forceFullWidth: Boolean,
    val content: @Composable FlowOptionItemScope.() -> Unit,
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
 */
@FlowOptionsDsl
interface FlowOptionSectionScope {
    /**
     * Adds a custom flow item. When [FlowOptionItemScope.isExpanded] is true (or [fullWidth] is
     * true), the item automatically spans the full width of the container and grows in height to
     * fit its content.
     */
    fun item(
        key: Any,
        fullWidth: Boolean = false,
        content: @Composable FlowOptionItemScope.() -> Unit,
    )

    /**
     * Convenience Material 3 expandable option card.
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
        item(key = key) {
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
                expandedContent = { expandedContent() },
            )
        }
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

/**
 * DSL scope for declaring sections inside [FlowOptions].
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
        content: @Composable FlowOptionItemScope.() -> Unit,
    ) {
        items += FlowOptionItemDefinition(
            key = key,
            forceFullWidth = fullWidth,
            content = content,
        )
    }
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

/**
 * A preferences / options container organized into sections with headers, where option items are
 * laid out in a wrapping flow and expand smoothly to full width (with dynamic height) when tapped.
 */
@Composable
fun FlowOptions(
    modifier: Modifier = Modifier,
    state: FlowOptionsState = rememberFlowOptionsState(),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    sectionSpacing: Dp = FlowOptionsDefaults.SectionSpacing,
    headerSpacing: Dp = FlowOptionsDefaults.HeaderSpacing,
    itemHorizontalSpacing: Dp = FlowOptionsDefaults.ItemHorizontalSpacing,
    itemVerticalSpacing: Dp = FlowOptionsDefaults.ItemVerticalSpacing,
    itemVerticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    boundsTransform: BoundsTransform = FlowOptionsDefaults.BoundsTransform,
    scrollable: Boolean = true,
    content: FlowOptionsScope.() -> Unit,
) {
    val sections = FlowOptionsScopeImpl().apply(content).sections
    val scrollModifier = if (scrollable) {
        Modifier.verticalScroll(rememberScrollState())
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(scrollModifier),
    ) {
        LookaheadScope {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(sectionSpacing),
            ) {
                sections.forEach { section ->
                    key(section.key) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(headerSpacing),
                        ) {
                            if (section.header != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateBounds(
                                            lookaheadScope = this@LookaheadScope,
                                            boundsTransform = boundsTransform,
                                        ),
                                ) {
                                    section.header.invoke()
                                }
                            }

                            FlowOptionsFlowLayout(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalSpacing = itemHorizontalSpacing,
                                verticalSpacing = itemVerticalSpacing,
                                verticalAlignment = itemVerticalAlignment,
                            ) {
                                section.items.forEach { item ->
                                    key(item.key) {
                                        val isExpanded = state.isExpanded(item.key)
                                        val isFullWidth = item.forceFullWidth || isExpanded
                                        val itemScope = FlowOptionItemScopeImpl(
                                            itemKey = item.key,
                                            state = state,
                                        )

                                        Box(
                                            modifier = Modifier
                                                .flowOptionFullWidth(isFullWidth)
                                                .animateBounds(
                                                    lookaheadScope = this@LookaheadScope,
                                                    boundsTransform = boundsTransform,
                                                ),
                                        ) {
                                            item.content.invoke(itemScope)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
