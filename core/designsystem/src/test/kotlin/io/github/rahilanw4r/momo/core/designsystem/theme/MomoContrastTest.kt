package io.github.rahilanw4r.momo.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Verifies WCAG AA contrast ratios (4.5:1 for normal text pairs) per docs/design/DESIGN_SYSTEM.md.
 */
class MomoContrastTest {

    private fun linearize(channel: Float): Double {
        val c = channel.toDouble()
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(color: Color): Double {
        val r = linearize(color.red)
        val g = linearize(color.green)
        val b = linearize(color.blue)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = luminance(fg)
        val l2 = luminance(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun assertAA(name: String, fg: Color, bg: Color, minimum: Double = 4.5) {
        val ratio = contrastRatio(fg, bg)
        assertTrue(
            "$name contrast ratio is %.2f, expected >= %.2f".format(ratio, minimum),
            ratio >= minimum,
        )
    }

    @Test
    fun lightThemePairs_meetWcagAA() {
        assertAA("Light onPrimary/primary", LightOnPrimary, LightPrimary)
        assertAA("Light onPrimaryContainer/primaryContainer", LightOnPrimaryContainer, LightPrimaryContainer)
        assertAA("Light onSecondary/secondary", LightOnSecondary, LightSecondary)
        assertAA("Light onSecondaryContainer/secondaryContainer", LightOnSecondaryContainer, LightSecondaryContainer)
        assertAA("Light onTertiary/tertiary", LightOnTertiary, LightTertiary)
        assertAA("Light onTertiaryContainer/tertiaryContainer", LightOnTertiaryContainer, LightTertiaryContainer)
        assertAA("Light onError/error", LightOnError, LightError)
        assertAA("Light onErrorContainer/errorContainer", LightOnErrorContainer, LightErrorContainer)
        assertAA("Light onSuccess/success", LightOnSuccess, LightSuccess)
        assertAA("Light onSuccessContainer/successContainer", LightOnSuccessContainer, LightSuccessContainer)
        assertAA("Light onSurface/background", LightOnSurface, LightBackground)
        assertAA("Light onSurfaceVariant/background", LightOnSurfaceVariant, LightBackground)
        assertAA("Light onSurface/surfaceContainerLowest", LightOnSurface, LightSurfaceContainerLowest)
    }

    @Test
    fun darkThemePairs_meetWcagAA() {
        assertAA("Dark onPrimary/primary", DarkOnPrimary, DarkPrimary)
        assertAA("Dark onPrimaryContainer/primaryContainer", DarkOnPrimaryContainer, DarkPrimaryContainer)
        assertAA("Dark onSecondary/secondary", DarkOnSecondary, DarkSecondary)
        assertAA("Dark onSecondaryContainer/secondaryContainer", DarkOnSecondaryContainer, DarkSecondaryContainer)
        assertAA("Dark onTertiary/tertiary", DarkOnTertiary, DarkTertiary)
        assertAA("Dark onTertiaryContainer/tertiaryContainer", DarkOnTertiaryContainer, DarkTertiaryContainer)
        assertAA("Dark onError/error", DarkOnError, DarkError)
        assertAA("Dark onErrorContainer/errorContainer", DarkOnErrorContainer, DarkErrorContainer)
        assertAA("Dark onSuccess/success", DarkOnSuccess, DarkSuccess)
        assertAA("Dark onSuccessContainer/successContainer", DarkOnSuccessContainer, DarkSuccessContainer)
        assertAA("Dark onSurface/background", DarkOnSurface, DarkBackground)
        assertAA("Dark onSurfaceVariant/background", DarkOnSurfaceVariant, DarkBackground)
        assertAA("Dark onSurface/surfaceContainer", DarkOnSurface, DarkSurfaceContainer)
    }
}
