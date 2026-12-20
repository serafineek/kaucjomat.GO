package com.kaucjomat.go.ui.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.TravelMode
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
 * Buduje URI bezpośredniej nawigacji Google Maps z wybranym trybem podróży (pieszo / auto).
 */
fun buildGoogleNavigationUriString(machine: Machine, travelMode: TravelMode): String {
    val lat = String.format(Locale.US, "%.6f", machine.latitude)
    val lng = String.format(Locale.US, "%.6f", machine.longitude)
    val modeFlag = when (travelMode) {
        TravelMode.WALK -> "w"
        TravelMode.DRIVE -> "d"
    }
    return "google.navigation:q=$lat,$lng&mode=$modeFlag"
}

/**
 * Zapasowy link HTTPS otwierany w przeglądarce, jeśli telefon nie ma aplikacji mapowej.
 */
fun buildMapsFallbackUrl(machine: Machine, travelMode: TravelMode? = null): String {
    val lat = String.format(Locale.US, "%.6f", machine.latitude)
    val lng = String.format(Locale.US, "%.6f", machine.longitude)
    if (travelMode != null) {
        val modeParam = when (travelMode) {
            TravelMode.WALK -> "walking"
            TravelMode.DRIVE -> "driving"
        }
        return "https://www.google.com/maps/dir/?api=1&destination=$lat,$lng&travelmode=$modeParam"
    }
    return "https://www.google.com/maps/search/?api=1&query=$lat,$lng"
}

/**
 * Uruchamia zewnętrzną aplikację nawigacji (Google Maps / inną aplikację mapową)
 * z uwzględnieniem trybu podróży i bezpiecznym fallbackiem do przeglądarki HTTPS.
 */
fun openExternalNavigation(
    context: Context,
    machine: Machine,
    travelMode: TravelMode? = null,
): Boolean {
    if (travelMode != null) {
        val navIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildGoogleNavigationUriString(machine, travelMode))).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(navIntent)
            return true
        } catch (_: ActivityNotFoundException) {
            // Brak Google Maps — spróbuj ogólnego geo: poniżej
        }
    }

    val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildGeoUriString(machine))).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(geoIntent)
        true
    } catch (_: ActivityNotFoundException) {
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildMapsFallbackUrl(machine, travelMode))).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(webIntent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
