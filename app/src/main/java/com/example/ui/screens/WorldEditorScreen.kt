package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.model.*
import com.example.ui.components.ScreenScaffoldHeader
import com.example.ui.components.WorldMapCanvas

@Composable
fun WorldEditorScreen(
    world: WorldState,
    selectedCountryId: String?,
    themeMode: ThemeMode,
    strings: AppStrings,
    onSelectCountry: (String?) -> Unit,
    onUpdateCountry: (Country) -> Unit,
    onAddCountry: (String, String, Double, Double, Boolean) -> Unit,
    onReplaceWorld: (WorldState) -> Unit,
    onSetRelation: (String, String, RelationStatus, Int) -> Unit,
    onBackToMap: () -> Unit
) {
    BackHandler(onBack = onBackToMap)
    val context = LocalContext.current
    val selected = selectedCountryId?.let { world.countries[it] } ?: world.playerCountry

    var statusBanner by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var tapCoords by remember { mutableStateOf(0.5 to 0.5) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val json = FirestoreMappers.worldToJsonString(world)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                statusBanner = "World exported successfully."
            } catch (e: Exception) {
                statusBanner = "Export failed: ${e.localizedMessage}"
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                if (json.isNotBlank()) {
                    val imported = FirestoreMappers.jsonStringToWorld(json)
                    onReplaceWorld(imported)
                    statusBanner = "Imported world '${imported.worldName}' (${imported.countries.size} countries)."
                }
            } catch (e: Exception) {
                statusBanner = "Invalid world JSON: ${e.localizedMessage}"
            }
        }
    }

    Scaffold(
        topBar = {
            ScreenScaffoldHeader(
                title = "${strings.worldEditor} (${world.countries.size})",
                strings = strings,
                onBackToMap = onBackToMap,
                actions = {
                    IconButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                        modifier = Modifier.testTag("editor_import_button")
                    ) {
                        Icon(Icons.Filled.FileOpen, contentDescription = strings.importWorld)
                    }
                    IconButton(
                        onClick = { exportLauncher.launch("${world.worldName.lowercase().replace(" ", "_")}_world.json") },
                        modifier = Modifier.testTag("editor_export_button")
                    ) {
                        Icon(Icons.Filled.SaveAlt, contentDescription = strings.exportWorld)
                    }
                }
            )
        }
    ) { padding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(padding)) {
            val isWide = maxWidth >= 720.dp
            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1.1f).fillMaxHeight()) {
                        WorldMapCanvas(
                            world = world,
                            selectedCountryId = selected?.id,
                            mapMode = MapMode.POLITICAL,
                            themeMode = themeMode,
                            onSelectCountry = onSelectCountry,
                            editorMode = true,
                            onEditorCanvasTap = { nx, ny ->
                                tapCoords = nx to ny
                                showAddDialog = true
                            }
                        )
                    }
                    EditorInspectorPanel(
                        world = world,
                        selected = selected,
                        strings = strings,
                        statusBanner = statusBanner,
                        onOpenAddDialog = {
                            tapCoords = 0.5 to 0.5
                            showAddDialog = true
                        },
                        onUpdateCountry = onUpdateCountry,
                        onReplaceWorld = onReplaceWorld,
                        onSetRelation = onSetRelation,
                        modifier = Modifier.width(360.dp).fillMaxHeight()
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(0.9f).fillMaxWidth()) {
                        WorldMapCanvas(
                            world = world,
                            selectedCountryId = selected?.id,
                            mapMode = MapMode.POLITICAL,
                            themeMode = themeMode,
                            onSelectCountry = onSelectCountry,
                            editorMode = true,
                            onEditorCanvasTap = { nx, ny ->
                                tapCoords = nx to ny
                                showAddDialog = true
                            }
                        )
                    }
                    EditorInspectorPanel(
                        world = world,
                        selected = selected,
                        strings = strings,
                        statusBanner = statusBanner,
                        onOpenAddDialog = {
                            tapCoords = 0.5 to 0.5
                            showAddDialog = true
                        },
                        onUpdateCountry = onUpdateCountry,
                        onReplaceWorld = onReplaceWorld,
                        onSetRelation = onSetRelation,
                        modifier = Modifier.weight(1.1f).fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddCountryDialog(
            strings = strings,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, continent, coastal ->
                showAddDialog = false
                onAddCountry(name, continent, tapCoords.first, tapCoords.second, coastal)
            }
        )
    }
}

