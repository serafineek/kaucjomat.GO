package com.kaucjomat.go.ui.util

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.kaucjomat.go.R
import com.kaucjomat.go.data.remote.GooglePlacePhotoResolver
import com.kaucjomat.go.domain.model.Machine

/**
 * Zwraca zapasową ikonę sieci handlowej wyłącznie wtedy, gdy brak prawdziwego zdjęcia
 * przesłanego przez użytkownika lub pobranego z Google Maps.
 */
object MachinePhotoFallback {

    @DrawableRes
    fun drawableResFor(machine: Machine): Int = drawableResForName("${machine.name} ${machine.storeName}")

    @DrawableRes
    fun drawableResForName(storeLabel: String): Int {
        val lower = storeLabel.lowercase()
        return when {
            "biedronka" in lower -> R.drawable.photo_kaucjomat_biedronka
            "lidl" in lower -> R.drawable.photo_kaucjomat_lidl
            "kaufland" in lower -> R.drawable.photo_kaucjomat_kaufland
            "auchan" in lower -> R.drawable.photo_kaucjomat_auchan
            else -> R.drawable.photo_kaucjomat_galeria
        }
    }
}

/**
 * Zwraca własne zdjęcie automatu albo pobiera zdjęcie lokalizacji z Google Places API,
 * zwracając `null` gdy brak obu (wtedy UI używa ikony zapasowej).
 */
@Composable
fun rememberResolvedMachinePhotoUrl(machine: Machine): String? {
    val resolved by produceState<String?>(
        initialValue = machine.photoUrl?.takeIf { it.isNotBlank() },
        machine.id,
        machine.photoUrl,
        machine.storeName,
        machine.address,
    ) {
        value = if (!machine.photoUrl.isNullOrBlank()) {
            machine.photoUrl
        } else {
            GooglePlacePhotoResolver.resolvePhotoUrl(
                storeName = machine.storeName,
                address = machine.address,
                latitude = machine.latitude,
                longitude = machine.longitude,
            )
        }
    }
    return resolved
}
