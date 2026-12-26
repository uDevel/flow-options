package com.udevel.flow.options.lib

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.flow.collectLatest

/**
 * Requests the whole editor when the keyboard opens or focus enters with the keyboard visible.
 * Apply to a field and its actions inside a scrolling parent that accounts for [imeInsets]
 * (for example, via Modifier.imePadding()). Keep the group small enough to fit above the keyboard.
 */
@Composable
fun Modifier.flowOptionEditor(imeInsets: WindowInsets = WindowInsets.ime): Modifier {
    val requester = remember { BringIntoViewRequester() }
    var hasFocus by remember { mutableStateOf(false) }
    if (hasFocus) {
        val density = LocalDensity.current
        LaunchedEffect(imeInsets, density) {
            snapshotFlow { imeInsets.getBottom(density) }.collectLatest { bottom ->
                if (bottom > 0) {
                    // Insets change before layout. Wait for the resized viewport to be placed.
                    withFrameNanos { }
                    requester.bringIntoView()
                }
            }
        }
    }
    return this
        .bringIntoViewRequester(requester)
        .onFocusChanged { hasFocus = it.hasFocus }
        .focusGroup()
}
