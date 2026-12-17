package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CloudSaveRepository
import com.example.localization.Strings
import com.example.model.GameScreen
import com.example.model.LanguageCode
import com.example.model.ThemeMode
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.screens.*
import com.example.ui.theme.WorldEmpireTheme
import com.example.viewmodel.GameViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WorldEmpireApp()
        }
    }
}

@Composable
fun WorldEmpireApp(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var unauthLanguage by remember { mutableStateOf(LanguageCode.EN) }

    val user = currentUser
    if (user == null) {
        WorldEmpireTheme(themeMode = ThemeMode.SYSTEM) {
            AuthScreen(
                onAuthSuccess = {},
                languageCode = unauthLanguage,
                onToggleLanguage = { unauthLanguage = it }
            )
        }
    } else {
        key(user.uid) {
            AuthenticatedEmpireShell(
                currentUserId = user.uid,
                userEmail = user.email
            )
        }
    }
}

@Composable
private fun AuthenticatedEmpireShell(
    currentUserId: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: GameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GameViewModel(
                    repository = CloudSaveRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val world by viewModel.worldState.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val selectedCountryId by viewModel.selectedCountryId.collectAsStateWithLifecycle()
    val selectedTerritoryId by viewModel.selectedTerritoryId.collectAsStateWithLifecycle()
    val mapMode by viewModel.mapMode.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val languageCode by viewModel.languageCode.collectAsStateWithLifecycle()
    val autoSaveInterval by viewModel.autoSaveIntervalDays.collectAsStateWithLifecycle()
    val saveSlotsState by viewModel.saveSlotsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val strings = Strings.get(languageCode)
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val handleSignOut: () -> Unit = {
        signOutUser(credentialManager = credentialManager, scope = scope)
    }

    val backToMap: () -> Unit = {
        if (world.campaignStarted) {
            viewModel.navigateTo(GameScreen.WORLD_MAP)
        } else {
            viewModel.navigateTo(GameScreen.MAIN_MENU)
        }
    }

    WorldEmpireTheme(themeMode = themeMode) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { _ ->
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                when (currentScreen) {
                    GameScreen.MAIN_MENU -> MainMenuScreen(
                        world = world,
                        strings = strings,
                        languageCode = languageCode,
                        saveSlotsState = saveSlotsState,
                        isBusy = isBusy,
                        userEmail = userEmail,
                        onContinueActive = { viewModel.navigateTo(GameScreen.WORLD_MAP) },
                        onStartNewGameMapSelection = viewModel::beginNewGameSelection,
                        onLoadSlot = { slotId -> viewModel.loadFromSlot(slotId) },
                        onDeleteSlot = { slotId -> viewModel.deleteSlot(slotId) },
                        onOpenEditor = { viewModel.navigateTo(GameScreen.WORLD_EDITOR) },
                        onOpenSettings = { viewModel.navigateTo(GameScreen.SETTINGS) },
                        onToggleLanguage = { lang -> viewModel.updatePreferences(lang = lang) },
                        onSignOut = handleSignOut
                    )

                    GameScreen.COUNTRY_SELECTION -> CountrySelectionScreen(
                        world = world,
                        selectedCountryId = selectedCountryId,
                        themeMode = themeMode,
                        strings = strings,
                        onSelectCountry = viewModel::selectCountry,
                        onConfirmStartCampaign = { id -> viewModel.startNewCampaign(id) },
                        onBackToMenu = { viewModel.navigateTo(GameScreen.MAIN_MENU) }
                    )

                    GameScreen.WORLD_MAP -> WorldMapScreen(
                        world = world,
                        selectedCountryId = selectedCountryId,
                        selectedTerritoryId = selectedTerritoryId,
                        mapMode = mapMode,
                        themeMode = themeMode,
                        languageCode = languageCode,
                        strings = strings,
                        onSelectCountry = viewModel::selectCountry,
                        onSelectRegion = viewModel::selectMapRegion,
                        onSwitchPlayerCountry = viewModel::switchPlayerCountry,
                        onSetMapMode = viewModel::setMapMode,
                        onSetSpeed = viewModel::setSpeed,
                        onNavigate = viewModel::navigateTo,
                        onSaveSlot = { slotId, name -> viewModel.saveToSlot(slotId, name, autoSave = false) },
                        onDeclareWar = viewModel::declareWar,
                        onAttackTerritory = viewModel::attackTerritory,
                        onFabricateClaim = viewModel::fabricateClaim,
                        onCancelPact = viewModel::cancelPactOrAlliance,
                        onSendDiplomatic = viewModel::sendDiplomaticAction,
                        onEstablishTrade = viewModel::establishTradeRoute,
                        onOfferPeace = { warId -> viewModel.offerPeace(warId, keepConquered = true) }
                    )

                    GameScreen.COUNTRY_DASHBOARD -> CountryDashboardScreen(
                        world = world,
                        strings = strings,
                        onNavigate = viewModel::navigateTo,
                        onBackToMap = backToMap
                    )

                    GameScreen.ECONOMY -> EconomyScreen(
                        world = world,
                        strings = strings,
                        onSetTaxRate = viewModel::setTaxRate,
                        onUpdateBudget = viewModel::updateBudget,
                        onBorrowCoins = viewModel::borrowCoins,
                        onRepayDebt = viewModel::repayDebt,
                        onBackToMap = backToMap
                    )

                    GameScreen.MILITARY -> MilitaryScreen(
                        world = world,
                        languageCode = languageCode,
                        strings = strings,
                        onRecruitBranch = viewModel::recruitBranch,
                        onDeclareWar = viewModel::declareWar,
                        onLaunchOffensive = viewModel::launchOffensive,
                        onProposePeace = viewModel::proposePeace,
                        onOpenWarDashboard = { viewModel.navigateTo(GameScreen.WAR_DASHBOARD) },
                        onBackToMap = backToMap
                    )

                    GameScreen.WAR_DASHBOARD -> WarDashboardScreen(
                        world = world,
                        languageCode = languageCode,
                        strings = strings,
                        onDeclareWar = viewModel::declareWar,
                        onAttackTerritory = viewModel::attackTerritory,
                        onFabricateClaim = viewModel::fabricateClaim,
                        onOfferPeace = viewModel::offerPeace,
                        onAcceptPeaceOffer = viewModel::acceptPeaceOffer,
                        onRejectPeaceOffer = viewModel::rejectPeaceOffer,
                        onBackToMap = backToMap
                    )

                    GameScreen.DIPLOMACY -> DiplomacyScreen(
                        world = world,
                        strings = strings,
                        onSendDiplomatic = viewModel::sendDiplomaticAction,
                        onEstablishTrade = viewModel::establishTradeRoute,
                        onDeclareWar = viewModel::declareWar,
                        onLaunchOffensive = viewModel::launchOffensive,
                        onCancelPact = viewModel::cancelPactOrAlliance,
                        onBackToMap = backToMap
                    )

                    GameScreen.PORTS_AND_TRADE -> PortsAndTradeScreen(
                        world = world,
                        strings = strings,
                        onBuildPort = viewModel::buildPort,
                        onUpgradePort = viewModel::upgradePort,
                        onEstablishTrade = viewModel::establishTradeRoute,
                        onBackToMap = backToMap
                    )

                    GameScreen.TECHNOLOGY -> TechnologyScreen(
                        world = world,
                        strings = strings,
                        onStartUpgrade = viewModel::startUpgrade,
                        onBackToMap = backToMap
                    )

                    GameScreen.GOVERNMENT -> GovernmentScreen(
                        world = world,
                        strings = strings,
                        onEnactAction = viewModel::enactGovAction,
                        onChangeGovType = viewModel::changeGovernmentType,
                        onBackToMap = backToMap
                    )

                    GameScreen.GLOBAL_RANKINGS -> GlobalRankingsScreen(
                        world = world,
                        strings = strings,
                        onBackToMap = backToMap
                    )

                    GameScreen.EVENTS -> EventsScreen(
                        world = world,
                        languageCode = languageCode,
                        strings = strings,
                        onResolveChoice = viewModel::resolveEventChoice,
                        onBackToMap = backToMap
                    )

                    GameScreen.SETTINGS -> GameSettingsScreen(
                        themeMode = themeMode,
                        languageCode = languageCode,
                        autoSaveIntervalDays = autoSaveInterval,
                        userEmail = userEmail,
                        strings = strings,
                        onUpdatePreferences = viewModel::updatePreferences,
                        onSaveNow = {
                            viewModel.saveToSlot(
                                slotId = "manual_slot_1",
                                slotName = "${world.playerCountry?.name ?: "Empire"} - ${strings.dayLabel} ${world.tickDay}",
                                autoSave = false
                            )
                        },
                        onOpenEditor = { viewModel.navigateTo(GameScreen.WORLD_EDITOR) },
                        onSignOut = handleSignOut,
                        onBackToMap = backToMap
                    )

                    GameScreen.WORLD_EDITOR -> WorldEditorScreen(
                        world = world,
                        selectedCountryId = selectedCountryId,
                        themeMode = themeMode,
                        strings = strings,
                        onSelectCountry = viewModel::selectCountry,
                        onUpdateCountry = viewModel::updateEditedCountry,
                        onAddCountry = viewModel::addEditorCountry,
                        onReplaceWorld = viewModel::replaceWorld,
                        onSetRelation = viewModel::setEditorRelation,
                        onBackToMap = backToMap
                    )
                }
            }
        }
    }
}
