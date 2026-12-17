package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.SimulationEngine
import com.example.localization.AppStrings
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.WarningAmber

@Composable
fun CountryDashboardScreen(
    world: WorldState,
    strings: AppStrings,
    onNavigate: (GameScreen) -> Unit,
    onBackToMap: () -> Unit
) {
    BackHandler(onBack = onBackToMap)
    val player = world.playerCountry ?: return
    val overallRank = remember(world) {
        SimulationEngine.computeRankings(world, LeaderboardCategory.OVERALL_GLOBAL_POWER)
            .firstOrNull { it.id == player.id }?.rank ?: 1
    }
    val ownedTerritories = remember(world, player.id) { world.territoriesOf(player.id) }
    val activeProjects = world.upgradeQueue.filter { it.countryId == player.id }
    val activeWars = world.wars.filter {
        it.active && (it.attackerId == player.id || it.defenderId == player.id ||
            it.coalitionAttackerIds.contains(player.id) || it.coalitionDefenderIds.contains(player.id))
    }

    Scaffold(
        topBar = {
            ScreenScaffoldHeader(
                title = "${player.name} — ${strings.dashboard}",
                strings = strings,
                onBackToMap = onBackToMap
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CountryFlagBadge(player, modifier = Modifier.size(width = 56.dp, height = 36.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "${player.name} (${strings.govName(player.governmentType)})",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                "${player.continent} • Global Rank #$overallRank • ${ownedTerritories.size} ${strings.territoriesLabel} • ${if (player.coastal) strings.coastal else strings.landlocked}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (player.recoveryDays > 0) {
                                AssistChip(
                                    onClick = {},
                                    label = { Text("Post-War Recovery: ${player.recoveryDays}d") }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricStatCard(
                        title = strings.treasury,
                        value = formatCoins(player.treasury),
                        subtitle = "${if (player.lastNetIncome >= 0) "+" else ""}${player.lastNetIncome.toInt()}/d",
                        icon = Icons.Filled.AccountBalanceWallet,
                        accentColor = if (player.lastNetIncome >= 0) PositiveGreen else DangerCrimson,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        title = strings.gdp,
                        value = "${player.gdp.toInt()} B",
                        subtitle = "${strings.inflation}: ${String.format("%.1f", player.inflationRate)}%",
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricStatCard(
                        title = strings.population,
                        value = formatPopulation(player.population),
                        subtitle = formatArea(player.areaKm2),
                        icon = Icons.Filled.Groups,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        title = strings.militaryPower,
                        value = "${player.militaryPower.toInt()}",
                        subtitle = "A:${player.army} N:${player.navy} AF:${player.airForce}",
                        icon = Icons.Filled.Security,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricStatCard(
                        title = strings.stability,
                        value = "${player.stability.toInt()}%",
                        subtitle = "${strings.approval}: ${player.approval.toInt()}%",
                        icon = Icons.Filled.Shield,
                        accentColor = if (player.stability >= 60) PositiveGreen else WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        title = strings.happiness,
                        value = "${player.happiness.toInt()}%",
                        subtitle = "${strings.corruption}: ${player.corruption.toInt()}%",
                        icon = Icons.Filled.Mood,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "${strings.territoriesLabel} (${ownedTerritories.size} • ${formatArea(player.areaKm2)})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        ownedTerritories.forEach { terr ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = buildString {
                                            append(terr.name)
                                            if (terr.isCapital) append(" ★")
                                            if (terr.ownerCountryId != terr.originalCountryId) append(" (Conquered)")
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        "Pop ${formatPopulation(terr.population)} • Def +${terr.defenseBonus}% • ${if (terr.coastal) strings.coastal else strings.landlocked}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(formatArea(terr.areaKm2), style = MaterialTheme.typography.labelMedium)
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }

            item {
                ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("National Resources", style = MaterialTheme.typography.titleMedium)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Food: ${player.resources.food.toInt()}", style = MaterialTheme.typography.labelMedium)
                            Text("Iron: ${player.resources.iron.toInt()}", style = MaterialTheme.typography.labelMedium)
                            Text("Energy: ${player.resources.energy.toInt()}", style = MaterialTheme.typography.labelMedium)
                            Text("Minerals: ${player.resources.rareMinerals.toInt()}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            item {
                ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Active Projects (${activeProjects.size}) & Wars (${activeWars.size})", style = MaterialTheme.typography.titleMedium)
                        if (activeProjects.isEmpty()) {
                            Text("No active upgrades in queue.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            activeProjects.forEach { proj ->
                                val pct = 1f - (proj.remainingDays.toFloat() / proj.totalDays.coerceAtLeast(1))
                                Text("${strings.upgradeName(proj.category)} — ${proj.remainingDays}d left", style = MaterialTheme.typography.bodySmall)
                                LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth())
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { onNavigate(GameScreen.ECONOMY) }, modifier = Modifier.weight(1f)) { Text(strings.economy) }
                            FilledTonalButton(onClick = { onNavigate(GameScreen.TECHNOLOGY) }, modifier = Modifier.weight(1f)) { Text(strings.technology) }
                            FilledTonalButton(onClick = { onNavigate(GameScreen.WAR_DASHBOARD) }, modifier = Modifier.weight(1f)) { Text(strings.warDashboard) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onNavigate(GameScreen.MILITARY) }, modifier = Modifier.weight(1f)) { Text(strings.military) }
                            OutlinedButton(onClick = { onNavigate(GameScreen.PORTS_AND_TRADE) }, modifier = Modifier.weight(1f)) { Text(strings.portsTrade) }
                            OutlinedButton(onClick = { onNavigate(GameScreen.DIPLOMACY) }, modifier = Modifier.weight(1f)) { Text(strings.diplomacy) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EconomyScreen(
    world: WorldState,
    strings: AppStrings,
    onSetTaxRate: (Double) -> Unit,
    onUpdateBudget: (BudgetAllocation) -> Unit,
    onBorrowCoins: () -> Unit,
    onRepayDebt: () -> Unit,
    onBackToMap: () -> Unit
) {
    BackHandler(onBack = onBackToMap)
    val player = world.playerCountry ?: return
    var taxSlider by remember(player.taxRate) { mutableFloatStateOf(player.taxRate.toFloat()) }
    var budget by remember(player.budget) { mutableStateOf(player.budget) }

    Scaffold(
        topBar = {
            ScreenScaffoldHeader(
                title = "${player.name} — ${strings.economy}",
                strings = strings,
                onBackToMap = onBackToMap
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricStatCard(
                        title = "${strings.treasury} (${player.coinName})",
                        value = formatCoins(player.treasury),
                        subtitle = "${if (player.lastNetIncome >= 0) "+" else ""}${player.lastNetIncome.toInt()}/day",
                        accentColor = if (player.lastNetIncome >= 0) PositiveGreen else DangerCrimson,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        title = strings.debt,
                        value = formatCoins(player.debt),
                        subtitle = "${strings.inflation}: ${String.format("%.1f", player.inflationRate)}%",
                        accentColor = if (player.debt > player.gdp) WarningAmber else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricStatCard(
                        title = "Exports / day",
                        value = formatCoins(player.tradeExportVolume),
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        title = "Imports / day",
                        value = formatCoins(player.tradeImportVolume),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${strings.taxRate}: ${taxSlider.toInt()}%", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Higher taxes raise revenue but increase public tax pressure and lower happiness.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = taxSlider,
                            onValueChange = { taxSlider = it },
                            onValueChangeFinished = { onSetTaxRate(taxSlider.toDouble()) },
                            valueRange = 5f..45f,
                            modifier = Modifier.testTag("economy_tax_slider")
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilledTonalButton(
                                onClick = onBorrowCoins,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("economy_borrow_button")
                            ) {
                                Text(strings.borrowCoins)
                            }
                            OutlinedButton(
                                onClick = onRepayDebt,
                                enabled = player.debt > 0.0 && player.treasury >= 200.0,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("economy_repay_button")
                            ) {
                                Text(strings.repayDebt)
                            }
                        }
                    }
                }
            }

            item {
                ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("National Budget Allocation", style = MaterialTheme.typography.titleMedium)
                            Text("Total: ${budget.totalPercent}%", style = MaterialTheme.typography.labelMedium)
                        }
                        BudgetSliderRow("Military", budget.militaryPercent) { v ->
                            budget = budget.copy(militaryPercent = v); onUpdateBudget(budget)
                        }
                        BudgetSliderRow("Education", budget.educationPercent) { v ->
                            budget = budget.copy(educationPercent = v); onUpdateBudget(budget)
                        }
                        BudgetSliderRow("Healthcare", budget.healthcarePercent) { v ->
                            budget = budget.copy(healthcarePercent = v); onUpdateBudget(budget)
                        }
                        BudgetSliderRow("Infrastructure", budget.infrastructurePercent) { v ->
                            budget = budget.copy(infrastructurePercent = v); onUpdateBudget(budget)
                        }
                        BudgetSliderRow("Research", budget.researchPercent) { v ->
                            budget = budget.copy(researchPercent = v); onUpdateBudget(budget)
                        }
                        BudgetSliderRow("Administration", budget.administrationPercent) { v ->
                            budget = budget.copy(administrationPercent = v); onUpdateBudget(budget)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetSliderRow(label: String, value: Int, onChange: (Int) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text("$value%", style = MaterialTheme.typography.labelMedium)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = 5f..45f
        )
    }
}
