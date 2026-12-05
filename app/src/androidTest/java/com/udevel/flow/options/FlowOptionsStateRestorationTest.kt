package com.udevel.flow.options

import android.net.Uri
import android.os.Bundle
import android.os.Parcel
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.udevel.flow.options.lib.FlowOptions
import com.udevel.flow.options.lib.FlowOptionsDefaults
import com.udevel.flow.options.lib.FlowOptionsExpansionMode
import com.udevel.flow.options.lib.FlowOptionsExpansionStyle
import com.udevel.flow.options.lib.FlowOptionsState
import com.udevel.flow.options.lib.rememberFlowOptionsState
import java.io.Serializable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FlowOptionsStateRestorationTest {
    @Test
    fun originalPositionalSignatureStillAcceptsScrollFlagAndContent() {
        val contentInvoked = CountDownLatch(1)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    FlowOptions(
                        Modifier,
                        rememberFlowOptionsState(),
                        FlowOptionsExpansionStyle.InOrderReflow,
                        true,
                        FlowOptionsDefaults.BringIntoViewPadding,
                        PaddingValues(16.dp),
                        FlowOptionsDefaults.SectionSpacing,
                        FlowOptionsDefaults.HeaderSpacing,
                        FlowOptionsDefaults.ItemHorizontalSpacing,
                        FlowOptionsDefaults.ItemVerticalSpacing,
                        FlowOptionsDefaults.DrawerTopSpacing,
                        Alignment.CenterVertically,
                        FlowOptionsDefaults.BoundsTransform,
                        false,
                        { contentInvoked.countDown() },
                    )
                }
            }
            assertTrue(contentInvoked.await(5, TimeUnit.SECONDS))
        }
    }

    @Test
    fun originalScrollStatePositionalSignatureStillAcceptsScrollStateAndContent() {
        val contentInvoked = CountDownLatch(1)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    FlowOptions(
                        Modifier,
                        rememberFlowOptionsState(),
                        FlowOptionsExpansionStyle.InOrderReflow,
                        true,
                        FlowOptionsDefaults.BringIntoViewPadding,
                        PaddingValues(16.dp),
                        FlowOptionsDefaults.SectionSpacing,
                        FlowOptionsDefaults.HeaderSpacing,
                        FlowOptionsDefaults.ItemHorizontalSpacing,
                        FlowOptionsDefaults.ItemVerticalSpacing,
                        FlowOptionsDefaults.DrawerTopSpacing,
                        Alignment.CenterVertically,
                        FlowOptionsDefaults.BoundsTransform,
                        false,
                        rememberScrollState(),
                        { contentInvoked.countDown() },
                    )
                }
            }
            assertTrue(contentInvoked.await(5, TimeUnit.SECONDS))
        }
    }

    @Test
    fun savedModeSurvivesRestorationUntilCallerSuppliesMode() {
        val registry = SaveableStateRegistry(null) { true }
        val callerMode = mutableStateOf<FlowOptionsExpansionMode?>(null)
        val attachedStates = LinkedBlockingQueue<FlowOptionsState>()
        val controlledModeApplied = CountDownLatch(1)

        fun mount(activity: ComponentActivity, stateRegistry: SaveableStateRegistry) {
            activity.setContentView(ComposeView(activity).apply {
                setContent {
                    CompositionLocalProvider(LocalSaveableStateRegistry provides stateRegistry) {
                        val mode = callerMode.value
                        val state = rememberFlowOptionsState(expansionMode = mode)
                        DisposableEffect(state) {
                            attachedStates.add(state)
                            onDispose { }
                        }
                        SideEffect {
                            if (mode != null && state.expansionMode == mode) controlledModeApplied.countDown()
                        }
                    }
                }
            })
        }

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { mount(it, registry) }
            val original = checkNotNull(attachedStates.poll(5, TimeUnit.SECONDS))
            scenario.onActivity { activity ->
                original.expansionMode = FlowOptionsExpansionMode.Multiple
                original.expand("theme")
                original.expand("accent")
                mount(activity, SaveableStateRegistry(registry.performSave()) { true })
            }

            val restored = checkNotNull(attachedStates.poll(5, TimeUnit.SECONDS))
            assertNotSame(original, restored)
            assertEquals(FlowOptionsExpansionMode.Multiple, restored.expansionMode)
            assertEquals(listOf("theme", "accent"), restored.expandedKeys.toList())

            scenario.onActivity { callerMode.value = FlowOptionsExpansionMode.Single }
            assertTrue(controlledModeApplied.await(5, TimeUnit.SECONDS))
            assertEquals(FlowOptionsExpansionMode.Single, restored.expansionMode)
            assertEquals(setOf("accent"), restored.expandedKeys)
        }
    }

    @Test
    fun saverSkipsUnwritableKeysAndRoundTripsSupportedKeysThroughBundle() {
        val validList = arrayListOf("nested", 1)
        val uri = Uri.parse("flow-options://settings/theme")
        val state = FlowOptionsState(initialExpansionMode = FlowOptionsExpansionMode.Multiple)
        state.expand("theme")
        state.expand(arrayListOf(Any()))
        state.expand(validList)
        state.expand(uri)

        val scope = SaverScope { true }
        val saved = with(FlowOptionsState.Saver) { scope.save(state) }
        val bundle = Bundle().apply { putSerializable("flow-options", saved as Serializable) }
        val parcel = Parcel.obtain()
        val restored = try {
            parcel.writeBundle(bundle)
            parcel.setDataPosition(0)
            val restoredBundle = checkNotNull(parcel.readBundle(javaClass.classLoader))
            @Suppress("DEPRECATION") // The typed Bundle overload requires API 33.
            val restoredValue = checkNotNull(restoredBundle.getSerializable("flow-options"))
            checkNotNull(FlowOptionsState.Saver.restore(restoredValue))
        } finally {
            parcel.recycle()
        }

        assertEquals(FlowOptionsExpansionMode.Multiple, restored.expansionMode)
        assertEquals(listOf("theme", validList, uri), restored.expandedKeys.toList())
    }
}
