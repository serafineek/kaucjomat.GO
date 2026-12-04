package com.kaucjomat.go.ui.util

import com.kaucjomat.go.domain.model.Machine
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * Buduje URI schematu `geo:` dla zewnętrznych aplikacji nawigacyjnych na Androidzie.
 */
fun buildGeoUriString(machine: Machine): String {
    val lat = String.format(Locale.US, "%.6f", machine.latitude)
    val lng = String.format(Locale.US, "%.6f", machine.longitude)
    val encodedLabel = URLEncoder.encode(machine.storeName, StandardCharsets.UTF_8.toString())
    return "geo:$lat,$lng?q=$lat,$lng($encodedLabel)"
}

/**
 * Zapasowy link HTTPS otwierany w przeglądarce, jeśli telefon nie ma aplikacji mapowej.
 */
fun buildMapsFallbackUrl(machine: Machine): String {
    val lat = String.format(Locale.US, "%.6f", machine.latitude)
    val lng = String.format(Locale.US, "%.6f", machine.longitude)
    return "https://www.google.com/maps/search/?api=1&query=$lat,$lng"
}
