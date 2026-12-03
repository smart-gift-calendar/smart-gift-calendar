package com.smartgiftcalendar.app.ui.theme

import androidx.compose.ui.graphics.Color

// Brand palette: Rose leads, Sage supports and Plum anchors depth.
val RosePrimary = Color(0xFFD6336C)
val SageSecondary = Color(0xFF2F7D6B)
val PlumTertiary = Color(0xFF2A1838)

// Neutral surfaces share one soft lavender-grey tint so cards sit calmly on the page.
val BackgroundLight = Color(0xFFF4F3F8)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFECE9F2)
val OutlineLight = Color(0xFFE6E2EE)
val OnSurfaceDark = Color(0xFF241A2E)
val OnSurfaceVariantLight = Color(0xFF5B5468)

// Surface container ladder (used by cards, menus and sheets in Material3).
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFFAF9FC)
val SurfaceContainerLight = Color(0xFFF4F3F8)
val SurfaceContainerHighLight = Color(0xFFECE9F2)
val SurfaceContainerHighestLight = Color(0xFFECE9F2)

// Container tones derived from the brand hues.
val RoseContainerLight = Color(0xFFFDE7EF)
val SageContainer = Color(0xFFDDEFE9)
val OnSageContainer = Color(0xFF123B32)

val ErrorRed = Color(0xFFB42318)

/**
 * Cheerful accent palette for the dashboard: vivid tints for decoration and pale containers
 * behind them, plus a darker ink per hue so Persian text keeps its contrast on those cards.
 */
object JoyfulColors {
    val bubblegum = Color(0xFFF04E8C)
    val coral = Color(0xFFFF6B6B)
    val amber = Color(0xFFFFB020)
    val mint = Color(0xFF12B886)
    val sky = Color(0xFF2AA5DC)
    val grape = Color(0xFF8B5CF6)

    val coralContainer = Color(0xFFFFEDEC)
    val amberContainer = Color(0xFFFFF5D9)
    val mintContainer = Color(0xFFE2F9F1)
    val skyContainer = Color(0xFFE4F5FD)
    val grapeContainer = Color(0xFFF2EBFE)
    val creamContainer = Color(0xFFFFF7EC)

    val coralInk = Color(0xFFB02A37)
    val amberInk = Color(0xFF8A5A00)
    val mintInk = Color(0xFF0B6B4F)
    val skyInk = Color(0xFF15607F)
    val grapeInk = Color(0xFF5B2FB8)
}

/**
 * Semantic colors Material3's ColorScheme has no slot for:
 * success, warning and rose highlight containers.
 */
object SemanticColors {
    val successContainer = Color(0xFFE3F3EE)
    val warningContainer = Color(0xFFFEF3C7)
    val roseContainer = Color(0xFFFDE7EF)
}
