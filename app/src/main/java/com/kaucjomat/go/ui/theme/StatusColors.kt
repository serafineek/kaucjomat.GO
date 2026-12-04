package com.kaucjomat.go.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.kaucjomat.go.domain.model.MachineStatus

/**
 * Zestaw kolorów M3 przypisany do statusu operacyjnego kaucjomatu.
 */
data class MachineStatusStyle(
    val pinColor: Color,
    val onPinColor: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val barColor: Color,
)

@Composable
fun machineStatusStyle(status: MachineStatus): MachineStatusStyle =
    when (status) {
        MachineStatus.WORKING -> MachineStatusStyle(
            pinColor = MaterialTheme.colorScheme.primary,
            onPinColor = MaterialTheme.colorScheme.onPrimary,
            badgeBg = MaterialTheme.colorScheme.primaryContainer,
            badgeText = MaterialTheme.colorScheme.onPrimaryContainer,
            barColor = MaterialTheme.colorScheme.primary,
        )

        MachineStatus.ALMOST_FULL -> MachineStatusStyle(
            pinColor = WarningAmber,
            onPinColor = Color.White,
            badgeBg = WarningAmberContainer,
            badgeText = OnWarningAmberContainer,
            barColor = WarningAmber,
        )

        MachineStatus.FULL,
        MachineStatus.FAULT,
        -> MachineStatusStyle(
            pinColor = MaterialTheme.colorScheme.error,
            onPinColor = Color.White,
            badgeBg = MaterialTheme.colorScheme.errorContainer,
            badgeText = MaterialTheme.colorScheme.onErrorContainer,
            barColor = MaterialTheme.colorScheme.error,
        )
    }
