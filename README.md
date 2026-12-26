# Flow Options

[![Maven Central](https://img.shields.io/maven-central/v/io.github.udevel/flow-options)](https://central.sonatype.com/artifact/io.github.udevel/flow-options)

A Jetpack Compose Material 3 library for building sectioned settings screens. Compact tiles wrap into rows and open inline controls or drawers beneath their row.

## Screenshots

These screenshots are from the sample app in this repository.

| Collapsed tiles with dividers | Accent card in Reflow |
| :---: | :---: |
| <img src="docs/images/collapsed.png" alt="Collapsed preference tiles separated by horizontal dividers" width="260" /> | <img src="docs/images/expanded_single.png" alt="Single mode with the capped Accent card expanded beside the Theme tile" width="260" /> |

| Accent drawer inside a section card | Multiple expansions in dark theme |
| :---: | :---: |
| <img src="docs/images/expanded_drawer_card.png" alt="Capped Accent drawer beneath the Theme and Accent tiles inside the Appearance section card" width="260" /> | <img src="docs/images/expanded_multiple_dark.png" alt="Dark theme with Accent color and Text scale cards both expanded" width="260" /> |

## Features

- **Two Expansion Styles (`FlowOptionsExpansionStyle`)**:
  - **`InOrderReflow` (Model A)** — The tapped tile expands and smoothly reflows its siblings via Compose `LookaheadScope` and `Modifier.animateBounds(...)`. By default it occupies its own full-width row.
  - **`RowPreservingDrawer` (Model C)** — The tapped tile stays anchored in its original row with zero horizontal reflow while a detail drawer opens beneath that row pointing to the active tile.
- **Configurable Section Separation (`FlowOptionsSectionStyle`)**:
  - **`Divider`** *(default)* — Animated hairline `FlowOptionSectionDivider` between adjacent sections.
  - **`Card`** — Rounded Material 3 `FlowOptionSectionCard` grouping each section's header and tiles so resizing stays visually anchored to that section.
  - **`None`** — Whitespace-only separation via `sectionSpacing`.
  - Customize further with the `sectionDivider` and `sectionCard` composable slots.
- **Single & Multiple Expansion Modes** — Switch between accordion behavior (`FlowOptionsExpansionMode.Single`) and concurrent expansions (`FlowOptionsExpansionMode.Multiple`) at runtime.
- **Scroll Control, Bring-Into-View & Nesting** — Pass an external `ScrollState` or let `FlowOptions` manage scrolling internally with frame-synced `autoBringIntoView`, or embed nested `FlowOptions` containers with `scrollable = false`.
- **Material 3 Ready-to-Use DSL** — Built-in `section`, `expandableOption`, `toggleOption`, `actionOption`, plus `item` for completely custom composables.
- **Standalone Layout Primitive** — Use `FlowOptionsFlowLayout` and `Modifier.flowOptionFullWidth()` directly if you want full control over item styling.

## Project Structure

- `:flow-options` — Android Library (`com.udevel.flow.options.lib`, `minSdk = 24`)
- `:app` — Sample app demonstrating Reflow and Drawer styles, Single and Multiple modes, None / Divider / Card section styles, nested flow options, themes, accent swatches, sliders, schedules, multi-select channels, text editing, and inline destructive confirmation.

## Installation

**Requirements:** Android `minSdk` 24+ and Jetpack Compose with Material 3.

Make sure `mavenCentral()` is included in your `settings.gradle.kts`, then add the dependency to your module's `build.gradle.kts`:

```kotlin
dependencies {
    implementation("io.github.udevel:flow-options:0.1.5")
}
```

Or with a Gradle Version Catalog (`gradle/libs.versions.toml`):

```toml
[versions]
flowOptions = "0.1.5"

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

```kotlin
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.udevel.flow.options.lib.FlowOptions
import com.udevel.flow.options.lib.FlowOptionsExpansionMode
import com.udevel.flow.options.lib.FlowOptionsExpansionStyle
import com.udevel.flow.options.lib.FlowOptionsSectionStyle
import com.udevel.flow.options.lib.rememberFlowOptionsState

@Composable
fun SettingsScreen() {
    val state = rememberFlowOptionsState(
        expansionMode = FlowOptionsExpansionMode.Single,
    )
    var compactTiles by remember { mutableStateOf(false) }

    FlowOptions(
        state = state,
        expansionStyle = FlowOptionsExpansionStyle.InOrderReflow, // or RowPreservingDrawer
        sectionStyle = FlowOptionsSectionStyle.Divider,           // None, Divider, or Card
    ) {
        section(
            key = "appearance",
            title = "Appearance",
            subtitle = "Theme, color palette, and density",
        ) {
            expandableOption(
                key = "theme",
                title = "Theme",
                valueSummary = "System",
                subtitle = "Choose light, dark, or system default",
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
                compact = compactTiles,
            )
        }
    }
}
```

Use stable keys for sections and items. Section keys must be unique within a container, and item keys must be unique across all of its sections. Sections and items may use the same key. Nested containers with their own state may reuse keys. Use saveable keys such as strings if expansion should survive recreation.

### Expanded Width

The Material `expandableOption` overload, `FlowOptionCard`, and `FlowOptionDrawerPanel` default to `FlowOptionExpandedWidth.FullWidth`. Pass `expandedWidth = FlowOptionExpandedWidth.MaxWidth(280.dp)` to wrap expanded content up to the cap and the available width. Use `MaxWidth(Dp.Infinity)` to wrap up to the available width. Content using `fillMaxWidth()` can fill the available width up to the cap.

In `InOrderReflow`, a capped card shares its row with siblings when they fit. The expanded card and its row neighbors align at the top. In `RowPreservingDrawer`, a capped panel centers under its trigger as far as the container edges allow. The caret points toward the trigger within the panel's straight top edge and is omitted when there is no room for it.

### Adaptive width and inline editing (unreleased)

Use `FlowOptionExpandedWidth.Adaptive(minWidth = 180.dp, maxWidth = 260.dp)` for content that can reflow, such as the sample's Accent swatches. In Reflow, a card with 220 dp left after spacing can use up to 220 dp. With only 170 dp left, it starts a new row. The container always wins if it is narrower than the minimum. Drawers and standalone panels use the same bounds against their full available width. The minimum must be positive and finite. The optional maximum defaults to `Dp.Infinity`.

For a short editor, use `Modifier.flowOptionEditor()` on the group containing the field and actions. It brings the focused group into view when the keyboard opens, grows, or is already visible as focus enters. Shrinking or dismissing the keyboard doesn't trigger a new scroll. Each editor tracks focus independently, even when editors share a modifier.

The scrolling viewport must account for the keyboard. In the sample, the activity uses `adjustResize` and the parent applies `imePadding()` after consuming the Scaffold padding. If the parent uses custom keyboard insets, pass the same `WindowInsets` to `Modifier.flowOptionEditor(imeInsets)`.

```kotlin
// Inside a section, with draft and savedName hoisted above FlowOptions.
expandableOption(key = "name", title = "Name", valueSummary = savedName) {
    Column(Modifier.flowOptionEditor()) {
        OutlinedTextField(value = draft, onValueChange = { draft = it })
        Button(onClick = {
            savedName = draft
            collapse()
        }) { Text("Save") }
    }
}
```

Keep the group small enough to fit above the keyboard. In a long form, group only the field and its related actions. Hoisting the draft keeps it intact when switching between Reflow and Drawer.

### Localization and accessibility (unreleased)

Flow Options supplies English, Arabic, French, German, Japanese, Portuguese, Spanish, Simplified Chinese and Traditional Chinese resources for its built-in labels. Android selects the translation using the app locale, with English as the fallback. Your app supplies the option titles, subtitles, summaries, custom controls and their translations. The sample uses English for its own example settings.

Section, tile and drawer titles wrap as text grows. Keep summaries short because compact value summaries still use a single line. The tile header exposes its expansion state and action to accessibility services. The arrow is decorative. Toggles expose switch semantics, and the drawer close button includes the option title.

To customize a translation, define the matching resource in your app's locale-specific `strings.xml`. The names are `flow_options_expanded`, `flow_options_collapsed`, `flow_options_expand`, `flow_options_collapse`, `flow_options_close`, `flow_options_on` and `flow_options_off`. Keep the title placeholder in the close label, for example `<string name="flow_options_close">Close %1$s</string>`.

### Section Separation Styles

Switch between whitespace, animated hairline dividers, or Material 3 section cards via `sectionStyle` — or customize the divider/card composable directly:

```kotlin
FlowOptions(
    state = state,
    sectionStyle = FlowOptionsSectionStyle.Card,
    sectionSpacing = 16.dp,
    sectionCard = { content ->
        FlowOptionSectionCard(content = content)
    },
) {
    // sections...
}
```

Use `FlowOptionsLayout` to share padding, spacing, and alignment across containers. The overload defaults to divider-style sections, so a custom divider only needs the slot.

```kotlin
FlowOptions(
    layout = FlowOptionsLayout(sectionSpacing = 16.dp),
    sectionDivider = { HorizontalDivider() },
) {
    // sections...
}
```

### Custom Items & Actions

Inside any `section { ... }` block you can also use:

- **`actionOption(...)`** — Compact clickable tile (supports `destructive = true` for error-tinted actions).
- **`item(key, fullWidth = false, drawerContent = null) { ... }`** — Render any custom composable with access to `FlowOptionItemScope` (`isExpanded`, `toggle()`, `expand()`, `collapse()`). When `isExpanded` or `fullWidth` is `true`, the item automatically spans the full width in `InOrderReflow`; pass `drawerContent` to open an attached panel beneath the row in `RowPreservingDrawer`.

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

For a custom expandable option, supply the tile and expanded content once. The detail appears below the tile in reflow and below the tile's row in drawer mode.

```kotlin
expandableOption(
    key = "schedule",
    tile = { Button(onClick = { toggle() }) { Text("Schedule") } },
) {
    TextButton(onClick = { collapse() }) { Text("Done") }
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
| `FlowOptions` | Main sectioned flow options container with `LookaheadScope` bounds animation, section separation styles, optional `ScrollState`, and auto bring-into-view. |
| `FlowOptionsState` / `rememberFlowOptionsState` | Manages `expandedKeys`, `expansionMode`, `isExpanded`, `toggle`, `expand`, `collapse`, and `collapseAll`. |
| `FlowOptionsExpansionMode` | `Single` (accordion) or `Multiple` (concurrent expansions). |
| `FlowOptionsExpansionStyle` | `InOrderReflow` (Model A morphing card) or `RowPreservingDrawer` (Model C anchored tile + drawer panel). |
| `FlowOptionExpandedWidth` | `FullWidth` (default), `MaxWidth` (wraps up to a cap), or `Adaptive` (uses remaining space when the minimum fits, unreleased). |
| `Modifier.flowOptionEditor` | Requests visibility for a focused editor and its actions above the keyboard (unreleased). |
| `FlowOptionsSectionStyle` | `None` (spacing only), `Divider` (animated hairline divider), or `Card` (rounded Material 3 section container). |
| `FlowOptionsLayout` | Reusable padding, spacing, and alignment for `FlowOptions`. |
| `FlowOptionsFlowLayout` | Custom Compose `Layout` that wraps compact items and places full-width items on their own row. |
| `Modifier.flowOptionFullWidth` | Parent-data modifier marking a child inside `FlowOptionsFlowLayout` to span full width. |
| `FlowOptionSectionHeader` | Default Material 3 section header with optional icon, subtitle, and trailing slot. |
| `FlowOptionSectionDivider` | Default Material 3 hairline divider rendered between adjacent sections in `Divider` style. |
| `FlowOptionSectionCard` | Default Material 3 rounded container card wrapping each section in `Card` style. |
| `FlowOptionCard` | Morphing Material 3 expandable preference card for `InOrderReflow` with animated corners, border, chevron, and content visibility. |
| `FlowOptionDrawerTriggerTile` / `FlowOptionDrawerPanel` | Anchored trigger tile and pointer-attached detail panel for `RowPreservingDrawer`. |
| `FlowOptionToggleTile` | Compact Material 3 inline boolean toggle tile. |
| `FlowOptionActionTile` | Compact Material 3 clickable action tile with optional destructive styling. |
| `FlowOptionsDefaults` | Default spacing values, default section divider/card composables, and spring `BoundsTransform`. |

## Running the Sample & Tests

```bash
# Install the sample app on a connected device or emulator
./gradlew :app:installDebug

# Run library unit tests
./gradlew :flow-options:testDebugUnitTest

# Run instrumented UI tests on a connected device or emulator
./gradlew :app:connectedDebugAndroidTest
```

Open the **Flow Options** sample after installing. Use the sliders icon to show the demo controls. On narrow screens or with large text, the controls open in a scrollable sheet. Tap **Accent** in **Reflow** and **Drawer** to compare how the same content opens. For the dark screenshot, choose **Reflow**, **Multiple**, and **Card**, switch to dark theme from the top bar, and open **Accent** and **Text scale**.

## License

Licensed under the [Apache License, Version 2.0](LICENSE).