@Composable
private fun EditorInspectorPanel(
    world: WorldState,
    selected: Country?,
    strings: AppStrings,
    statusBanner: String?,
    onOpenAddDialog: () -> Unit,
    onUpdateCountry: (Country) -> Unit,
    onReplaceWorld: (WorldState) -> Unit,
    onSetRelation: (String, String, RelationStatus, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        tonalElevation = 3.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (statusBanner != null) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(10.dp)) {
                    Text(statusBanner, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onOpenAddDialog,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("editor_add_country_button")
                ) {
                    Icon(Icons.Filled.AddLocationAlt, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.addCountry)
                }
            }

            if (selected == null) {
                Text("Tap a country on the map to edit, or tap open sea to place a new nation.", style = MaterialTheme.typography.bodyMedium)
            } else {
                var nameText by remember(selected.id, selected.name) { mutableStateOf(selected.name) }
                var areaText by remember(selected.id, selected.areaKm2) { mutableStateOf(selected.areaKm2.toInt().toString()) }
                var popText by remember(selected.id, selected.population) { mutableStateOf((selected.population / 1_000_000L).toString()) }
                var treasuryText by remember(selected.id, selected.treasury) { mutableStateOf(selected.treasury.toInt().toString()) }
                var armyText by remember(selected.id, selected.army) { mutableStateOf(selected.army.toString()) }
                var navyText by remember(selected.id, selected.navy) { mutableStateOf(selected.navy.toString()) }
                var coastalFlag by remember(selected.id, selected.coastal) { mutableStateOf(selected.coastal) }

                Text("Editing: ${selected.name}", style = MaterialTheme.typography.titleLarge)

                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it },
                    label = { Text("Country Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = areaText,
                        onValueChange = { areaText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Area km²") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = popText,
                        onValueChange = { popText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Pop (Millions)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = treasuryText,
                        onValueChange = { treasuryText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Treasury") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = armyText,
                        onValueChange = { armyText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Army") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = navyText,
                        onValueChange = { navyText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Navy") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Coastal Access & Ports (${selected.ports.size})", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = coastalFlag, onCheckedChange = { coastalFlag = it })
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            if (coastalFlag) {
                                val newPort = Port(
                                    id = "port_ed_${selected.id}_${selected.ports.size + 1}",
                                    name = "${selected.name} Port ${selected.ports.size + 1}",
                                    level = 1,
                                    capacity = 150,
                                    x = selected.labelX,
                                    y = (selected.labelY + 0.02).coerceAtMost(0.95)
                                )
                                onUpdateCountry(selected.copy(coastal = true, ports = selected.ports + newPort))
                            }
                        },
                        enabled = coastalFlag,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("+ Add Port")
                    }
                    Button(
                        onClick = {
                            onUpdateCountry(
                                selected.copy(
                                    name = nameText.ifBlank { selected.name },
                                    areaKm2 = (areaText.toDoubleOrNull() ?: selected.areaKm2).coerceAtLeast(1000.0),
                                    population = ((popText.toLongOrNull() ?: (selected.population / 1_000_000L)) * 1_000_000L).coerceAtLeast(500_000L),
                                    treasury = (treasuryText.toDoubleOrNull() ?: selected.treasury).coerceAtLeast(0.0),
                                    army = (armyText.toIntOrNull() ?: selected.army).coerceAtLeast(10),
                                    navy = if (coastalFlag) (navyText.toIntOrNull() ?: selected.navy).coerceAtLeast(0) else 0,
                                    coastal = coastalFlag,
                                    ports = if (coastalFlag) selected.ports else emptyList()
                                )
                            )
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("editor_apply_button")
                    ) {
                        Text(strings.saveChanges)
                    }
                }

                HorizontalDivider()
                Text("Border Scale & Territory Ownership", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onUpdateCountry(scaleCountryPolygons(selected, 1.12)) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Expand Border") }
                    OutlinedButton(
                        onClick = { onUpdateCountry(scaleCountryPolygons(selected, 0.88)) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Shrink Border") }
                }

                val otherTargets = world.countries.values.filter { it.id != selected.id }.take(6)
                Text("Transfer Ownership to Another Nation:", style = MaterialTheme.typography.bodySmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    otherTargets.forEach { target ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                val updatedTarget = target.copy(
                                    polygons = target.polygons + selected.polygons.map { it.copy(ownerCountryId = target.id) },
                                    areaKm2 = target.areaKm2 + selected.areaKm2 * 0.5,
                                    population = target.population + selected.population / 2
                                )
                                val remainingCountries = (world.countries - selected.id) + (target.id to updatedTarget)
                                val updatedTerritories = world.territories.mapValues { (_, terr) ->
                                    if (terr.ownerCountryId == selected.id) terr.copy(ownerCountryId = target.id, isCapital = false) else terr
                                }
                                val nextPlayer = if (world.playerCountryId == selected.id) target.id else world.playerCountryId
                                onReplaceWorld(
                                    world.copy(
                                        countries = remainingCountries,
                                        territories = updatedTerritories,
                                        playerCountryId = nextPlayer
                                    )
                                )
                            },
                            label = { Text("Give to ${target.name}") }
                        )
                    }
                }

                HorizontalDivider()
                Text("Set Diplomatic Preset with Neighbor/Nation:", style = MaterialTheme.typography.titleSmall)
                var diploTargetId by remember(selected.id) {
                    mutableStateOf(world.countries.keys.firstOrNull { it != selected.id } ?: "")
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    world.countries.values.filter { it.id != selected.id }.take(8).forEach { c ->
                        FilterChip(
                            selected = diploTargetId == c.id,
                            onClick = { diploTargetId = c.id },
                            label = { Text(c.name) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(onClick = { onSetRelation(selected.id, diploTargetId, RelationStatus.ALLY, 80) }, modifier = Modifier.weight(1f)) {
                        Text("Ally")
                    }
                    FilledTonalButton(onClick = { onSetRelation(selected.id, diploTargetId, RelationStatus.NEUTRAL, 0) }, modifier = Modifier.weight(1f)) {
                        Text("Neutral")
                    }
                    FilledTonalButton(onClick = { onSetRelation(selected.id, diploTargetId, RelationStatus.RIVAL, -60) }, modifier = Modifier.weight(1f)) {
                        Text("Rival")
                    }
                }
            }
        }
    }
}

private fun scaleCountryPolygons(country: Country, factor: Double): Country {
    val cx = country.labelX
    val cy = country.labelY
    val scaledPolys = country.polygons.map { poly ->
        poly.copy(
            points = poly.points.map { pt ->
                MapPoint(
                    x = (cx + (pt.x - cx) * factor).coerceIn(0.02, 0.98),
                    y = (cy + (pt.y - cy) * factor).coerceIn(0.02, 0.98)
                )
            }
        )
    }
    return country.copy(
        polygons = scaledPolys,
        areaKm2 = (country.areaKm2 * factor).coerceAtLeast(10_000.0)
    )
}

@Composable
private fun AddCountryDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var continent by remember { mutableStateOf("Valoria") }
    var coastal by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addCountry) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(value = continent, onValueChange = { continent = it }, label = { Text("Continent") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(strings.coastal)
                    Switch(checked = coastal, onCheckedChange = { coastal = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(name, continent, coastal) }) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
