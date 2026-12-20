package com.kaucjomat.go.ui.components

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kaucjomat.go.ui.navigation.TopLevelDestination

/**
 * Dolny pasek nawigacji Material Design 3 dla głównych zakładek aplikacji.
 * Obsługuje również poziomy gest przesunięcia palcem po pasku (wygodne przełączanie także z ekranu Mapy).
 */
@Composable
fun KaucjomatBottomBar(
    currentRoute: String?,
    onNavigate: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
    onSwipeStep: ((Int) -> Unit)? = null,
) {
    val swipeThresholdPx = with(LocalDensity.current) { 42.dp.toPx() }
    val latestOnSwipeStep by rememberUpdatedState(onSwipeStep)

    val swipeModifier = if (onSwipeStep != null) {
        Modifier.pointerInput(swipeThresholdPx) {
            var totalDragX = 0f
            detectHorizontalDragGestures(
                onDragStart = { totalDragX = 0f },
                onDragCancel = { totalDragX = 0f },
                onHorizontalDrag = { _, dragAmount ->
                    totalDragX += dragAmount
                },
                onDragEnd = {
                    when {
                        totalDragX <= -swipeThresholdPx -> latestOnSwipeStep?.invoke(+1)
                        totalDragX >= swipeThresholdPx -> latestOnSwipeStep?.invoke(-1)
                    }
                    totalDragX = 0f
                },
            )
        }
    } else {
        Modifier
    }

    NavigationBar(
        modifier = modifier.then(swipeModifier),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        TopLevelDestination.entries.forEach { destination ->
            val selected = currentRoute == destination.route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(destination) },
                icon = {
                    Icon(
                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                        contentDescription = destination.label,
                    )
                },
                label = {
                    Text(
                        text = destination.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}
