package com.udevel.flow.options.lib

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Padding, spacing, and alignment for a [FlowOptions] container. */
data class FlowOptionsLayout(
    val contentPadding: PaddingValues = PaddingValues(16.dp),
    val sectionSpacing: Dp = FlowOptionsDefaults.SectionSpacing,
    val headerSpacing: Dp = FlowOptionsDefaults.HeaderSpacing,
    val itemHorizontalSpacing: Dp = FlowOptionsDefaults.ItemHorizontalSpacing,
    val itemVerticalSpacing: Dp = FlowOptionsDefaults.ItemVerticalSpacing,
    val drawerTopSpacing: Dp = FlowOptionsDefaults.DrawerTopSpacing,
    val itemVerticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
)
