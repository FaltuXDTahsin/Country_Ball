package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import com.example.ui.components.CountryFlagBadge
import com.example.ui.components.MetricStatCard
import com.example.ui.components.ScreenScaffoldHeader
import com.example.ui.components.formatArea
import com.example.ui.components.formatCoins
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.PositiveGreen

@Composable
fun MilitaryScreen(
    world: WorldState,
    languageCode: LanguageCode,
    strings: AppStrings,
    onRecruitBranch: (String) -> Unit,
    onDeclareWar: (String) -> Unit,
    onLaunchOffensive: (String) -> Unit,
    onProposePeace: (String) -> Unit,
    onOpenWarDashboard: () -> Unit,
    onBackToMap: () -> Unit
) {
    BackHandler(onBack = onBackToMap)
    val player = world.playerCountry ?: return
    val activeWars = world.wars.filter {
        it.active && (it.attackerId == player.id || it.defenderId == player.id ||
            it.coalitionAttackerIds.contains(player.id) || it.coalitionDefenderIds.contains(player.id))
    }
    val potentialTargets = remember(world) {
        world.countries.values.filter { it.id != player.id }.sortedBy { it.name }
    }
    var declareConfirmTarget by remember { mutableStateOf<Country?>(null) }

    Scaffold(
        topBar = {
            ScreenScaffoldHeader(
                title = "${player.name} — ${strings.military}",
                strings = strings,
                onBackToMap = onBackToMap,
                actions = {
                    TextButton(onClick = onOpenWarDashboard) {
                        Text(strings.warDashboard)
                    }
                }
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
                        title = strings.militaryPower,
                        value = "${player.militaryPower.toInt()}",
                        subtitle = "Mil Tech Lv.${player.militaryTech} • Train Lv.${player.trainingLevel}",
                        icon = Icons.Filled.Security,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        title = strings.treasury,
                        value = formatCoins(player.treasury),
                        subtitle = "War Exhaustion: ${player.warExhaustion.toInt()}%",
                        icon = Icons.Filled.AccountBalanceWallet,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Military Branches", style = MaterialTheme.typography.titleMedium)
                        BranchRow(strings.army, "${player.army} Regiments", "900", true) { onRecruitBranch("ARMY") }
                        BranchRow(
                            strings.navy,
                            if (player.hasOperationalPort) "${player.navy} Vessels" else "Port Required",
                            "1,250",
                            player.hasOperationalPort
                        ) { onRecruitBranch("NAVY") }
                        BranchRow(strings.airForce, "${player.airForce} Squadrons", "1,500", true) { onRecruitBranch("AIR") }
                        BranchRow(strings.defence, "${player.defence} Bastions", "850", true) { onRecruitBranch("DEFENCE") }
                    }
                }
            }

            if (activeWars.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.activeWars, style = MaterialTheme.typography.titleLarge, color = DangerCrimson)
                        FilledTonalButton(onClick = onOpenWarDashboard, modifier = Modifier.height(48.dp)) {
                            Text(strings.warDashboard)
                        }
                    }
                }
                items(activeWars, key = { it.id }) { war ->
                    val isPlayerAttacker = war.attackerId == player.id || war.coalitionAttackerIds.contains(player.id)
                    val enemyId = if (isPlayerAttacker) war.defenderId else war.attackerId
                    val enemy = world.countries[enemyId]
                    val playerScore = if (isPlayerAttacker) war.attackerScore else war.defenderScore
                    ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("vs ${enemy?.name ?: enemyId}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(if (war.overseas) "Overseas Campaign" else "Land Front", style = MaterialTheme.typography.labelMedium)
                            }
                            Text("Campaign Momentum: ${playerScore.toInt()}% (${strings.conquerGoalHint})", style = MaterialTheme.typography.bodySmall)
                            LinearProgressIndicator(
                                progress = { (playerScore / 100.0).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = DangerCrimson
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onLaunchOffensive(war.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                                    modifier = Modifier.weight(1.1f).height(48.dp)
                                ) {
                                    Text(strings.launchOffensive)
                                }
                                Button(
                                    onClick = { onProposePeace(war.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = PositiveGreen),
                                    modifier = Modifier.weight(0.9f).height(48.dp)
                                ) {
                                    Text(strings.proposePeace)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Campaign Targets & Reachability", style = MaterialTheme.typography.titleMedium)
            }
            items(potentialTargets, key = { it.id }) { target ->
                val existingWar = activeWars.firstOrNull {
                    it.attackerId == target.id || it.defenderId == target.id ||
                        it.coalitionAttackerIds.contains(target.id) || it.coalitionDefenderIds.contains(target.id)
                }
                val check = ReachabilityGraph.checkAttackEligibility(world, player.id, target.id)
                ElevatedCard(shape = RoundedCornerShape(12.dp)) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CountryFlagBadge(target, Modifier.size(width = 34.dp, height = 22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${target.name} (Power ${target.militaryPower.toInt()})",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (languageCode == LanguageCode.BN) check.reasonBn else check.reasonEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (check.allowed || existingWar != null) MaterialTheme.colorScheme.onSurfaceVariant else DangerCrimson
                            )
                        }
                        if (existingWar != null) {
                            Button(
                                onClick = { onLaunchOffensive(existingWar.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(strings.launchOffensive)
                            }
                        } else {
                            Button(
                                onClick = { declareConfirmTarget = target },
                                enabled = check.allowed,
                                colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(strings.declareWar)
                            }
                        }
                    }
                }
            }
        }
    }

    val confirmTarget = declareConfirmTarget
    if (confirmTarget != null) {
        val check = ReachabilityGraph.checkAttackEligibility(world, player.id, confirmTarget.id)
        AlertDialog(
            onDismissRequest = { declareConfirmTarget = null },
            title = { Text("${strings.declareWarConfirmTitle} (${confirmTarget.name})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${strings.militaryPower}: ${player.militaryPower.toInt()} vs ${confirmTarget.militaryPower.toInt()}")
                    Text("${strings.territoriesLabel}: ${world.territoriesOf(confirmTarget.id).size} (${formatArea(confirmTarget.areaKm2)})")
                    Text(if (languageCode == LanguageCode.BN) check.reasonBn else check.reasonEn)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        declareConfirmTarget = null
                        onDeclareWar(confirmTarget.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                    modifier = Modifier.height(48.dp)
                ) { Text(strings.declareWar) }
            },
            dismissButton = {
                TextButton(onClick = { declareConfirmTarget = null }, modifier = Modifier.height(48.dp)) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BranchRow(
    title: String,
    stat: String,
    cost: String,
    enabled: Boolean,
    onBuild: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(stat, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        FilledTonalButton(
            onClick = onBuild,
            enabled = enabled,
            modifier = Modifier.height(48.dp).testTag("recruit_${title.lowercase()}")
        ) {
            Text("+ ($cost)")
        }
    }
}

@Composable
fun DiplomacyScreen(
    world: WorldState,
    strings: AppStrings,
    onSendDiplomatic: (String, String) -> Unit,
    onEstablishTrade: (String) -> Unit,
    onDeclareWar: (String) -> Unit,
    onLaunchOffensive: (String) -> Unit,
    onCancelPact: (String) -> Unit,
    onBackToMap: () -> Unit
) {
    BackHandler(onBack = onBackToMap)
    val player = world.playerCountry ?: return
    var filterStatus by remember { mutableStateOf<RelationStatus?>(null) }
    var declareConfirmTarget by remember { mutableStateOf<Country?>(null) }
    val foreignNations = remember(world, filterStatus) {
        world.countries.values
            .filter { it.id != player.id }
            .filter { c -> filterStatus == null || world.getRelation(player.id, c.id).status == filterStatus }
            .sortedByDescending { world.getRelation(player.id, it.id).score }
    }

    Scaffold(
        topBar = {
            ScreenScaffoldHeader(
                title = "${player.name} — ${strings.diplomacy}",
                strings = strings,
                onBackToMap = onBackToMap
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = filterStatus == null, onClick = { filterStatus = null }, label = { Text("All (${(world.countries.size - 1).coerceAtLeast(0)})") })
                RelationStatus.entries.forEach { st ->
                    FilterChip(
                        selected = filterStatus == st,
                        onClick = { filterStatus = st },
                        label = { Text(strings.relationName(st)) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(foreignNations, key = { it.id }) { target ->
                    val rel = world.getRelation(player.id, target.id)
                    val activeWar = world.wars.firstOrNull {
                        it.active && ((it.attackerId == player.id && it.defenderId == target.id) ||
                            (it.attackerId == target.id && it.defenderId == player.id))
                    }
                    val attackCheck = ReachabilityGraph.checkAttackEligibility(world, player.id, target.id)
                    ElevatedCard(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CountryFlagBadge(target, Modifier.size(width = 34.dp, height = 22.dp))
                                Text(target.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                AssistChip(
                                    onClick = {},
                                    label = { Text("${strings.relationName(rel.status)} (${rel.score})") }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (rel.alliance) SuggestionChip(onClick = {}, label = { Text("Ally") })
                                if (rel.tradeAgreement) SuggestionChip(onClick = {}, label = { Text("Trade") })
                                if (rel.nonAggressionPact) SuggestionChip(onClick = {}, label = { Text("NAP") })
                                if (rel.militaryAccess) SuggestionChip(onClick = {}, label = { Text("Access") })
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { onSendDiplomatic(target.id, "ENVOY") },
                                    modifier = Modifier.height(48.dp)
                                ) { Text("${strings.improveRelations} (500)") }
                                OutlinedButton(
                                    onClick = { onEstablishTrade(target.id) },
                                    enabled = !rel.tradeAgreement,
                                    modifier = Modifier.height(48.dp)
                                ) { Text(strings.tradeAgreement) }
                                OutlinedButton(
                                    onClick = { onSendDiplomatic(target.id, "NAP") },
                                    enabled = !rel.nonAggressionPact,
                                    modifier = Modifier.height(48.dp)
                                ) { Text(strings.nonAggressionPact) }
                                OutlinedButton(
                                    onClick = { onSendDiplomatic(target.id, "ACCESS") },
                                    enabled = !rel.militaryAccess,
                                    modifier = Modifier.height(48.dp)
                                ) { Text(strings.militaryAccess) }
                                FilledTonalButton(
                                    onClick = { onSendDiplomatic(target.id, "ALLIANCE") },
                                    enabled = !rel.alliance,
                                    modifier = Modifier.height(48.dp)
                                ) { Text(strings.formAlliance) }
                                if (rel.alliance || rel.nonAggressionPact) {
                                    OutlinedButton(
                                        onClick = { onCancelPact(target.id) },
                                        modifier = Modifier.height(48.dp)
                                    ) { Text(strings.breakPact) }
                                }
                                if (activeWar != null) {
                                    Button(
                                        onClick = { onLaunchOffensive(activeWar.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                                        modifier = Modifier.height(48.dp)
                                    ) { Text(strings.launchOffensive) }
                                } else {
                                    Button(
                                        onClick = { declareConfirmTarget = target },
                                        enabled = attackCheck.allowed,
                                        colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                                        modifier = Modifier.height(48.dp)
                                    ) { Text(strings.declareWar) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val confirmTarget = declareConfirmTarget
    if (confirmTarget != null) {
        AlertDialog(
            onDismissRequest = { declareConfirmTarget = null },
            title = { Text("${strings.declareWarConfirmTitle} (${confirmTarget.name})") },
            text = {
                Text("${strings.militaryPower}: ${player.militaryPower.toInt()} vs ${confirmTarget.militaryPower.toInt()}")
            },
            confirmButton = {
                Button(
                    onClick = {
                        declareConfirmTarget = null
                        onDeclareWar(confirmTarget.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                    modifier = Modifier.height(48.dp)
                ) { Text(strings.declareWar) }
            },
            dismissButton = {
                TextButton(onClick = { declareConfirmTarget = null }, modifier = Modifier.height(48.dp)) { Text("Cancel") }
            }
        )
    }
}
