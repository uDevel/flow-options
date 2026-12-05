# Flow Options

[![Maven Central](https://img.shields.io/maven-central/v/io.github.udevel/flow-options)](https://central.sonatype.com/artifact/io.github.udevel/flow-options)

A Jetpack Compose (Material 3) library for building sectioned preference and option screens where compact tiles wrap naturally in a flow layout and smoothly morph to full width with dynamic height when expanded.

## Screenshots

| Collapsed Flow | Full-Width Expansion | Dark Theme & Multiple Mode |
| :---: | :---: | :---: |
| <img src="docs/images/collapsed.png" alt="Collapsed flow options" width="260" /> | <img src="docs/images/expanded_single.png" alt="Single expanded option card" width="260" /> | <img src="docs/images/expanded_multiple_dark.png" alt="Dark theme with multiple expanded cards" width="260" /> |

## Features

- **Wrapping Flow + Full-Width Expansion** — Compact tiles flow horizontally across rows; expanding an item breaks it onto its own full-width row sized to its intrinsic content height.
- **Smooth Layout Reflow** — Powered by Compose `LookaheadScope` and `Modifier.animateBounds(...)`, so sibling tiles and section headers smoothly animate into their new positions.
- **Single & Multiple Expansion Modes** — Switch between accordion behavior (`FlowOptionsExpansionMode.Single`) and concurrent expansions (`FlowOptionsExpansionMode.Multiple`) at runtime.
- **Material 3 Ready-to-Use DSL** — Built-in `section`, `expandableOption`, `toggleOption`, `actionOption`, plus `item` for completely custom composables.
- **Standalone Layout Primitive** — Use `FlowOptionsFlowLayout` and `Modifier.flowOptionFullWidth()` directly if you want full control over item styling.

## Project Structure

- `:flow-options` — Android Library (`com.udevel.flow.options.lib`, `minSdk = 24`)
- `:app` — Sample app demonstrating themes, accent swatches, sliders, schedules, multi-select channels, text editing, inline destructive confirmation, and Single/Multiple expansion modes.

## Installation

**Requirements:** Android `minSdk` 24+ and Jetpack Compose with Material 3.

Make sure `mavenCentral()` is included in your `settings.gradle.kts`, then add the dependency to your module's `build.gradle.kts`:

```kotlin
dependencies {
    implementation("io.github.udevel:flow-options:0.1.0")
}
```

Or with a Gradle Version Catalog (`gradle/libs.versions.toml`):

```toml
[versions]
flowOptions = "0.1.0"

[libraries]
flow-options = { group = "io.github.udevel", name = "flow-options", version.ref = "flowOptions" }
```

```kotlin
dependencies {
    implementation(libs.flow.options)
}
```

## Usage

### Basic Example

> The example below uses Material icons (`Icons.Rounded.*`) for illustration. `flow-options` does not depend on `material-icons-extended` — you can pass any `ImageVector` or omit `icon`.

```kotlin
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DensitySmall
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.udevel.flow.options.lib.FlowOptions
import com.udevel.flow.options.lib.FlowOptionsExpansionMode
import com.udevel.flow.options.lib.rememberFlowOptionsState

@Composable
fun SettingsScreen() {
    val state = rememberFlowOptionsState(
        expansionMode = FlowOptionsExpansionMode.Single,
    )
    var compactTiles by remember { mutableStateOf(false) }

    FlowOptions(state = state) {
        section(
            key = "appearance",
            title = "Appearance",
            subtitle = "Theme, color palette, and density",
            icon = Icons.Rounded.Palette,
        ) {
            expandableOption(
                key = "theme",
                title = "Theme",
                valueSummary = "System",
                subtitle = "Choose light, dark, or system default",
                icon = Icons.Rounded.DarkMode,
                compact = compactTiles,
            ) {
                // Any Composable content — height adjusts dynamically.
                // Use collapse() inside FlowOptionItemScope to close this card.
                Text("Theme picker controls go here")
            }

            toggleOption(
                key = "compact_tiles",
                title = "Compact tiles",
                checked = compactTiles,
                onCheckedChange = { compactTiles = it },
                icon = Icons.Rounded.DensitySmall,
                compact = compactTiles,
            )
        }
    }
}
```

### Custom Items & Actions

Inside any `section { ... }` block you can also use:

- **`actionOption(...)`** — Compact clickable tile (supports `destructive = true` for error-tinted actions).
- **`item(key, fullWidth = false) { ... }`** — Render any custom composable with access to `FlowOptionItemScope` (`isExpanded`, `toggle()`, `expand()`, `collapse()`). When `isExpanded` or `fullWidth` is `true`, the item automatically spans the full width of the container.

```kotlin
section(key = "custom", title = "Custom") {
    item(key = "banner", fullWidth = true) {
        // Always spans full width
    }

    item(key = "custom_card") {
        // Call toggle() / expand() / collapse() and react to isExpanded
    }
}
```

### Standalone Layout Primitive

If you only need the wrapping + full-width row break behavior without the section DSL:

```kotlin
FlowOptionsFlowLayout(
    horizontalSpacing = 8.dp,
    verticalSpacing = 8.dp,
) {
    CompactChip("One")
    CompactChip("Two")
    ExpandedPanel(modifier = Modifier.flowOptionFullWidth(true))
    CompactChip("Three")
}
```

## API Overview

| Symbol | Description |
| --- | --- |
| `FlowOptions` | Main sectioned flow options container with `LookaheadScope` bounds animation and optional scrolling. |
| `FlowOptionsState` / `rememberFlowOptionsState` | Manages `expandedKeys`, `expansionMode`, `isExpanded`, `toggle`, `expand`, `collapse`, and `collapseAll`. |
| `FlowOptionsExpansionMode` | `Single` (accordion) or `Multiple` (concurrent expansions). |
| `FlowOptionsFlowLayout` | Custom Compose `Layout` that wraps compact items and places full-width items on their own row. |
| `Modifier.flowOptionFullWidth` | Parent-data modifier marking a child inside `FlowOptionsFlowLayout` to span full width. |
| `FlowOptionSectionHeader` | Default Material 3 section header with optional icon, subtitle, and trailing slot. |
| `FlowOptionCard` | Morphing Material 3 expandable preference card with animated corners, border, chevron, and content visibility. |
| `FlowOptionToggleTile` | Compact Material 3 inline boolean toggle tile. |
| `FlowOptionActionTile` | Compact Material 3 clickable action tile with optional destructive styling. |
| `FlowOptionsDefaults` | Default spacing values and spring `BoundsTransform`. |

## Running the Sample & Tests

```bash
# Install the sample app on a connected device or emulator
./gradlew :app:installDebug

# Run library unit tests
./gradlew :flow-options:testDebugUnitTest
```

## License

Licensed under the [Apache License, Version 2.0](LICENSE).
