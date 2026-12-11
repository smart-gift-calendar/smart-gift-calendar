package com.smartgiftcalendar.app.ui.theme

import androidx.compose.ui.graphics.Color

// Brand palette: a garnet rose leads, teal supports and saffron gold adds warmth.
val RosePrimary = Color(0xFFC0336A)
val RosePrimaryDark = Color(0xFFFFA7C4)
val RoseContainerLight = Color(0xFFFFE1EC)
val OnRoseContainer = Color(0xFF4C0D26)
val RoseContainerDark = Color(0xFF5A1734)
val OnRoseContainerDark = Color(0xFFFFD9E6)

val TealSecondary = Color(0xFF0F7C6B)
val TealSecondaryDark = Color(0xFF7FD8C8)
val TealContainer = Color(0xFFD6F4ED)
val OnTealContainer = Color(0xFF063B34)

val GoldTertiary = Color(0xFF9A6A00)
val GoldTertiaryDark = Color(0xFFFFD27A)
val GoldContainer = Color(0xFFFFEFC2)
val OnGoldContainer = Color(0xFF3D2A00)

val PlumTertiary = Color(0xFF3B1C34)

// Neutral surfaces share one warm tint so cards sit calmly on the page.
val BackgroundLight = Color(0xFFFBF6F3)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFF4EAE5)
val OutlineLight = Color(0xFFEDE1DC)
val OnSurfaceDark = Color(0xFF241A20)
val OnSurfaceVariantLight = Color(0xFF6B5A62)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFFFFBF9)
val SurfaceContainerLight = Color(0xFFFBF6F3)
val SurfaceContainerHighLight = Color(0xFFF4EAE5)
val SurfaceContainerHighestLight = Color(0xFFEFE3DE)

// Dark scheme used when the system asks for it.
val BackgroundDark = Color(0xFF161013)
val SurfaceDark = Color(0xFF221A1D)
val SurfaceVariantDark = Color(0xFF2E2328)
val OutlineDark = Color(0xFF403238)
val OnSurfaceLight = Color(0xFFF6EBEE)
val OnSurfaceVariantDark = Color(0xFFCDB8C0)

val ErrorRed = Color(0xFFB3261E)
val ErrorRedDark = Color(0xFFFFB4AB)

/**
 * Accent palette for the dashboard and the role panels: vivid inks for decoration, pale
 * containers behind them, and a darker ink per hue so Persian text keeps its contrast.
 */
object JoyfulColors {
    val rose = Color(0xFFC0336A)
    val amber = Color(0xFFF2A33C)
    val teal = Color(0xFF0F7C6B)
    val indigo = Color(0xFF5B5BD6)
    val gold = Color(0xFFB07A12)

    val roseContainer = Color(0xFFFFE7EF)
    val amberContainer = Color(0xFFFFF2D9)
    val mintContainer = Color(0xFFE2F6F0)
    val skyContainer = Color(0xFFE7F0FB)
    val lavenderContainer = Color(0xFFEFEBFF)
    val creamContainer = Color(0xFFFFF7F0)

    val roseInk = Color(0xFF8E1F49)
    val amberInk = Color(0xFF8A5A00)
    val mintInk = Color(0xFF0B6B5A)
    val skyInk = Color(0xFF1E4E7A)
    val lavenderInk = Color(0xFF40339B)

    /** Garnet to rose, used by the dashboard hero and the login artwork. */
    val heroGradient = listOf(Color(0xFF7A153F), Color(0xFFC0336A), Color(0xFFE86A8C))

    /** Saffron gold for highlights such as the selected chart bar. */
    val goldGradient = listOf(Color(0xFFB07A12), Color(0xFFE9B949))
}
