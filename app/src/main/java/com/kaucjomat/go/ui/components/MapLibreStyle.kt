package com.kaucjomat.go.ui.components

/**
 * Darmowe wektorowe style mapy OpenFreeMap dla silnika MapLibre (tryb jasny i ciemny).
 */
object MapLibreStyle {
    const val LIGHT_STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
    const val DARK_STYLE_URL = "https://tiles.openfreemap.org/styles/dark"

    fun styleUrl(isDarkTheme: Boolean): String =
        if (isDarkTheme) DARK_STYLE_URL else LIGHT_STYLE_URL
}
