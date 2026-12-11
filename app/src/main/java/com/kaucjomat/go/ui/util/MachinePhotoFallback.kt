package com.kaucjomat.go.ui.util

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.kaucjomat.go.R
import com.kaucjomat.go.data.remote.LocationPhotoResolver
import com.kaucjomat.go.data.remote.ResolvedMachinePhoto
import com.kaucjomat.go.domain.model.Machine

/**
 * Zwraca zapasową ilustrację kaucjomatu wyłącznie wtedy, gdy brak zatwierdzonego zdjęcia
 * od społeczności oraz brak podglądu okolicy z Mapillary.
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
 * Zwraca rozwiązane zdjęcie kaucjomatu wraz z metadanymi atrybucji Mapillary (CC BY-SA).
 */
@Composable
fun rememberResolvedMachinePhoto(machine: Machine): ResolvedMachinePhoto {
    val initialUrl = machine.photoUrl?.takeIf { it.isNotBlank() && !it.contains("key=") }
    val resolved by produceState(
        initialValue = ResolvedMachinePhoto(url = initialUrl),
        machine.id,
        machine.photoUrl,
        machine.storeName,
        machine.address,
    ) {
        value = LocationPhotoResolver.resolvePhotoDetailsForMachine(machine)
    }
    return resolved
}

/**
 * Zwraca sam adres URL zdjęcia (społeczność lub podgląd Mapillary) albo `null` dla ilustracji zapasowej.
 */
@Composable
fun rememberResolvedMachinePhotoUrl(machine: Machine): String? =
    rememberResolvedMachinePhoto(machine).url
