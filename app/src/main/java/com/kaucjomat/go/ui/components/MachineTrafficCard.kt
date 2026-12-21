package com.kaucjomat.go.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Recycling
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.domain.model.MachineTrafficSummary
import com.kaucjomat.go.domain.model.TrafficLevel
import com.kaucjomat.go.domain.usecase.MachineTrafficEstimator
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import com.kaucjomat.go.ui.theme.KaucjomatGoTheme
import com.kaucjomat.go.ui.theme.OnWarningAmberContainer
import com.kaucjomat.go.ui.theme.WarningAmber
import com.kaucjomat.go.ui.theme.WarningAmberContainer

private data class TrafficVisualStyle(
    val badgeBg: Color,
    val badgeText: Color,
    val accentBar: Color,
)

@Composable
private fun rememberTrafficStyle(level: TrafficLevel): TrafficVisualStyle {
    val isDark = isSystemInDarkTheme()
    return when (level) {
        TrafficLevel.LOW -> TrafficVisualStyle(
            badgeBg = MaterialTheme.colorScheme.primaryContainer,
            badgeText = MaterialTheme.colorScheme.onPrimaryContainer,
            accentBar = MaterialTheme.colorScheme.primary,
        )
        TrafficLevel.MEDIUM -> if (isDark) {
            TrafficVisualStyle(
                badgeBg = Color(0xFF473409),
                badgeText = Color(0xFFFDE68A),
                accentBar = Color(0xFFF59E0B),
            )
        } else {
            TrafficVisualStyle(
                badgeBg = WarningAmberContainer,
                badgeText = OnWarningAmberContainer,
                accentBar = WarningAmber,
            )
        }
        TrafficLevel.HIGH -> TrafficVisualStyle(
            badgeBg = MaterialTheme.colorScheme.errorContainer,
            badgeText = MaterialTheme.colorScheme.onErrorContainer,
            accentBar = MaterialTheme.colorScheme.error,
        )
    }
}

/**
 * Kompaktowa plakietka orientacyjnego oblężenia do dolnego podglądu punktu na mapie.
 */
@Composable
fun MachineTrafficBadge(
    summary: MachineTrafficSummary,
    modifier: Modifier = Modifier,
) {
    val style = rememberTrafficStyle(summary.level)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = style.badgeBg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(style.accentBar),
            )
            Text(
                text = "Ruch: ${summary.level.compactLabel.lowercase()}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.badgeText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Karta Material Design 3 z orientacyjnym oblężeniem punktu, wykresem godzinowym (7:00-21:00)
 * oraz jawną informacją o braku śledzenia użytkowników.
 */
@Composable
fun MachineTrafficCard(
    summary: MachineTrafficSummary,
    modifier: Modifier = Modifier,
) {
    val style = rememberTrafficStyle(summary.level)
    val mutedBarColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = style.badgeBg,
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = style.badgeText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Oblężenie punktu",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Typowy rytm 7:00-21:00",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = style.badgeBg,
                ) {
                    Text(
                        text = summary.level.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = style.badgeText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = summary.headline,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (summary.lastHourPackages > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Recycling,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "W ostatniej godzinie zgłoszono tu ${summary.lastHourPackages} opak.",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            // Wykres godzinowy 7:00-21:00
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        summary.hourlyBars.forEach { bar ->
                            val animatedFraction by animateFloatAsState(
                                targetValue = bar.level.coerceIn(0.12f, 1.0f),
                                animationSpec = tween(durationMillis = 360),
                                label = "trafficBar_${bar.hour}",
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                            ) {
                                if (bar.isCurrentHour) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(style.accentBar),
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                } else {
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.76f)
                                        .fillMaxHeight(animatedFraction)
                                        .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                        .background(if (bar.isCurrentHour) style.accentBar else mutedBarColor),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        listOf("07:00", "11:00", "14:00", "18:00", "21:00").forEach { tick ->
                            Text(
                                text = tick,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = summary.bestHoursLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(13.dp),
                )
                Text(
                    text = summary.sourceDisclosure,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MachineTrafficCardPreview() {
    val sample = SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION).first()
    val summary = MachineTrafficEstimator.estimate(sample)
    KaucjomatGoTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MachineTrafficBadge(summary = summary)
            MachineTrafficCard(summary = summary)
        }
    }
}
