package com.bond.mail.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.bond.mail.data.performance.UiPerformanceGate
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.motion.BondMotionEasing
import com.bond.mail.ui.motion.bondTopLevelFade
import kotlinx.coroutines.delay

/** Retain native/glass pages; animate only their layers, never rebuild lists on every tab tap. */
@Composable
internal fun MainTabContent(
    selectedTab: Int,
    style: UiStyle,
    motionEnabled: Boolean,
    content: @Composable (Int) -> Unit,
) {
    if (style == UiStyle.MATERIAL3) {
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { bondTopLevelFade(motionEnabled) },
            contentKey = { it },
            label = "main-tab-fade",
        ) { content(it) }
        return
    }

    val retained = remember { mutableStateListOf(selectedTab) }
    val tabs = (retained + selectedTab).distinct().sorted()
    SideEffect { if (selectedTab !in retained) retained.add(selectedTab) }
    // Warm the two other small viewport compositions only after navigation/scrolling settles.
    // A new selection cancels this job, so it cannot compete with the user's transition.
    LaunchedEffect(selectedTab) {
        delay(800)
        if (!UiPerformanceGate.awaitUiIdleWindow(settleDelayMs = 250, maximumWaitMs = 2_000)) return@LaunchedEffect
        for (tab in listOf(2, 0, 1)) {
            if (tab !in retained) {
                retained.add(tab)
                delay(250)
            }
        }
    }

    val transition = updateTransition(selectedTab, label = "retained-main-tabs")
    val sliding = style == UiStyle.MIUIX
    val unsettledTabs = remember { mutableStateListOf<Int>() }
    val moving = transition.isRunning || transition.currentState != transition.targetState
    val visibleTabs = if (moving) {
        (unsettledTabs + transition.currentState + transition.targetState).toSet()
    } else setOf(selectedTab)
    SideEffect {
        // A second tap can retarget before the first page arrives. Keep that intermediate
        // page drawable until it exits, otherwise it disappears abruptly mid-slide.
        if (moving) visibleTabs.forEach { if (it !in unsettledTabs) unsettledTabs.add(it) }
        else unsettledTabs.clear()
    }

    Layout(
        modifier = Modifier.fillMaxSize().clipToBounds(),
        content = {
            tabs.forEach { tab -> key(tab) {
                val alpha by transition.animateFloat(
                    transitionSpec = {
                        if (targetState == tab) tween(if (motionEnabled) 180 else 0,
                            delayMillis = if (motionEnabled) 45 else 0, easing = BondMotionEasing.Standard)
                        else tween(if (motionEnabled) 90 else 0, easing = BondMotionEasing.Standard)
                    }, label = "tab-$tab-alpha",
                ) { if (it == tab) 1f else 0f }
                val offset by transition.animateFloat(
                    transitionSpec = { tween(if (motionEnabled && sliding) 300 else 0, easing = BondMotionEasing.EmphasizedDecelerate) },
                    label = "tab-$tab-offset",
                ) { if (it == tab) 0f else if (tab < it) -1f else 1f }
                Box(
                    Modifier.fillMaxSize()
                        .graphicsLayer {
                            this.alpha = if (sliding) 1f else alpha
                            translationX = if (sliding) offset * size.width else 0f
                        }
                        .then(if (tab == selectedTab) Modifier else Modifier
                            .clearAndSetSemantics { }
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                                }
                            }),
                ) { content(tab) }
            } }
        },
    ) { measurables, constraints ->
        // Measuring warms LazyColumn's viewport. Unplaced pages do not draw or participate in hit testing.
        val pages = measurables.map { it.measure(constraints) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            tabs.forEachIndexed { index, tab ->
                if (tab in visibleTabs) pages[index].place(0, 0, zIndex = if (tab == selectedTab) 1f else 0f)
            }
        }
    }
}
