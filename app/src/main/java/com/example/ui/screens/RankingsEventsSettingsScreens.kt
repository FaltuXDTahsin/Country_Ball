package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.SimulationEngine
import com.example.localization.AppStrings
import com.example.model.*
import com.example.ui.components.ScreenScaffoldHeader
import com.example.ui.components.formatArea
import com.example.ui.components.formatCoins
import com.example.ui.components.formatPopulation

@Composable
fun GlobalRankingsScreen(
    world: WorldState,
    strings: AppStrings,
    onBackToMap: () -> Unit
) {
    BackHandler(onBack = onBackToMap)
    var selectedCategory by remember { mutableStateOf(LeaderboardCategory.OVERALL_GLOBAL_POWER) }
    val entries = remember(world, selectedCategory) {
        SimulationEngine.computeRankings(world, selectedCategory)
    }

    Scaffold(
        topBar = {
            ScreenScaffoldHeader(
                title = strings.rankings,
                strings = strings,
                onBackToMap = onBackToMap
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LeaderboardCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(strings.leaderboardName(cat)) },
                        modifier = Modifier.testTag("rank_cat_${cat.name.lowercase()}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(entries, key = { it.id }) { entry ->
                    val formattedMetric = when (selectedCategory) {
                        LeaderboardCategory.LARGEST_COUNTRIES -> formatArea(entry.metricValue)
                        LeaderboardCategory.LARGEST_POPULATION -> formatPopulation(entry.metricValue.toLong())
                        LeaderboardCategory.RICHEST_COUNTRIES -> formatCoins(entry.metricValue)
                        LeaderboardCategory.HIGHEST_GDP -> "${entry.metricValue.toInt()} B"
                        else -> "${entry.metricValue.toInt()}"
                    }
                    ElevatedCard(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = if (entry.isPlayer) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "#${entry.rank}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Box(Modifier.size(12.dp).clip(CircleShape).background(Color(entry.colorHex)))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(entry.secondaryLabel, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(formattedMetric, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EventsScreen(
    world: WorldState,
    languageCode: LanguageCode,
    strings: AppStrings,
    onResolveChoice: (String, String) -> Unit,
    onBackToMap: () -> Unit
) {
    BackHandler(onBack = onBackToMap)
    val sortedEvents = remember(world.events) { world.events.sortedByDescending { it.day } }

    Scaffold(
        topBar = {
            ScreenScaffoldHeader(
                title = strings.events,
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
            if (sortedEvents.isEmpty()) {
                item {
                    Text("No major events recorded yet.", style = MaterialTheme.typography.bodyMedium)
                }
            }
            items(sortedEvents, key = { it.id }) { evt ->
                ElevatedCard(shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            AssistChip(onClick = {}, label = { Text("${strings.dayLabel} ${evt.day} • ${evt.category.name}") })
                            if (!evt.resolved && evt.choices.isNotEmpty()) {
                                AssistChip(onClick = {}, label = { Text("Action Needed") })
                            }
                        }
                        Text(
                            text = if (languageCode == LanguageCode.BN) evt.titleBn else evt.titleEn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (languageCode == LanguageCode.BN) evt.descriptionBn else evt.descriptionEn,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (!evt.resolved && evt.choices.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                evt.choices.forEach { ch ->
                                    FilledTonalButton(
                                        onClick = { onResolveChoice(evt.id, ch.id) },
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Text(if (languageCode == LanguageCode.BN) ch.labelBn else ch.labelEn)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GameSettingsScreen(
    themeMode: ThemeMode,
    languageCode: LanguageCode,
    autoSaveIntervalDays: Int,
    userEmail: String?,
    strings: AppStrings,
    onUpdatePreferences: (ThemeMode?, LanguageCode?, Int?) -> Unit,
    onSaveNow: () -> Unit,
    onOpenEditor: () -> Unit,
    onSignOut: () -> Unit,
    onBackToMap: () -> Unit
) {
    BackHandler(onBack = onBackToMap)
    var intervalSlider by remember(autoSaveIntervalDays) { mutableFloatStateOf(autoSaveIntervalDays.toFloat()) }

    Scaffold(
        topBar = {
            ScreenScaffoldHeader(
                title = strings.settings,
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
                ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.themeMode, style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = themeMode == mode,
                                    onClick = { onUpdatePreferences(mode, null, null) },
                                    label = { Text(mode.name) },
                                    modifier = Modifier.testTag("theme_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            item {
                ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.language, style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = languageCode == LanguageCode.EN,
                                onClick = { onUpdatePreferences(null, LanguageCode.EN, null) },
                                label = { Text("English") },
                                modifier = Modifier.testTag("lang_en")
                            )
                            FilterChip(
                                selected = languageCode == LanguageCode.BN,
                                onClick = { onUpdatePreferences(null, LanguageCode.BN, null) },
                                label = { Text("বাংলা (Bangla)") },
                                modifier = Modifier.testTag("lang_bn")
                            )
                        }
                    }
                }
            }

            item {
                ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${strings.autoSaveLabel}: Every ${intervalSlider.toInt()} days", style = MaterialTheme.typography.titleMedium)
                        Slider(
                            value = intervalSlider,
                            onValueChange = { intervalSlider = it },
                            onValueChangeFinished = { onUpdatePreferences(null, null, intervalSlider.toInt()) },
                            valueRange = 7f..120f
                        )
                        Button(
                            onClick = onSaveNow,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.saveNow)
                        }
                    }
                }
            }

            item {
                ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Account & Tools", style = MaterialTheme.typography.titleMedium)
                        if (!userEmail.isNullOrBlank()) {
                            Text("Google Account: $userEmail", style = MaterialTheme.typography.bodySmall)
                        }
                        FilledTonalButton(
                            onClick = onOpenEditor,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.EditLocationAlt, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.worldEditor)
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.signOut)
                        }
                    }
                }
            }
        }
    }
}
