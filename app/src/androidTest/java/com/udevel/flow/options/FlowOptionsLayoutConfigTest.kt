package com.udevel.flow.options

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.udevel.flow.options.lib.FlowOptions
import com.udevel.flow.options.lib.FlowOptionsLayout
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalTestApi::class)
class FlowOptionsLayoutConfigTest {

    @Test
    fun layoutOverloadUsesCustomDividerByDefaultAndAppliesContentPadding() = runComposeUiTest {
        setContent {
            FlowOptions(
                layout = FlowOptionsLayout(contentPadding = PaddingValues(horizontal = 20.dp)),
                modifier = Modifier.width(240.dp),
                scrollable = false,
                sectionDivider = {
                    Box(Modifier.fillMaxWidth().height(2.dp).testTag("divider"))
                },
            ) {
                section(key = "first") {}
                section(key = "second") {}
            }
        }

        onNodeWithTag("divider").assertWidthIsEqualTo(200.dp)
    }
}
