package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Euro
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CourierDateUtils
import com.example.domain.CourierNumberUtils
import com.example.domain.OverviewStats
import com.example.domain.PeriodFilter
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.CourierTheme

@Composable
fun OverviewScreen(
    stats: OverviewStats,
    selectedPeriod: PeriodFilter,
    onSelectPeriod: (PeriodFilter) -> Unit,
    onQuickAddShift: () -> Unit,
    onQuickAddFuel: () -> Unit,
    onOpenAppInfo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = CourierTheme.semantic

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.overview_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.overview_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = CourierDateUtils.formatSkDate(CourierDateUtils.todayEpochDay()),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = onOpenAppInfo,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("about_app_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = stringResource(R.string.about_app_title),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Period selector chips
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(PeriodFilter.entries) { period ->
                        val isSelected = period == selectedPeriod
                        val bgColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            label = "periodBg",
                        )
                        val textColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            label = "periodFg",
                        )
                        Surface(
                            onClick = { onSelectPeriod(period) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("period_filter_${period.name.lowercase()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = bgColor,
                            border = if (isSelected) {
                                null
                            } else {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = period.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = textColor,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick action buttons (large, thumb-friendly for in-car one-hand tap)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onQuickAddShift,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 54.dp)
                        .testTag("quick_add_shift_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semantic.profitAccent,
                        contentColor = Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Pridať zmenu",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = onQuickAddFuel,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 54.dp)
                        .testTag("quick_add_fuel_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semantic.fuelContainer,
                        contentColor = semantic.onFuelContainer,
                    ),
                    border = BorderStroke(1.dp, semantic.fuelAccent.copy(alpha = 0.4f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalGasStation,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "+ Tankovanie",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Hero Card: Čistý zisk
        item {
            val isNegative = stats.netProfitEur < -0.004
            val heroBg = if (isNegative) semantic.lossContainer else semantic.profitContainer
            val heroOnBg = if (isNegative) semantic.onLossContainer else semantic.onProfitContainer
            val heroAccent = if (isNegative) semantic.lossAccent else semantic.profitAccent

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .testTag("kpi_net_profit_card"),
                shape = RoundedCornerShape(24.dp),
                color = heroBg,
                border = BorderStroke(1.5.dp, heroAccent.copy(alpha = 0.35f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = heroAccent.copy(alpha = 0.16f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = stringResource(R.string.kpi_net_profit),
                                    tint = heroAccent,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(22.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.kpi_net_profit),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = heroOnBg,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Hrubý zárobok mínus palivo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = heroOnBg.copy(alpha = 0.78f),
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = heroAccent.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = stats.period.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = heroOnBg,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = CourierNumberUtils.formatEuro(stats.netProfitEur, signed = true),
                        style = MaterialTheme.typography.displaySmall,
                        color = heroOnBg,
                        fontWeight = FontWeight.Bold,
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "${stats.shiftsCount} ${slovakShiftCountWord(stats.shiftsCount)} • ${stats.fuelingsCount} ${slovakFuelCountWord(stats.fuelingsCount)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = heroOnBg.copy(alpha = 0.85f),
                    )
                }
            }
        }

        // Row 1: Hrubý zárobok (Green) & Náklady na palivo (Orange/Red)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KpiMetricCard(
                    title = stringResource(R.string.kpi_gross_earnings),
                    value = CourierNumberUtils.formatEuro(stats.grossEarningsEur),
                    icon = Icons.Rounded.TrendingUp,
                    containerColor = semantic.profitContainer,
                    contentColor = semantic.onProfitContainer,
                    accentColor = semantic.profitAccent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("kpi_gross_earnings_card"),
                )
                KpiMetricCard(
                    title = stringResource(R.string.kpi_fuel_cost),
                    value = CourierNumberUtils.formatEuro(stats.fuelCostEur),
                    icon = Icons.Rounded.LocalGasStation,
                    containerColor = semantic.fuelContainer,
                    contentColor = semantic.onFuelContainer,
                    accentColor = semantic.fuelAccent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("kpi_fuel_cost_card"),
                )
            }
        }

        // Row 2: Prejdené kilometre (Blue) & Odpracovaný čas (Blue)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KpiMetricCard(
                    title = stringResource(R.string.kpi_distance_total),
                    value = CourierNumberUtils.formatKm(stats.totalDistanceKm),
                    icon = Icons.Rounded.Route,
                    containerColor = semantic.driveContainer,
                    contentColor = semantic.onDriveContainer,
                    accentColor = semantic.driveAccent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("kpi_distance_card"),
                )
                KpiMetricCard(
                    title = stringResource(R.string.kpi_time_total),
                    value = CourierNumberUtils.formatDuration(stats.totalDurationMinutes),
                    icon = Icons.Rounded.Schedule,
                    containerColor = semantic.driveContainer,
                    contentColor = semantic.onDriveContainer,
                    accentColor = semantic.driveAccent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("kpi_time_card"),
                )
            }
        }

        // Row 3: Priemerný čistý zárobok €/hod & €/km
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KpiMetricCard(
                    title = stringResource(R.string.kpi_hourly_net),
                    value = stats.netHourlyEur?.let { CourierNumberUtils.formatHourlyEuro(it) } ?: "—",
                    icon = Icons.Rounded.Euro,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    accentColor = semantic.profitAccent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("kpi_hourly_card"),
                )
                KpiMetricCard(
                    title = stringResource(R.string.kpi_per_km_net),
                    value = stats.netPerKmEur?.let { CourierNumberUtils.formatPerKmEuro(it) } ?: "—",
                    icon = Icons.Rounded.Speed,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    accentColor = semantic.driveAccent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("kpi_per_km_card"),
                )
            }
        }

        // Optional average fuel consumption strip when odometer data exists
        if (stats.avgConsumptionLPer100Km != null) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = semantic.fuelContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, semantic.fuelAccent.copy(alpha = 0.25f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = stringResource(R.string.kpi_avg_consumption),
                                tint = semantic.fuelAccent,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.kpi_avg_consumption),
                                style = MaterialTheme.typography.titleSmall,
                                color = semantic.onFuelContainer,
                            )
                        }
                        Text(
                            text = CourierNumberUtils.formatConsumption(stats.avgConsumptionLPer100Km),
                            style = MaterialTheme.typography.titleMedium,
                            color = semantic.onFuelContainer,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        if (stats.shiftsCount == 0 && stats.fuelingsCount == 0) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.DirectionsCar,
                    title = stringResource(R.string.overview_empty_title),
                    hint = stringResource(R.string.overview_empty_hint),
                    modifier = Modifier.widthIn(max = 640.dp),
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun KpiMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.24f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.16f),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(18.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = contentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun slovakShiftCountWord(count: Int): String = when {
    count == 1 -> "zmena"
    count in 2..4 -> "zmeny"
    else -> "zmien"
}

private fun slovakFuelCountWord(count: Int): String = when {
    count == 1 -> "tankovanie"
    count in 2..4 -> "tankovania"
    else -> "tankovaní"
}
