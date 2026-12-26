package com.udevel.flow.options.sample

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.udevel.flow.options.lib.FlowOptionsExpansionMode
import com.udevel.flow.options.lib.FlowOptionsExpansionStyle
import com.udevel.flow.options.lib.FlowOptionsSectionStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DemoOptions(
    inSheet: Boolean,
    onDismiss: () -> Unit,
    expansionStyle: FlowOptionsExpansionStyle,
    onStyleChange: (FlowOptionsExpansionStyle) -> Unit,
    expansionMode: FlowOptionsExpansionMode,
    onModeChange: (FlowOptionsExpansionMode) -> Unit,
    sectionStyle: FlowOptionsSectionStyle,
    onSectionChange: (FlowOptionsSectionStyle) -> Unit,
) {
    val controls: @Composable () -> Unit = {
        DemoChoice("Layout style", FlowOptionsExpansionStyle.entries, expansionStyle, onStyleChange, inSheet) {
            when (it) {
                FlowOptionsExpansionStyle.InOrderReflow -> "Reflow"
                FlowOptionsExpansionStyle.RowPreservingDrawer -> "Drawer"
            }
        }
        DemoChoice("Expansion mode", FlowOptionsExpansionMode.entries, expansionMode, onModeChange, inSheet)
        DemoChoice("Sections", FlowOptionsSectionStyle.entries, sectionStyle, onSectionChange, inSheet)
    }
    if (inSheet) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) { controls() }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End).padding(end = 16.dp)) {
                Text("Done")
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) { controls() }
    }
}

@Composable
private fun <T : Enum<T>> DemoChoice(
    title: String,
    options: List<T>,
    current: T,
    onSelect: (T) -> Unit,
    stacked: Boolean,
    label: (T) -> String = { it.name },
) {
    if (stacked) {
        Column(Modifier.selectableGroup()) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            options.forEach { option ->
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .selectable(option == current, role = Role.RadioButton) { onSelect(option) }
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RadioButton(selected = option == current, onClick = null)
                    Text(label(option))
                }
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SingleChoiceSegmentedButtonRow {
                options.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = option == current,
                        onClick = { onSelect(option) },
                        shape = SegmentedButtonDefaults.itemShape(index, options.size),
                        icon = { if (options.size == 2) SegmentedButtonDefaults.Icon(option == current) },
                    ) { Text(label(option)) }
                }
            }
        }
    }
}
