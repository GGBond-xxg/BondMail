package com.bond.mail.ui.motion

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.distinctUntilChanged

private val ChromeScrollThreshold = 52.dp

private data class ChromeListSnapshot(
    val index: Int,
    val offset: Int,
    val scrolling: Boolean,
    val canScroll: Boolean,
    val itemOffsets: Map<Any, Int>,
)

/** Observe consumed vertical movement without stealing scroll or fling from the content. */
@Composable
fun rememberChromeScrollConnection(visible: Boolean, onVisibilityChanged: (Boolean) -> Unit): NestedScrollConnection {
    val threshold = with(LocalDensity.current) { ChromeScrollThreshold.toPx() }
    val latestVisible by rememberUpdatedState(visible)
    val latestOnChange by rememberUpdatedState(onVisibilityChanged)
    return remember(threshold) {
        val policy = ChromeScrollPolicy(threshold, threshold)
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                val next = policy.scroll(-consumed.y, latestVisible, atStart = source == NestedScrollSource.UserInput && consumed.y >= 0f && available.y > 0.5f)
                if (next != latestVisible) latestOnChange(next)
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                policy.reset()
                return Velocity.Zero
            }
        }
    }
}

/**
 * Shared scroll-to-hide behaviour for every main tab.
 *
 * Screens keep their own list and top chrome, while the parent owns [visible] so the floating
 * bottom dock and the active screen always move as one piece. Direction changes clear the
 * accumulator to prevent tiny finger corrections or a settling fling from toggling the chrome.
 */
@Composable
fun ObserveLazyListChromeVisibility(
    listState: LazyListState,
    visible: Boolean,
    onVisibilityChanged: (Boolean) -> Unit,
    enabled: Boolean = true,
    hideThreshold: Dp = ChromeScrollThreshold,
    revealThreshold: Dp = ChromeScrollThreshold,
    topResetOffsetPx: Int = 8,
    onScrollInProgressChanged: (Boolean) -> Unit = {},
) {
    val density = LocalDensity.current
    val hideThresholdPx = with(density) { hideThreshold.roundToPx() }
    val revealThresholdPx = with(density) { revealThreshold.roundToPx() }
    val latestOnVisibilityChanged by rememberUpdatedState(onVisibilityChanged)
    val latestOnScrollInProgressChanged by rememberUpdatedState(onScrollInProgressChanged)

    LaunchedEffect(
        listState,
        enabled,
        hideThresholdPx,
        revealThresholdPx,
        topResetOffsetPx,
        visible,
    ) {
        var userHasScrolled = false
        var previousIndex = listState.firstVisibleItemIndex
        var previousOffset = listState.firstVisibleItemScrollOffset
        var previousItems = listState.layoutInfo.visibleItemsInfo.associate { it.key to it.offset }
        val policy = ChromeScrollPolicy(hideThresholdPx.toFloat(), revealThresholdPx.toFloat())
        var requestedVisible = visible

        if (!enabled) return@LaunchedEffect

        snapshotFlow {
            ChromeListSnapshot(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset,
                listState.isScrollInProgress,
                listState.canScrollForward || listState.canScrollBackward,
                listState.layoutInfo.visibleItemsInfo.associate { it.key to it.offset },
            )
        }
            .distinctUntilChanged()
            .collect { (index, offset, scrolling, canScroll, items) ->
                if (scrolling) userHasScrolled = true
                if (userHasScrolled) latestOnScrollInProgressChanged(scrolling)

                when {
                    !canScroll || (index == 0 && offset <= topResetOffsetPx) -> {
                        policy.reset()
                        if (!requestedVisible) {
                            requestedVisible = true
                            latestOnVisibilityChanged(true)
                        }
                    }

                    !scrolling -> {
                        policy.reset()
                    }

                    else -> {
                        // Crossing a small row is not necessarily enough movement to hide chrome.
                        // Follow an item visible in both frames instead of assuming a full threshold.
                        val anchor = items.keys.firstOrNull { it in previousItems }
                        val delta = when {
                            anchor != null -> previousItems.getValue(anchor) - items.getValue(anchor)
                            index > previousIndex -> hideThresholdPx
                            index < previousIndex -> -revealThresholdPx
                            else -> offset - previousOffset
                        }
                        val next = policy.scroll(delta.toFloat(), requestedVisible)
                        if (next != requestedVisible) {
                            requestedVisible = next
                            latestOnVisibilityChanged(next)
                        }
                    }
                }

                previousIndex = index
                previousOffset = offset
                previousItems = items
            }
    }

    DisposableEffect(listState, enabled) {
        if (!enabled) latestOnScrollInProgressChanged(false)
        onDispose { latestOnScrollInProgressChanged(false) }
    }
}

/** Uses one duration/easing pair for top bars and the shared bottom dock. */
@Composable
fun animateChromeOffset(
    visible: Boolean,
    hiddenOffset: Dp,
    label: String,
): Dp {
    val offset by animateDpAsState(
        targetValue = if (visible) 0.dp else hiddenOffset,
        animationSpec = tween(
            durationMillis = BondMotionDuration.ChromeReveal,
            easing = if (visible) {
                BondMotionEasing.EmphasizedDecelerate
            } else {
                BondMotionEasing.EmphasizedAccelerate
            },
        ),
        label = label,
    )
    return offset
}
