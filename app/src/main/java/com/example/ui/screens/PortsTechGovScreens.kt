package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.ReachabilityGraph
import com.example.localization.AppStrings
import com.example.model.*
import com.example.ui.components.MetricStatCard
import com.example.ui.components.ScreenScaffoldHeader
import com.example.ui.components.formatCoins
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.WarningAmber

@Composable
fun PortsAndTradeScreen(
    world: WorldState,
    strings: AppStrings,
    onBuildPort: (String) -> Unit,
    onUpgradePort: (String) -> Unit,
    onEstablishTrade: (String) -> Unit,
    onBackToMap: () -> Unit
) {
    BackHandler(onBack = onBackToMap)
    val player = world.playerCountry ?: return
    var newPortName by remember { mutableStateOf("${player.name} Harbor") }
    val activeRoutes = world.tradeRoutes.filter { it.fromCountryId == player.id || it.toCountryId == player.id }
    val potentialPartners = world.countries.values.filter { c ->
        c.id != player.id && activeRoutes.none { it.fromCountryId == c.id || it.toCountryId == c.id }
    }.sortedByDescending { world.getRelation(player.id, it.id).score }

    Scaffold(
        topBar = {
            ScreenScaffoldHeader(
                title = "${player.name} — ${strings.portsTrade}",
                strings = strings,
                onBackToMap = onBackToMap
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricStatCard(
                        title = strings.ports,
                        value = if (player.coastal) "${player.ports.size}" else strings.landlocked,
                        subtitle = "Capacity: ${player.portCapacity}",
                        icon = Icons.Filled.Anchor,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        title = "Maritime Access",
                        value = if (ReachabilityGraph.hasMaritimeAccess(world, player)) "Valid" else "None",
                        subtitle = "${activeRoutes.size} Active Routes",
                        icon = Icons.Filled.DirectionsBoat,
                        accentColor = if (ReachabilityGraph.hasMaritimeAccess(world, player)) PositiveGreen else WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.buildPort, style = MaterialTheme.typography.titleMedium)
                        if (!player.coastal) {
                            Text(
                                "This country is landlocked. Secure coastal territory or a Military Access treaty with a coastal ally to access overseas trade.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DangerCrimson
                            )
                        } else {
                            OutlinedTextField(
                                value = newPortName,
                                onValueChange = { newPortName = it },
                                label = { Text("Port Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { onBuildPort(newPortName) },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("build_port_button")
                            ) {
                                Icon(Icons.Filled.Anchor, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("${strings.buildPort} (2,200)")
                            }
                        }

                        player.ports.forEach { port ->
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("${port.name} (Lv.${port.level})", style = MaterialTheme.typography.titleSmall)
                                    Text("Capacity: ${port.capacity}", style = MaterialTheme.typography.bodySmall)
                                }
                                FilledTonalButton(
                                    onClick = { onUpgradePort(port.id) },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("${strings.upgradePort} (${1500 * port.level})")
                                }
                            }
                        }
                    }
                }
            }

            item { Text("Active Trade Routes (${activeRoutes.size})", style = MaterialTheme.typography.titleMedium) }
            items(activeRoutes, key = { it.id }) { route ->
                val otherId = if (route.fromCountryId == player.id) route.toCountryId else route.fromCountryId
                val otherName = world.countries[otherId]?.name ?: otherId
                ElevatedCard(shape = RoundedCornerShape(12.dp)) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("$otherName • ${route.resourceType}", style = MaterialTheme.typography.titleSmall)
                            Text(if (route.maritime) "Sea Lane" else "Land Corridor", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("+${route.dailyValue.toInt()}/d", style = MaterialTheme.typography.labelLarge, color = PositiveGreen)
                    }
                }
            }

            item { Text("Establish New Trade Route (750 Coins)", style = MaterialTheme.typography.titleMedium) }
            items(potentialPartners.take(10), key = { it.id }) { partner ->
                val isLand = player.neighborIds.contains(partner.id)
                val eligible = isLand || (ReachabilityGraph.hasMaritimeAccess(world, player) && ReachabilityGraph.hasMaritimeAccess(world, partner))
                ElevatedCard(shape = RoundedCornerShape(12.dp)) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(partner.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (isLand) "Land Border" else if (eligible) "Maritime Route Available" else "Requires Operational Ports",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (eligible) MaterialTheme.colorScheme.onSurfaceVariant else DangerCrimson
                            )
                        }
                        FilledTonalButton(
                            onClick = { onEstablishTrade(partner.id) },
                            enabled = eligible,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(strings.tradeAgreement)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TechnologyScreen(
    world: WorldState,
    strings: AppStrings,
    onStartUpgrade: (UpgradeCategory) -> Unit,
    onBackToMap: () -> Unit
) {
    BackHandler(onBack = onBackToMap)
    val player = world.playerCountry ?: return
    val playerQueue = world.upgradeQueue.filter { it.countryId == player.id }

    Scaffold(
        topBar = {
            ScreenScaffoldHeader(
                title = "${player.name} — ${strings.technology}",
                strings = strings,
                onBackToMap = onBackToMap
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                MetricStatCard(
                    title = strings.treasury,
                    value = formatCoins(player.treasury),
                    subtitle = "${strings.techLevel}: ${player.techLevel} • ${strings.infrastructure}: ${player.infrastructure}",
                    icon = Icons.Filled.Science,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            items(UpgradeCategory.entries, key = { it.name }) { category ->
                val activeProj = playerQueue.firstOrNull { it.category == category }
                val levelText = when (category) {
                    UpgradeCategory.ECONOMY -> "GDP ${player.gdp.toInt()}B"
                    UpgradeCategory.EDUCATION -> "Lv.${player.education}"
                    UpgradeCategory.HEALTHCARE -> "Lv.${player.healthcare}"
                    UpgradeCategory.INFRASTRUCTURE -> "Lv.${player.infrastructure}"
                    UpgradeCategory.TECHNOLOGY -> "Lv.${player.techLevel}"
                    UpgradeCategory.AGRICULTURE -> "Lv.${player.agriculture}"
                    UpgradeCategory.PORTS -> if (player.coastal) "${player.ports.size} Ports" else strings.landlocked
                    UpgradeCategory.MILITARY -> "Train Lv.${player.trainingLevel}"
                    UpgradeCategory.DEFENCE -> "Def ${player.defence}"
                    UpgradeCategory.INDUSTRY -> "Lv.${player.industry}"
                }
                ElevatedCard(shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${strings.upgradeName(category)} ($levelText)", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Cost: ${formatCoins(category.baseCost)} • Duration: ${category.baseDurationDays} days",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (activeProj == null) {
                                Button(
                                    onClick = { onStartUpgrade(category) },
                                    enabled = player.treasury >= category.baseCost && (category != UpgradeCategory.PORTS || player.coastal),
                                    modifier = Modifier.height(48.dp).testTag("upgrade_${category.name.lowercase()}")
                                ) {
                                    Text(strings.startUpgrade)
                                }
                            }
                        }
                        if (activeProj != null) {
                            val progress = 1f - (activeProj.remainingDays.toFloat() / activeProj.totalDays.coerceAtLeast(1))
                            Text("In Progress — ${activeProj.remainingDays} days left", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GovernmentScreen(
    world: WorldState,
    strings: AppStrings,
    onEnactAction: (String) -> Unit,
    onChangeGovType: (GovernmentType) -> Unit,
    onBackToMap: () -> Unit
) {
    BackHandler(onBack = onBackToMap)
    val player = world.playerCountry ?: return
    val crisisRisk = player.stability < 35.0 || player.approval < 35.0

    Scaffold(
        topBar = {
            ScreenScaffoldHeader(
                title = "${player.name} — ${strings.government}",
                strings = strings,
                onBackToMap = onBackToMap
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            if (crisisRisk) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = DangerCrimson)
                            Text(
                                "Revolution Warning: Low stability or approval may trigger protests, independence movements, or regime collapse!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            item {
                ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Political & Social Indicators", style = MaterialTheme.typography.titleMedium)
                        GaugeBar(strings.stability, player.stability / 100.0, PositiveGreen)
                        GaugeBar(strings.happiness, player.happiness / 100.0, MaterialTheme.colorScheme.primary)
                        GaugeBar(strings.approval, player.approval / 100.0, MaterialTheme.colorScheme.tertiary)
                        GaugeBar(strings.corruption, player.corruption / 100.0, DangerCrimson)
                        GaugeBar("War Exhaustion", player.warExhaustion / 100.0, WarningAmber)
                    }
                }
            }

            item {
                ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Governance Actions", style = MaterialTheme.typography.titleMedium)
                        Button(
                            onClick = { onEnactAction("REFORM") },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("${strings.enactReforms} (1,200)")
                        }
                        FilledTonalButton(
                            onClick = { onEnactAction("ANTICORRUPTION") },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("${strings.antiCorruptionDrive} (1,000)")
                        }
                        OutlinedButton(
                            onClick = { onEnactAction("FESTIVAL") },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("${strings.festivalSubsidy} (900)")
                        }
                    }
                }
            }

            item {
                ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${strings.changeGovernment} (1,500 Coins)", style = MaterialTheme.typography.titleMedium)
                        GovernmentType.entries.forEach { gov ->
                            val selected = player.governmentType == gov
                            OutlinedButton(
                                onClick = { onChangeGovType(gov) },
                                enabled = !selected,
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text(
                                    "${strings.govName(gov)} • Tax ${(gov.taxEfficiency * 100).toInt()}% • Mil ${(gov.militaryBonus * 100).toInt()}%" +
                                        if (selected) " (Active)" else ""
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GaugeBar(label: String, fraction: Double, color: androidx.compose.ui.graphics.Color) {
    val pct = (fraction * 100).toInt().coerceIn(0, 100)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("$pct%", style = MaterialTheme.typography.labelMedium)
        }
        LinearProgressIndicator(
            progress = { fraction.toFloat().coerceIn(0f, 1f) },
            color = color,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
