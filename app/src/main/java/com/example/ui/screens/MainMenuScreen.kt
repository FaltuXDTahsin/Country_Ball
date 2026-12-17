package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.localization.AppStrings
import com.example.model.*
import com.example.ui.components.formatCoins

@Composable
fun MainMenuScreen(
    world: WorldState,
    strings: AppStrings,
    languageCode: LanguageCode,
    saveSlotsState: UiState<List<SaveSlotMetadata>>,
    isBusy: Boolean,
    userEmail: String?,
    onContinueActive: () -> Unit,
    onStartNewGameMapSelection: () -> Unit,
    onLoadSlot: (String) -> Unit,
    onDeleteSlot: (String) -> Unit,
    onOpenEditor: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleLanguage: (LanguageCode) -> Unit,
    onSignOut: () -> Unit
) {
    var showLoadGameDialog by remember { mutableStateOf(false) }

    val latestSlot = (saveSlotsState as? UiState.Success)?.data?.firstOrNull()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
        ) {
            val isWide = maxWidth >= 720.dp
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeroBannerPanel(
                        strings = strings,
                        languageCode = languageCode,
                        userEmail = userEmail,
                        onToggleLanguage = onToggleLanguage,
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                    )
                    MenuActionsColumn(
                        strings = strings,
                        world = world,
                        latestSlot = latestSlot,
                        isBusy = isBusy,
                        onContinueActive = {
                            if (world.campaignStarted) onContinueActive()
                            else if (latestSlot != null) onLoadSlot(latestSlot.id)
                            else onStartNewGameMapSelection()
                        },
                        onStartNewGameMapSelection = onStartNewGameMapSelection,
                        onOpenLoadGame = { showLoadGameDialog = true },
                        onOpenEditor = onOpenEditor,
                        onOpenSettings = onOpenSettings,
                        onSignOut = onSignOut,
                        modifier = Modifier
                            .weight(0.9f)
                            .verticalScroll(rememberScrollState())
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    HeroBannerPanel(
                        strings = strings,
                        languageCode = languageCode,
                        userEmail = userEmail,
                        onToggleLanguage = onToggleLanguage,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    )
                    MenuActionsColumn(
                        strings = strings,
                        world = world,
                        latestSlot = latestSlot,
                        isBusy = isBusy,
                        onContinueActive = {
                            if (world.campaignStarted) onContinueActive()
                            else if (latestSlot != null) onLoadSlot(latestSlot.id)
                            else onStartNewGameMapSelection()
                        },
                        onStartNewGameMapSelection = onStartNewGameMapSelection,
                        onOpenLoadGame = { showLoadGameDialog = true },
                        onOpenEditor = onOpenEditor,
                        onOpenSettings = onOpenSettings,
                        onSignOut = onSignOut,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showLoadGameDialog) {
        LoadCloudSaveDialog(
            strings = strings,
            saveSlotsState = saveSlotsState,
            onDismiss = { showLoadGameDialog = false },
            onLoad = { id ->
                showLoadGameDialog = false
                onLoadSlot(id)
            },
            onDelete = onDeleteSlot
        )
    }
}

@Composable
private fun HeroBannerPanel(
    strings: AppStrings,
    languageCode: LanguageCode,
    userEmail: String?,
    onToggleLanguage: (LanguageCode) -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_menu_hero_1797519378376),
                contentDescription = "World Empire Banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0x440B111A),
                                Color(0xCC0B111A)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        onToggleLanguage(if (languageCode == LanguageCode.EN) LanguageCode.BN else LanguageCode.EN)
                    },
                    modifier = Modifier.testTag("menu_language_toggle")
                ) {
                    Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (languageCode == LanguageCode.EN) "বাংলা" else "English")
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White
                )
                Text(
                    text = strings.subtitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFE2E8F0)
                )
                if (!userEmail.isNullOrBlank()) {
                    Text(
                        text = userEmail,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF93C5FD)
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuActionsColumn(
    strings: AppStrings,
    world: WorldState,
    latestSlot: SaveSlotMetadata?,
    isBusy: Boolean,
    onContinueActive: () -> Unit,
    onStartNewGameMapSelection: () -> Unit,
    onOpenLoadGame: () -> Unit,
    onOpenEditor: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canContinue = world.campaignStarted || latestSlot != null
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onStartNewGameMapSelection,
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("menu_new_game_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Filled.Public, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("${strings.newGame} • ${strings.selectNation}", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        if (canContinue) {
            FilledTonalButton(
                onClick = onContinueActive,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("menu_continue_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                val label = if (world.campaignStarted) {
                    "${strings.continueGame} (${world.playerCountry?.name ?: ""} • ${strings.dayLabel} ${world.tickDay})"
                } else if (latestSlot != null) {
                    "${strings.continueGame} (${latestSlot.playerCountryName} • ${strings.dayLabel} ${latestSlot.gameDay})"
                } else {
                    strings.continueGame
                }
                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        OutlinedButton(
            onClick = onOpenLoadGame,
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("menu_load_game_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Filled.CloudDownload, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.loadGame)
        }

        OutlinedButton(
            onClick = onOpenEditor,
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("menu_world_editor_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Filled.EditLocationAlt, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.worldEditor)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("menu_settings_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.settings, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("menu_sign_out_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.signOut, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun LoadCloudSaveDialog(
    strings: AppStrings,
    saveSlotsState: UiState<List<SaveSlotMetadata>>,
    onDismiss: () -> Unit,
    onLoad: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.loadGame) },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 380.dp)
            ) {
                when (saveSlotsState) {
                    is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    is UiState.Error -> Text(saveSlotsState.message, color = MaterialTheme.colorScheme.error)
                    is UiState.Success -> {
                        if (saveSlotsState.data.isEmpty()) {
                            Text(strings.noSavedGames, style = MaterialTheme.typography.bodyMedium)
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(saveSlotsState.data, key = { it.id }) { slot ->
                                    ElevatedCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onLoad(slot.id) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    slot.slotName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    "${slot.playerCountryName} • ${strings.dayLabel} ${slot.gameDay} • #${slot.globalRank}",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                                Text(
                                                    "${strings.treasury}: ${formatCoins(slot.treasury)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            IconButton(onClick = { onDelete(slot.id) }) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete slot")
                                            }
                                        }
                                    }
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
