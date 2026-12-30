package com.bond.mail.ui.components

import top.yukonga.miuix.kmp.squircle.addSquircleRect
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bond.mail.ui.motion.BondMotionEasing
import com.bond.mail.ui.motion.bondMotionEnabled
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.theme.LocalUiStyle

/** Shared geometry for message, contact, settings and search-result groups. */
internal object MailContentDefaults {
    val OuterCorner: Dp = 24.dp
    val InnerCorner: Dp = 0.dp
    val SelectedCorner: Dp = OuterCorner

    val SingleItemShape: Shape = RoundedCornerShape(OuterCorner)
    val MiddleItemShape: Shape = RoundedCornerShape(InnerCorner)
    val ItemSpacing = 3.dp
    val SectionSpacing = 12.dp
    val HorizontalInset = 10.dp
    // One symmetric content gutter for all themes, densities and search results.
    val RowHorizontalPadding = 16.dp

    data class ItemCorners(
        val topStart: Dp,
        val topEnd: Dp,
        val bottomStart: Dp,
        val bottomEnd: Dp,
    )

    fun itemCorners(index: Int, itemCount: Int): ItemCorners {
        if (itemCount <= 1) {
            return ItemCorners(OuterCorner, OuterCorner, OuterCorner, OuterCorner)
        }
        return when (index) {
            0 -> ItemCorners(OuterCorner, OuterCorner, InnerCorner, InnerCorner)
            itemCount - 1 -> ItemCorners(InnerCorner, InnerCorner, OuterCorner, OuterCorner)
            else -> ItemCorners(InnerCorner, InnerCorner, InnerCorner, InnerCorner)
        }
    }

    /** Concentric selection follows both grouped corners and MIUIX's continuous curve. */
    fun insetItemShape(shape: Shape, inset: Dp): Shape = when (shape) {
        is MiuixGroupShape -> MiuixGroupShape(
            (shape.topStart - inset).coerceAtLeast(0.dp), (shape.topEnd - inset).coerceAtLeast(0.dp),
            (shape.bottomStart - inset).coerceAtLeast(0.dp), (shape.bottomEnd - inset).coerceAtLeast(0.dp))
        is RoundedCornerShape -> RoundedCornerShape(
            InsetCornerSize(shape.topStart, inset), InsetCornerSize(shape.topEnd, inset),
            InsetCornerSize(shape.bottomEnd, inset), InsetCornerSize(shape.bottomStart, inset))
        else -> shape
    }

    fun itemShape(index: Int, itemCount: Int): Shape {
        val corners = itemCorners(index, itemCount)
        return RoundedCornerShape(
            topStart = corners.topStart,
            topEnd = corners.topEnd,
            bottomStart = corners.bottomStart,
            bottomEnd = corners.bottomEnd,
        )
    }

    /**
     * Material 3 morphs selected rows into independent rounded surfaces. MIUIX and Glass
     * keep the first/middle/last group outline when selected; only their selection fill changes.
     */
    @Composable
    fun animatedItemShape(
        index: Int,
        itemCount: Int,
        selected: Boolean,
    ): Shape {
        val base = itemCorners(index, itemCount)
        val style = LocalUiStyle.current
        val target = if (selected && style == UiStyle.MATERIAL3) {
            ItemCorners(SelectedCorner, SelectedCorner, SelectedCorner, SelectedCorner)
        } else {
            base
        }
        val duration = if (bondMotionEnabled()) 180 else 0
        val spec = tween<Dp>(
            durationMillis = duration,
            easing = BondMotionEasing.Standard,
        )
        val topStart by animateDpAsState(target.topStart, spec, label = "group-top-start")
        val topEnd by animateDpAsState(target.topEnd, spec, label = "group-top-end")
        val bottomStart by animateDpAsState(target.bottomStart, spec, label = "group-bottom-start")
        val bottomEnd by animateDpAsState(target.bottomEnd, spec, label = "group-bottom-end")
        if (style == UiStyle.MIUIX) {
            return MiuixGroupShape(topStart, topEnd, bottomStart, bottomEnd)
        }
        return RoundedCornerShape(
            topStart = topStart,
            topEnd = topEnd,
            bottomStart = bottomStart,
            bottomEnd = bottomEnd,
        )
    }
}

/** One bounded transition per snapshot, regardless of how many messages arrive together.
 * Stable lazy keys preserve both position and corner animation state of existing rows.
 */
@Composable
internal fun LazyItemScope.groupedItemModifier(): Modifier {
    val enabled = bondMotionEnabled()
    return Modifier.animateItem(
        fadeInSpec = if (enabled) tween(180) else null,
        placementSpec = if (enabled) tween(280, easing = BondMotionEasing.Standard) else null,
        fadeOutSpec = if (enabled) tween(120) else null,
    )
}

/** Uses the library's continuous corner path while preserving square edges within each group. */
private data class MiuixGroupShape(val topStart: Dp, val topEnd: Dp, val bottomStart: Dp, val bottomEnd: Dp) : Shape {
    override fun createOutline(size: androidx.compose.ui.geometry.Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection, density: androidx.compose.ui.unit.Density): androidx.compose.ui.graphics.Outline {
        val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
        return androidx.compose.ui.graphics.Outline.Generic(androidx.compose.ui.graphics.Path().apply {
            with(density) {
                addSquircleRect(size.width, size.height,
                    (if (rtl) topEnd else topStart).toPx(), (if (rtl) topStart else topEnd).toPx(),
                    (if (rtl) bottomStart else bottomEnd).toPx(), (if (rtl) bottomEnd else bottomStart).toPx(),
                    squircleEnabled = android.os.Build.VERSION.SDK_INT >= 33)
            }
        })
    }
}

private data class InsetCornerSize(val outer: androidx.compose.foundation.shape.CornerSize, val inset: Dp) : androidx.compose.foundation.shape.CornerSize {
    override fun toPx(shapeSize: androidx.compose.ui.geometry.Size, density: androidx.compose.ui.unit.Density): Float =
        (outer.toPx(shapeSize, density) - with(density) { inset.toPx() }).coerceAtLeast(0f)
}
