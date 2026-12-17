package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.ReachabilityGraph
import com.example.localization.AppStrings
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.WarningAmber

@Composable
fun WarDashboardScreen(
    world: WorldState,
    languageCode: LanguageCode,
    strings: AppStrings,
    onDeclareWar: (String) -> Unit,
    onAttackTerritory: (String) -> Unit,
    onFabricateClaim: (String) -> Unit,
    onOfferPeace: (String, Boolean) -> Unit,
    onAcceptPeaceOffer: (String) -> Unit,
    onRejectPeaceOffer: (String) -> Unit,
    onBackToMap: () -> Unit
) {
    BackHandler(onBack = onBackToMap)
    val player = world.playerCountry ?: return
    val activeWars = world.wars.filter {
        it.active && (it.attackerId == player.id || it.defenderId == player.id ||
            it.coalitionAttackerIds.contains(player.id) || it.coalitionDefenderIds.contains(player.id))
    }

    var expandedWarId by remember(activeWars) {
        mutableStateOf(activeWars.firstOrNull()?.id)
    }
    var selectedTargetTerritoryByWar by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var declareWarConfirmTarget by remember { mutableStateOf<Country?>(null) }

    val nonWarTargets = remember(world, activeWars) {
        val engagedIds = activeWars.flatMap { listOf(it.attackerId, it.defenderId) + it.coalitionAttackerIds + it.coalitionDefenderIds }.toSet()
        world.countries.values
            .filter { it.id != player.id && !engagedIds.contains(it.id) }
            .sortedByDescending { ReachabilityGraph.checkAttackEligibility(world, player.id, it.id).allowed }
    }

    Scaffold(
        topBar = {
            ScreenScaffoldHeader(
                title = "${player.name} — ${strings.warDashboard}",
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
                        title = strings.activeWars,
                        value = "${activeWars.size}",
                        subtitle = "${strings.militaryPower}: ${player.militaryPower.toInt()}",
                        icon = Icons.Filled.Gavel,
                        accentColor = if (activeWars.isNotEmpty()) DangerCrimson else PositiveGreen,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        title = "War Exhaustion",
                        value = "${player.warExhaustion.toInt()}%",
                        subtitle = "${strings.territoriesLabel}: ${world.territoriesOf(player.id).size}",
                        icon = Icons.Filled.LocalFireDepartment,
                        accentColor = if (player.warExhaustion >= 50.0) DangerCrimson else WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (activeWars.isEmpty()) {
                item {
                    ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Peace in the Realm", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "You have no active wars. Choose an eligible target below to declare war and launch territorial campaigns.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(activeWars, key = { it.id }) { war ->
                    val att = world.countries[war.attackerId]
                    val def = world.countries[war.defenderId]
                    val isPlayerAttacker = war.attackerId == player.id || war.coalitionAttackerIds.contains(player.id)
                    val enemyId = if (isPlayerAttacker) war.defenderId else war.attackerId
                    val enemy = world.countries[enemyId]
                    val playerScore = if (isPlayerAttacker) war.attackerScore else war.defenderScore
                    val duration = (world.tickDay - war.startDay).coerceAtLeast(1)
                    val isExpanded = expandedWarId == war.id

                    val enemyTerritories = world.territoriesOf(enemyId)
                    val eligibleIds = ReachabilityGraph.eligibleAttackTerritories(world, player.id, enemyId).map { it.id }.toSet()
                    val selectedTerrId = selectedTargetTerritoryByWar[war.id]
                        ?.takeIf { enemyTerritories.any { t -> t.id == it } }
                        ?: enemyTerritories.firstOrNull { eligibleIds.contains(it.id) }?.id

                    ElevatedCard(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("war_card_${war.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // War Header: Attacker vs Defender
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (att != null) CountryFlagBadge(att, Modifier.size(width = 34.dp, height = 22.dp))
                                Text(
                                    "${att?.name ?: war.attackerId} vs ${def?.name ?: war.defenderId}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (def != null) CountryFlagBadge(def, Modifier.size(width = 34.dp, height = 22.dp))
                            }

                            // Status, Duration, Progress, Strength, Cost
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${strings.warDuration}: ${duration}d • ${if (war.overseas) "Naval Front" else "Land Front"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "War Score: ${playerScore.toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (playerScore >= 50.0) PositiveGreen else DangerCrimson,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (playerScore / 100.0).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = if (playerScore >= 50.0) PositiveGreen else DangerCrimson
                            )
                            Text(
                                "Strength: ${player.militaryPower.toInt()} vs ${enemy?.militaryPower?.toInt() ?: 0} • ${strings.warCost}: ${formatCoins(if (isPlayerAttacker) war.warCostAttacker else war.warCostDefender)}",
                                style = MaterialTheme.typography.labelSmall
                            )

                            if (war.coalitionAttackerIds.isNotEmpty() || war.coalitionDefenderIds.isNotEmpty()) {
                                val alliesEn = (war.coalitionAttackerIds + war.coalitionDefenderIds)
                                    .mapNotNull { world.countries[it]?.name }
                                    .joinToString(", ")
                                Text("Coalition Allies: $alliesEn", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }

                            if (war.capturedByAttackerIds.isNotEmpty() || war.capturedByDefenderIds.isNotEmpty()) {
                                Text(
                                    "${strings.territoryChanges}: ${war.capturedByAttackerIds.size} captured by attacker, ${war.capturedByDefenderIds.size} by defender",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            // Incoming AI Peace Offer Banner
                            if (war.pendingPeaceOfferFromId != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            strings.peaceNegotiations,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            if (languageCode == LanguageCode.BN) war.pendingPeaceOfferTermsBn else war.pendingPeaceOfferTermsEn,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onAcceptPeaceOffer(war.id) },
                                                colors = ButtonDefaults.buttonColors(containerColor = PositiveGreen),
                                                modifier = Modifier.weight(1f).height(48.dp).testTag("accept_peace_${war.id}")
                                            ) {
                                                Text(strings.acceptPeace)
                                            }
                                            OutlinedButton(
                                                onClick = { onRejectPeaceOffer(war.id) },
                                                modifier = Modifier.weight(1f).height(48.dp).testTag("reject_peace_${war.id}")
                                            ) {
                                                Text(strings.rejectPeace)
                                            }
                                        }
                                    }
                                }
                            }

                            // Primary War Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { expandedWarId = if (isExpanded) null else war.id },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("view_war_details_${war.id}")
                                ) {
                                    Text(strings.viewWarDetails, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Button(
                                    onClick = { onOfferPeace(war.id, true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = PositiveGreen),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("offer_peace_${war.id}")
                                ) {
                                    Text(strings.offerPeace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            // Expanded War Details: Territory Selection & Conquest Attack
                            if (isExpanded) {
                                HorizontalDivider()
                                Text(
                                    "${strings.eligibleTargets} (${eligibleIds.size}/${enemyTerritories.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                enemyTerritories.forEach { terr ->
                                    val elig = ReachabilityGraph.checkTerritoryAttackEligibility(world, player.id, terr.id)
                                    val isChosen = selectedTerrId == terr.id
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isChosen) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedTargetTerritoryByWar = selectedTargetTerritoryByWar + (war.id to terr.id)
                                            }
                                            .testTag("select_enemy_territory_${terr.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                if (elig.allowed) Icons.Filled.GpsFixed else Icons.Filled.Lock,
                                                contentDescription = null,
                                                tint = if (elig.allowed) DangerCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    "${terr.name} (${formatArea(terr.areaKm2)})",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium
                                                )
                                                Text(
                                                    if (languageCode == LanguageCode.BN) elig.reasonBn else elig.reasonEn,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (elig.allowed) MaterialTheme.colorScheme.onSurfaceVariant else DangerCrimson
                                                )
                                            }
                                        }
                                    }
                                }

                                if (selectedTerrId != null) {
                                    val selTerr = world.territories[selectedTerrId]
                                    val selElig = ReachabilityGraph.checkTerritoryAttackEligibility(world, player.id, selectedTerrId)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { onAttackTerritory(selectedTerrId) },
                                            enabled = selElig.allowed,
                                            colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                                            modifier = Modifier.weight(1.2f).height(48.dp).testTag("war_attack_territory_button")
                                        ) {
                                            Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("${strings.attackTerritory}: ${selTerr?.name ?: ""}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (selTerr != null && !selTerr.claimCountryIds.contains(player.id)) {
                                            OutlinedButton(
                                                onClick = { onFabricateClaim(selectedTerrId) },
                                                modifier = Modifier.weight(0.8f).height(48.dp)
                                            ) {
                                                Text(strings.fabricateClaim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Declare New War", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(nonWarTargets, key = { it.id }) { target ->
                val check = ReachabilityGraph.checkAttackEligibility(world, player.id, target.id)
                ElevatedCard(shape = RoundedCornerShape(12.dp)) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CountryFlagBadge(target, modifier = Modifier.size(width = 36.dp, height = 24.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${target.name} • Power ${target.militaryPower.toInt()} • ${world.territoriesOf(target.id).size} ${strings.territoriesLabel}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                if (languageCode == LanguageCode.BN) check.reasonBn else check.reasonEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (check.allowed) MaterialTheme.colorScheme.onSurfaceVariant else DangerCrimson
                            )
                        }
                        Button(
                            onClick = { declareWarConfirmTarget = target },
                            enabled = check.allowed,
                            colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                            modifier = Modifier.height(48.dp).testTag("war_declare_${target.id}")
                        ) {
                            Text(strings.declareWar)
                        }
                    }
                }
            }
        }
    }

    val confirmTarget = declareWarConfirmTarget
    if (confirmTarget != null) {
        val check = ReachabilityGraph.checkAttackEligibility(world, player.id, confirmTarget.id)
        val defAllies = world.countries.values.filter {
            it.id != player.id && it.id != confirmTarget.id && world.getRelation(confirmTarget.id, it.id).alliance
        }
        AlertDialog(
            onDismissRequest = { declareWarConfirmTarget = null },
            title = { Text("${strings.declareWarConfirmTitle} (${confirmTarget.name})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${strings.militaryPower}: ${player.militaryPower.toInt()} vs ${confirmTarget.militaryPower.toInt()}")
                    Text("${strings.territoriesLabel}: ${world.territoriesOf(confirmTarget.id).size} (${formatArea(confirmTarget.areaKm2)})")
                    Text(if (languageCode == LanguageCode.BN) check.reasonBn else check.reasonEn)
                    if (defAllies.isNotEmpty()) {
                        Text(
                            "Warning — Defensive Allies may join: ${defAllies.joinToString { it.name }}",
                            color = DangerCrimson,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        declareWarConfirmTarget = null
                        onDeclareWar(confirmTarget.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                    modifier = Modifier.height(48.dp).testTag("confirm_declare_war_button")
                ) {
                    Text(strings.declareWar)
                }
            },
            dismissButton = {
                TextButton(onClick = { declareWarConfirmTarget = null }, modifier = Modifier.height(48.dp)) {
                    Text("Cancel")
                }
            }
        )
    }
}
