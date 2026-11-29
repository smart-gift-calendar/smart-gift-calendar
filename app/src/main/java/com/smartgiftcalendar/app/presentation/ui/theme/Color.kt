package com.smartgiftcalendar.app.presentation.ui.theme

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
 * Semantic colors Material3's ColorScheme has no slot for:
 * success, warning and rose highlight containers.
 */
object SemanticColors {
    val successContainer = Color(0xFFE3F3EE)
    val warningContainer = Color(0xFFFEF3C7)
    val roseContainer = Color(0xFFFDE7EF)
}
