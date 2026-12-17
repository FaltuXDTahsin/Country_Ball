package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.PositiveGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountrySelectionScreen(
    world: WorldState,
    selectedCountryId: String?,
    themeMode: ThemeMode,
    strings: AppStrings,
    onSelectCountry: (String?) -> Unit,
    onConfirmStartCampaign: (String) -> Unit,
    onBackToMenu: () -> Unit
) {
    BackHandler(onBack = onBackToMenu)
    val selectedCountry = selectedCountryId?.let { world.countries[it] }
    var showConfirmScreen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "${strings.selectNation} (${world.countries.size})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackToMenu, modifier = Modifier.testTag("selection_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.mainMenu)
                    }
                }
            )
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val isWide = maxWidth >= 720.dp
            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1.2f).fillMaxHeight()) {
                        WorldMapCanvas(
                            world = world,
                            selectedCountryId = selectedCountryId,
                            mapMode = MapMode.POLITICAL,
                            themeMode = themeMode,
                            onSelectCountry = onSelectCountry,
                            onSelectRegion = { cId, _ -> onSelectCountry(cId) }
                        )
                        QuickCountryChipStrip(
                            world = world,
                            selectedCountryId = selectedCountryId,
                            onSelectCountry = onSelectCountry,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        )
                    }
                    CountrySelectionPanel(
                        world = world,
                        country = selectedCountry,
                        strings = strings,
                        onSelectThisCountry = { showConfirmScreen = true },
                        modifier = Modifier
                            .width(340.dp)
                            .fillMaxHeight()
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        WorldMapCanvas(
                            world = world,
                            selectedCountryId = selectedCountryId,
                            mapMode = MapMode.POLITICAL,
                            themeMode = themeMode,
                            onSelectCountry = onSelectCountry,
                            onSelectRegion = { cId, _ -> onSelectCountry(cId) }
                        )
                        QuickCountryChipStrip(
                            world = world,
                            selectedCountryId = selectedCountryId,
                            onSelectCountry = onSelectCountry,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        )
                    }
                    CountrySelectionPanel(
                        world = world,
                        country = selectedCountry,
                        strings = strings,
                        onSelectThisCountry = { showConfirmScreen = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 310.dp)
                    )
                }
            }
        }
    }

    if (showConfirmScreen && selectedCountry != null) {
        ConfirmCountryDialog(
            world = world,
            country = selectedCountry,
            strings = strings,
            onDismiss = { showConfirmScreen = false },
            onStartGame = {
                showConfirmScreen = false
                onConfirmStartCampaign(selectedCountry.id)
            }
        )
    }
}

@Composable
private fun QuickCountryChipStrip(
    world: WorldState,
    selectedCountryId: String?,
    onSelectCountry: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val countries = remember(world.countries) {
        world.countries.values.sortedBy { it.name }
    }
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
            countries.forEach { c ->
                FilterChip(
                    selected = c.id == selectedCountryId,
                    onClick = { onSelectCountry(c.id) },
                    label = { Text(c.name, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("select_chip_${c.id}")
                )
            }
        }
    }
}

@Composable
private fun CountrySelectionPanel(
    world: WorldState,
    country: Country?,
    strings: AppStrings,
    onSelectThisCountry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        if (country == null) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Filled.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    strings.selectNation,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    strings.tapCountryPrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val terrCount = world.territoriesOf(country.id).size
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CountryFlagBadge(country, modifier = Modifier.size(width = 52.dp, height = 34.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            country.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${country.continent} • ${strings.govName(country.governmentType)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AssistChip(
                        onClick = {},
                        label = {
                            Text(if (country.coastal) strings.coastal else strings.landlocked, style = MaterialTheme.typography.labelSmall)
                        }
                    )
                }

                Button(
                    onClick = onSelectThisCountry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("select_this_country_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = PositiveGreen),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Flag, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.selectThisCountry, fontWeight = FontWeight.Bold)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectionStatBox(strings.area, formatArea(country.areaKm2), Modifier.weight(1f))
                    SelectionStatBox(strings.population, formatPopulation(country.population), Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectionStatBox("${strings.gdp} / ${strings.treasury}", "${country.gdp.toInt()}B / ${formatCoins(country.treasury)}", Modifier.weight(1f))
                    SelectionStatBox(strings.militaryPower, "${country.militaryPower.toInt()} (${country.army}/${country.navy}/${country.airForce})", Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectionStatBox(strings.territoriesLabel, "$terrCount Provinces", Modifier.weight(1f))
                    SelectionStatBox(strings.ports, "${country.ports.size} (${country.portCapacity})", Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SelectionStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ConfirmCountryDialog(
    world: WorldState,
    country: Country,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onStartGame: () -> Unit
) {
    val terrCount = world.territoriesOf(country.id).size
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CountryFlagBadge(country, modifier = Modifier.size(width = 48.dp, height = 30.dp))
                Text(strings.confirmNationTitle)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(country.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("${strings.government}: ${strings.govName(country.governmentType)}")
                Text("${strings.area}: ${formatArea(country.areaKm2)} ($terrCount ${strings.territoriesLabel})")
                Text("${strings.population}: ${formatPopulation(country.population)}")
                Text("${strings.economy}: GDP ${country.gdp.toInt()}B • ${strings.treasury} ${formatCoins(country.treasury)} ${country.coinName}")
                Text("${strings.militaryPower}: ${country.militaryPower.toInt()}")
            }
        },
        confirmButton = {
            Button(
                onClick = onStartGame,
                modifier = Modifier.height(48.dp).testTag("confirm_start_campaign_button")
            ) {
                Text(strings.startGame)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Cancel")
            }
        }
    )
}
