package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.ReachabilityGraph
import com.example.engine.SimulationEngine
import com.example.localization.AppStrings
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.PositiveGreen

@Composable
fun WorldMapScreen(
    world: WorldState,
    selectedCountryId: String?,
    selectedTerritoryId: String?,
    mapMode: MapMode,
    themeMode: ThemeMode,
    languageCode: LanguageCode,
    strings: AppStrings,
    onSelectCountry: (String?) -> Unit,
    onSelectRegion: (String?, String?) -> Unit,
    onSwitchPlayerCountry: (String) -> Unit,
    onSetMapMode: (MapMode) -> Unit,
    onSetSpeed: (SimulationSpeed) -> Unit,
    onNavigate: (GameScreen) -> Unit,
    onSaveSlot: (String, String) -> Unit,
    onDeclareWar: (String) -> Unit,
    onAttackTerritory: (String) -> Unit,
    onFabricateClaim: (String) -> Unit,
    onCancelPact: (String) -> Unit,
    onSendDiplomatic: (String, String) -> Unit,
    onEstablishTrade: (String) -> Unit,
    onOfferPeace: (String) -> Unit
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var showCountrySwitcher by remember { mutableStateOf(false) }
    var warConfirmTarget by remember { mutableStateOf<Country?>(null) }

    val selectedCountry = selectedCountryId?.let { world.countries[it] }
    val selectedTerritory = selectedTerritoryId?.let { world.territories[it] }

    Column(modifier = Modifier.fillMaxSize()) {
        TopCommandBar(
            world = world,
            strings = strings,
            onSetSpeed = onSetSpeed,
            onQuickSave = { showSaveDialog = true },
            onOpenMenu = { onNavigate(GameScreen.MAIN_MENU) },
            onOpenCountrySwitcher = { showCountrySwitcher = true }
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val isWide = maxWidth >= 720.dp

            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    CommandNavigationRail(
                        strings = strings,
                        onNavigate = onNavigate
                    )

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        WorldMapCanvas(
                            world = world,
                            selectedCountryId = selectedCountry?.id,
                            selectedTerritoryId = selectedTerritory?.id,
                            mapMode = mapMode,
                            themeMode = themeMode,
                            onSelectCountry = onSelectCountry,
                            onSelectRegion = onSelectRegion
                        )
                        MapModeSelectorBar(
                            mapMode = mapMode,
                            strings = strings,
                            onSetMapMode = onSetMapMode,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        )
                    }

                    if (selectedCountry != null) {
                        CountryInspectorPane(
                            world = world,
                            country = selectedCountry,
                            selectedTerritory = selectedTerritory,
                            languageCode = languageCode,
                            strings = strings,
                            onClose = { onSelectRegion(null, null) },
                            onManage = { onNavigate(GameScreen.COUNTRY_DASHBOARD) },
                            onOpenWarRoom = { onNavigate(GameScreen.WAR_DASHBOARD) },
                            onSelectRegion = onSelectRegion,
                            onSwitchPlayerCountry = onSwitchPlayerCountry,
                            onOpenCountrySwitcher = { showCountrySwitcher = true },
                            onRequestDeclareWar = { warConfirmTarget = selectedCountry },
                            onAttackTerritory = onAttackTerritory,
                            onFabricateClaim = onFabricateClaim,
                            onCancelPact = onCancelPact,
                            onSendDiplomatic = onSendDiplomatic,
                            onEstablishTrade = onEstablishTrade,
                            onOfferPeace = onOfferPeace,
                            modifier = Modifier
                                .width(330.dp)
                                .fillMaxHeight()
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        WorldMapCanvas(
                            world = world,
                            selectedCountryId = selectedCountry?.id,
                            selectedTerritoryId = selectedTerritory?.id,
                            mapMode = mapMode,
                            themeMode = themeMode,
                            onSelectCountry = onSelectCountry,
                            onSelectRegion = onSelectRegion
                        )
                        MapModeSelectorBar(
                            mapMode = mapMode,
                            strings = strings,
                            onSetMapMode = onSetMapMode,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        )
                    }

                    if (selectedCountry != null) {
                        CountryInspectorPane(
                            world = world,
                            country = selectedCountry,
                            selectedTerritory = selectedTerritory,
                            languageCode = languageCode,
                            strings = strings,
                            onClose = { onSelectRegion(null, null) },
                            onManage = { onNavigate(GameScreen.COUNTRY_DASHBOARD) },
                            onOpenWarRoom = { onNavigate(GameScreen.WAR_DASHBOARD) },
                            onSelectRegion = onSelectRegion,
                            onSwitchPlayerCountry = onSwitchPlayerCountry,
                            onOpenCountrySwitcher = { showCountrySwitcher = true },
                            onRequestDeclareWar = { warConfirmTarget = selectedCountry },
                            onAttackTerritory = onAttackTerritory,
                            onFabricateClaim = onFabricateClaim,
                            onCancelPact = onCancelPact,
                            onSendDiplomatic = onSendDiplomatic,
                            onEstablishTrade = onEstablishTrade,
                            onOfferPeace = onOfferPeace,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 310.dp)
                        )
                    }

                    CompactBottomCommandBar(
                        strings = strings,
                        onNavigate = onNavigate
                    )
                }
            }
        }
    }

    val confirmTarget = warConfirmTarget
    val player = world.playerCountry
    if (confirmTarget != null && player != null) {
        val check = ReachabilityGraph.checkAttackEligibility(world, player.id, confirmTarget.id)
        val defAllies = world.countries.values.filter {
            it.id != player.id && it.id != confirmTarget.id && world.getRelation(confirmTarget.id, it.id).alliance
        }
        AlertDialog(
            onDismissRequest = { warConfirmTarget = null },
            title = { Text("${strings.declareWarConfirmTitle} (${confirmTarget.name})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${strings.militaryPower}: ${player.militaryPower.toInt()} vs ${confirmTarget.militaryPower.toInt()}")
                    Text("${strings.territoriesLabel}: ${world.territoriesOf(confirmTarget.id).size} (${formatArea(confirmTarget.areaKm2)})")
                    Text(if (languageCode == LanguageCode.BN) check.reasonBn else check.reasonEn)
                    if (defAllies.isNotEmpty()) {
                        Text(
                            "Defensive allies may join: ${defAllies.joinToString { it.name }}",
                            color = DangerCrimson,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetId = confirmTarget.id
                        warConfirmTarget = null
                        onDeclareWar(targetId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                    modifier = Modifier.height(48.dp).testTag("map_confirm_declare_war")
                ) {
                    Text(strings.declareWar)
                }
            },
            dismissButton = {
                TextButton(onClick = { warConfirmTarget = null }, modifier = Modifier.height(48.dp)) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showCountrySwitcher) {
        CountrySwitcherDialog(
            strings = strings,
            world = world,
            onDismiss = { showCountrySwitcher = false },
            onSelectCountry = { id ->
                showCountrySwitcher = false
                onSwitchPlayerCountry(id)
            }
        )
    }

    if (showSaveDialog) {
        SaveCampaignDialog(
            strings = strings,
            defaultName = "${world.playerCountry?.name ?: "Empire"} - ${strings.dayLabel} ${world.tickDay}",
            onDismiss = { showSaveDialog = false },
            onConfirmSave = { slotId, name ->
                showSaveDialog = false
                onSaveSlot(slotId, name)
            }
        )
    }
}

@Composable
private fun MapModeSelectorBar(
    mapMode: MapMode,
    strings: AppStrings,
    onSetMapMode: (MapMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 4.dp,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MapMode.entries.forEach { mode ->
                FilterChip(
                    selected = mapMode == mode,
                    onClick = { onSetMapMode(mode) },
                    label = { Text(strings.mapModeName(mode), style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("map_mode_${mode.name.lowercase()}")
                )
            }
        }
    }
}

private data class NavDest(val screen: GameScreen, val icon: ImageVector, val label: (AppStrings) -> String)

private val commandDestinations = listOf(
    NavDest(GameScreen.COUNTRY_DASHBOARD, Icons.Filled.Dashboard) { it.dashboard },
    NavDest(GameScreen.WAR_DASHBOARD, Icons.Filled.Gavel) { it.warDashboard },
    NavDest(GameScreen.ECONOMY, Icons.Filled.AccountBalance) { it.economy },
    NavDest(GameScreen.MILITARY, Icons.Filled.Security) { it.military },
    NavDest(GameScreen.DIPLOMACY, Icons.Filled.Handshake) { it.diplomacy },
    NavDest(GameScreen.PORTS_AND_TRADE, Icons.Filled.Anchor) { it.portsTrade },
    NavDest(GameScreen.TECHNOLOGY, Icons.Filled.Science) { it.technology },
    NavDest(GameScreen.GOVERNMENT, Icons.Filled.Policy) { it.government },
    NavDest(GameScreen.GLOBAL_RANKINGS, Icons.Filled.Leaderboard) { it.rankings },
    NavDest(GameScreen.EVENTS, Icons.Filled.Notifications) { it.events },
    NavDest(GameScreen.WORLD_EDITOR, Icons.Filled.EditLocationAlt) { it.worldEditor },
    NavDest(GameScreen.SETTINGS, Icons.Filled.Settings) { it.settings }
)

@Composable
private fun CommandNavigationRail(
    strings: AppStrings,
    onNavigate: (GameScreen) -> Unit
) {
    Surface(
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .width(80.dp)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            commandDestinations.forEach { dest ->
                NavigationRailItem(
                    selected = false,
                    onClick = { onNavigate(dest.screen) },
                    icon = { Icon(dest.icon, contentDescription = dest.label(strings), modifier = Modifier.size(20.dp)) },
                    label = {
                        Text(
                            text = dest.label(strings),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("nav_${dest.screen.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
private fun CompactBottomCommandBar(
    strings: AppStrings,
    onNavigate: (GameScreen) -> Unit
) {
    Surface(
        tonalElevation = 4.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            commandDestinations.forEach { dest ->
                FilledTonalButton(
                    onClick = { onNavigate(dest.screen) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("nav_${dest.screen.name.lowercase()}"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(dest.icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(dest.label(strings), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun CountryInspectorPane(
    world: WorldState,
    country: Country,
    selectedTerritory: Territory?,
    languageCode: LanguageCode,
    strings: AppStrings,
    onClose: () -> Unit,
    onManage: () -> Unit,
    onOpenWarRoom: () -> Unit,
    onSelectRegion: (String?, String?) -> Unit,
    onSwitchPlayerCountry: (String) -> Unit,
    onOpenCountrySwitcher: () -> Unit,
    onRequestDeclareWar: () -> Unit,
    onAttackTerritory: (String) -> Unit,
    onFabricateClaim: (String) -> Unit,
    onCancelPact: (String) -> Unit,
    onSendDiplomatic: (String, String) -> Unit,
    onEstablishTrade: (String) -> Unit,
    onOfferPeace: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isPlayer = country.id == world.playerCountryId
    val rank = remember(world, country.id) {
        SimulationEngine.computeRankings(world, LeaderboardCategory.OVERALL_GLOBAL_POWER)
            .firstOrNull { it.id == country.id }?.rank ?: 1
    }
    val rel = if (!isPlayer && world.playerCountryId.isNotBlank()) world.getRelation(world.playerCountryId, country.id) else null
    val activeWar = world.wars.firstOrNull {
        it.active && (
            (it.attackerId == world.playerCountryId && (it.defenderId == country.id || it.coalitionDefenderIds.contains(country.id))) ||
                (it.defenderId == world.playerCountryId && (it.attackerId == country.id || it.coalitionAttackerIds.contains(country.id))) ||
                (it.coalitionAttackerIds.contains(world.playerCountryId) && (it.defenderId == country.id || it.coalitionDefenderIds.contains(country.id))) ||
                (it.coalitionDefenderIds.contains(world.playerCountryId) && (it.attackerId == country.id || it.coalitionAttackerIds.contains(country.id)))
            )
    }
    val attackCheck = if (!isPlayer && activeWar == null && world.playerCountryId.isNotBlank()) {
        ReachabilityGraph.checkAttackEligibility(world, world.playerCountryId, country.id)
    } else null

    val ownedTerritories = remember(world, country.id) { world.territoriesOf(country.id) }
    val activeTerritory = selectedTerritory?.takeIf { it.ownerCountryId == country.id } ?: ownedTerritories.firstOrNull()

    Surface(
        modifier = modifier,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CountryFlagBadge(country, modifier = Modifier.size(width = 36.dp, height = 24.dp))
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(country.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${country.continent} • #$rank • ${strings.govName(country.governmentType)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (rel != null) {
                    AssistChip(
                        onClick = {},
                        label = {
                            Text("${strings.relationName(rel.status)} (${rel.score})", style = MaterialTheme.typography.labelSmall)
                        }
                    )
                    Spacer(Modifier.width(4.dp))
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Close inspector")
                }
            }

            // Territory selector strip within inspected country
            if (ownedTerritories.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ownedTerritories.forEach { terr ->
                        val chosen = activeTerritory?.id == terr.id
                        val elig = if (!isPlayer && activeWar != null) {
                            ReachabilityGraph.checkTerritoryAttackEligibility(world, world.playerCountryId, terr.id).allowed
                        } else false
                        FilterChip(
                            selected = chosen,
                            onClick = { onSelectRegion(country.id, terr.id) },
                            label = {
                                Text(
                                    text = if (elig) "⚔ ${terr.name}" else terr.name,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            modifier = Modifier.testTag("inspector_terr_${terr.id}")
                        )
                    }
                }
                if (activeTerritory != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                            Text(
                                "${activeTerritory.name} • ${formatArea(activeTerritory.areaKm2)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            val origName = world.countries[activeTerritory.originalCountryId]?.name ?: activeTerritory.originalCountryId
                            Text(
                                "Pop ${formatPopulation(activeTerritory.population)} • Def +${activeTerritory.defenseBonus}% • " +
                                    (if (activeTerritory.coastal) strings.coastal else strings.landlocked) +
                                    (if (activeTerritory.ownerCountryId != activeTerritory.originalCountryId) " (Origin: $origName)" else ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Primary Actions
            if (isPlayer) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onManage,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Dashboard, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.dashboard, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenCountrySwitcher,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("inspector_switch_country")
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.switchNation, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
                if (activeWar != null) {
                    val isPlayerAttacker = activeWar.attackerId == world.playerCountryId || activeWar.coalitionAttackerIds.contains(world.playerCountryId)
                    val playerScore = if (isPlayerAttacker) activeWar.attackerScore else activeWar.defenderScore
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "${strings.activeWars}: ${playerScore.toInt()}% • ${strings.conquerGoalHint}",
                            style = MaterialTheme.typography.labelMedium,
                            color = DangerCrimson,
                            fontWeight = FontWeight.Bold
                        )
                        LinearProgressIndicator(
                            progress = { (playerScore / 100.0).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = DangerCrimson
                        )
                    }
                    val targetTerrId = activeTerritory?.id
                    val terrElig = targetTerrId?.let { ReachabilityGraph.checkTerritoryAttackEligibility(world, world.playerCountryId, it) }
                    if (terrElig != null) {
                        Text(
                            text = if (languageCode == LanguageCode.BN) terrElig.reasonBn else terrElig.reasonEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (terrElig.allowed) PositiveGreen else DangerCrimson
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { if (targetTerrId != null) onAttackTerritory(targetTerrId) },
                            enabled = terrElig?.allowed == true,
                            modifier = Modifier.weight(1.2f).height(48.dp).testTag("inspector_launch_offensive"),
                            colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson)
                        ) {
                            Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.attackTerritory, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = { onOfferPeace(activeWar.id) },
                            modifier = Modifier.weight(0.8f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PositiveGreen)
                        ) {
                            Text(strings.offerPeace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenWarRoom,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.warDashboard)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (rel != null && (rel.alliance || rel.nonAggressionPact)) {
                            OutlinedButton(
                                onClick = { onCancelPact(country.id) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("inspector_break_pact")
                            ) {
                                Text(strings.breakPact, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        } else {
                            Button(
                                onClick = onRequestDeclareWar,
                                enabled = attackCheck?.allowed == true,
                                colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("inspector_declare_war")
                            ) {
                                Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.declareWar, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        FilledTonalButton(
                            onClick = { onSwitchPlayerCountry(country.id) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("inspector_play_as_country")
                        ) {
                            Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.playAsThisNation, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (attackCheck != null) {
                        Text(
                            text = if (languageCode == LanguageCode.BN) attackCheck.reasonBn else attackCheck.reasonEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (attackCheck.allowed) MaterialTheme.colorScheme.onSurfaceVariant else DangerCrimson
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSendDiplomatic(country.id, "ENVOY") },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(strings.improveRelations, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onEstablishTrade(country.id) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(strings.tradeAgreement, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onSendDiplomatic(country.id, "ALLIANCE") },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(strings.formAlliance, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        if (activeTerritory != null && !activeTerritory.claimCountryIds.contains(world.playerCountryId)) {
                            OutlinedButton(
                                onClick = { onFabricateClaim(activeTerritory.id) },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(strings.fabricateClaim, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat(strings.gdp, "${country.gdp.toInt()}", Modifier.weight(1f))
                MiniStat(strings.population, formatPopulation(country.population), Modifier.weight(1f))
                MiniStat(strings.militaryPower, "${country.militaryPower.toInt()}", Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat(strings.treasury, formatCoins(country.treasury), Modifier.weight(1f))
                MiniStat(strings.area, formatArea(country.areaKm2), Modifier.weight(1f))
                MiniStat(strings.territoriesLabel, "${ownedTerritories.size}", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CountrySwitcherDialog(
    strings: AppStrings,
    world: WorldState,
    onDismiss: () -> Unit,
    onSelectCountry: (String) -> Unit
) {
    val countries = remember(world.countries) {
        world.countries.values.sortedByDescending { it.overallPowerScore }
    }
    val continents = remember(countries) { listOf("All") + countries.map { it.continent }.distinct() }
    var selectedContinent by remember { mutableStateOf("All") }
    val filtered = remember(selectedContinent, countries) {
        if (selectedContinent == "All") countries else countries.filter { it.continent == selectedContinent }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.selectNation} (${countries.size})") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    continents.forEach { cont ->
                        FilterChip(
                            selected = selectedContinent == cont,
                            onClick = { selectedContinent = cont },
                            label = { Text(cont) }
                        )
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.id }) { c ->
                        val isCurrent = c.id == world.playerCountryId
                        ElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectCountry(c.id) }
                                .testTag("switch_to_${c.id}"),
                            colors = if (isCurrent) CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            ) else CardDefaults.elevatedCardColors()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CountryFlagBadge(c, modifier = Modifier.size(width = 32.dp, height = 22.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(c.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${c.continent} • ${strings.militaryPower}: ${c.militaryPower.toInt()} • ${world.territoriesOf(c.id).size} ${strings.territoriesLabel}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (isCurrent) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                } else {
                                    Icon(Icons.Filled.ChevronRight, contentDescription = null)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SaveCampaignDialog(
    strings: AppStrings,
    defaultName: String,
    onDismiss: () -> Unit,
    onConfirmSave: (String, String) -> Unit
) {
    var slotName by remember { mutableStateOf(defaultName) }
    var selectedSlot by remember { mutableStateOf("manual_slot_1") }
    val slots = listOf("manual_slot_1" to "Slot 1", "manual_slot_2" to "Slot 2", "manual_slot_3" to "Slot 3")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.manualSaveTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    slots.forEach { (id, label) ->
                        FilterChip(
                            selected = selectedSlot == id,
                            onClick = { selectedSlot = id },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = slotName,
                    onValueChange = { slotName = it.take(80) },
                    label = { Text("Save Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirmSave(selectedSlot, slotName) }) {
                Text(strings.saveNow)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
