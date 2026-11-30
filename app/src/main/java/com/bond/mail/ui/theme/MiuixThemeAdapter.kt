package com.bond.mail.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bond.mail.data.settings.UiStyle
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape

/**
 * MIUIX is intentionally isolated here. Existing screens consume semantic BondMail surface roles
 * and Material-compatible tokens, while real MIUIX components read the native [MiuixTheme]. This
 * lets the style change in-place without replacing the navigation host or any business state.
 */
@Composable
internal fun BondMiuixTheme(
    style: UiStyle,
    dark: Boolean,
    materialColors: ColorScheme,
    content: @Composable () -> Unit,
) {
    val controller = remember(dark) {
        top.yukonga.miuix.kmp.theme.ThemeController(
            if (dark) top.yukonga.miuix.kmp.theme.ColorSchemeMode.Dark
            else top.yukonga.miuix.kmp.theme.ColorSchemeMode.Light)
    }

    MiuixTheme(controller = controller) {
        val nativeColors = MiuixTheme.colorScheme
        val miuixMaterialBridge = if (dark) {
            darkColorScheme(
                primary = nativeColors.primary,
                onPrimary = nativeColors.onPrimary,
                primaryContainer = nativeColors.primaryContainer,
                onPrimaryContainer = nativeColors.onPrimaryContainer,
                secondary = nativeColors.primaryVariant,
                onSecondary = nativeColors.onPrimaryVariant,
                secondaryContainer = nativeColors.tertiaryContainer,
                onSecondaryContainer = nativeColors.onTertiaryContainer,
                tertiary = nativeColors.primaryVariant,
                onTertiary = nativeColors.onPrimaryVariant,
                tertiaryContainer = nativeColors.tertiaryContainer,
                onTertiaryContainer = nativeColors.onTertiaryContainer,
                background = nativeColors.surface,
                onBackground = nativeColors.onBackground,
                surface = nativeColors.surfaceContainer,
                onSurface = nativeColors.onSurface,
                surfaceVariant = nativeColors.surfaceVariant,
                onSurfaceVariant = nativeColors.onSurfaceVariantSummary,
                outline = nativeColors.outline,
                outlineVariant = nativeColors.dividerLine,
                surfaceContainerLowest = nativeColors.background,
                surfaceContainerLow = nativeColors.surfaceContainer,
                surfaceContainer = nativeColors.surface,
                surfaceContainerHigh = nativeColors.surfaceContainerHigh,
                surfaceContainerHighest = nativeColors.surfaceContainerHighest,
            )
        } else {
            lightColorScheme(
                primary = nativeColors.primary,
                onPrimary = nativeColors.onPrimary,
                primaryContainer = nativeColors.primaryContainer,
                onPrimaryContainer = nativeColors.onPrimaryContainer,
                secondary = nativeColors.primaryVariant,
                onSecondary = nativeColors.onPrimaryVariant,
                secondaryContainer = nativeColors.tertiaryContainer,
                onSecondaryContainer = nativeColors.onTertiaryContainer,
                tertiary = nativeColors.primaryVariant,
                onTertiary = nativeColors.onPrimaryVariant,
                tertiaryContainer = nativeColors.tertiaryContainer,
                onTertiaryContainer = nativeColors.onTertiaryContainer,
                background = nativeColors.surface,
                onBackground = nativeColors.onBackground,
                surface = nativeColors.surfaceContainer,
                onSurface = nativeColors.onSurface,
                surfaceVariant = nativeColors.surfaceVariant,
                onSurfaceVariant = nativeColors.onSurfaceVariantSummary,
                outline = nativeColors.outline,
                outlineVariant = nativeColors.dividerLine,
                surfaceContainerLowest = nativeColors.surface,
                surfaceContainerLow = nativeColors.background,
                surfaceContainer = nativeColors.surfaceContainer,
                surfaceContainerHigh = nativeColors.surfaceContainerHigh,
                surfaceContainerHighest = nativeColors.surfaceContainerHighest,
            )
        }

        BondMaterialTheme(
            style = style,
            colors = when (style) {
                UiStyle.MIUIX -> miuixMaterialBridge
                UiStyle.LIQUID_GLASS -> liquidGlassColors(dark)
                UiStyle.MATERIAL3 -> materialColors
            },
            shapes = when (style) {
                UiStyle.MIUIX -> MiuixCompatibleShapes
                UiStyle.LIQUID_GLASS -> LiquidGlassShapes
                UiStyle.MATERIAL3 -> MaterialCompatibleShapes
            },
            typography = if (style == UiStyle.MIUIX) {
                miuixCompatibleTypography()
            } else if (style == UiStyle.LIQUID_GLASS) {
                LiquidGlassTypography
            } else {
                MaterialCompatibleTypography
            },
        ) {
            // Keep the navigation tree stable across themes. MIUIX WindowDialog owns its
            // platform window and no longer needs the legacy global popup host.
            Box(Modifier.fillMaxSize()) {
                GlassBackdropHost(content)
            }
        }
    }
}

private val MiuixCompatibleShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private val MaterialCompatibleShapes = Shapes()
private val MaterialCompatibleTypography = Typography()

@Composable
private fun miuixCompatibleTypography(): Typography {
    val textStyles = MiuixTheme.textStyles
    fun androidx.compose.ui.text.TextStyle.materialCompatible() = copy(color = Color.Unspecified)

    return remember(textStyles) {
        Typography(
            displayLarge = textStyles.title1.materialCompatible(),
            displayMedium = textStyles.title1.materialCompatible(),
            displaySmall = textStyles.title2.materialCompatible(),
            headlineLarge = textStyles.title1.materialCompatible(),
            headlineMedium = textStyles.title2.materialCompatible(),
            headlineSmall = textStyles.title3.materialCompatible(),
            titleLarge = textStyles.title2.materialCompatible(),
            titleMedium = textStyles.title3.materialCompatible(),
            titleSmall = textStyles.title4.materialCompatible(),
            bodyLarge = textStyles.paragraph.materialCompatible(),
            bodyMedium = textStyles.body1.materialCompatible(),
            bodySmall = textStyles.body2.materialCompatible(),
            labelLarge = textStyles.button.materialCompatible(),
            labelMedium = textStyles.subtitle.materialCompatible(),
            labelSmall = textStyles.footnote1.materialCompatible(),
        )
    }
}
