package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CloudSaveRepository
import com.example.data.DefaultWorldTemplate
import com.example.data.TerritoryBuilder
import com.example.engine.ActionResult
import com.example.engine.SimulationEngine
import com.example.engine.WorldActionHandler
import com.example.model.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class GameViewModel(
    private val repository: CloudSaveRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _worldState = MutableStateFlow(DefaultWorldTemplate.createDefaultWorld(""))
    val worldState: StateFlow<WorldState> = _worldState.asStateFlow()

    private val _currentScreen = MutableStateFlow(GameScreen.MAIN_MENU)
    val currentScreen: StateFlow<GameScreen> = _currentScreen.asStateFlow()

    private val _selectedCountryId = MutableStateFlow<String?>(null)
    val selectedCountryId: StateFlow<String?> = _selectedCountryId.asStateFlow()

    private val _selectedTerritoryId = MutableStateFlow<String?>(null)
    val selectedTerritoryId: StateFlow<String?> = _selectedTerritoryId.asStateFlow()

    private val _mapMode = MutableStateFlow(MapMode.POLITICAL)
    val mapMode: StateFlow<MapMode> = _mapMode.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _languageCode = MutableStateFlow(LanguageCode.EN)
    val languageCode: StateFlow<LanguageCode> = _languageCode.asStateFlow()

    private val _autoSaveIntervalDays = MutableStateFlow(30)
    val autoSaveIntervalDays: StateFlow<Int> = _autoSaveIntervalDays.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val saveSlotsState: StateFlow<UiState<List<SaveSlotMetadata>>> = repository.observeSaveSlots(currentUserId)
        .map<List<SaveSlotMetadata>, UiState<List<SaveSlotMetadata>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.message ?: "Failed to load cloud saves"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private var simJob: Job? = null
    private var lastAutoSavedDay: Int = 1

    init {
        viewModelScope.launch {
            repository.observePreferences(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                }
                .collect { prefs ->
                    if (prefs != null) {
                        _themeMode.value = enumValues<ThemeMode>().firstOrNull { it.name == prefs.themeMode } ?: ThemeMode.SYSTEM
                        _languageCode.value = enumValues<LanguageCode>().firstOrNull { it.name == prefs.languageCode } ?: LanguageCode.EN
                        _autoSaveIntervalDays.value = prefs.autoSaveIntervalDays.toInt().coerceIn(7, 360)
                    }
                }
        }
        startSimulationLoop()
    }

    private fun startSimulationLoop() {
        simJob?.cancel()
        simJob = viewModelScope.launch {
            while (true) {
                val world = _worldState.value
                val speed = world.speed
                val screen = _currentScreen.value
                if (!world.campaignStarted || speed == SimulationSpeed.PAUSED ||
                    screen == GameScreen.MAIN_MENU || screen == GameScreen.WORLD_EDITOR || screen == GameScreen.COUNTRY_SELECTION
                ) {
                    delay(250L)
                } else {
                    val delayMs = when (speed) {
                        SimulationSpeed.X1 -> 1000L
                        SimulationSpeed.X2 -> 500L
                        SimulationSpeed.X4 -> 250L
                        SimulationSpeed.X8 -> 125L
                        SimulationSpeed.PAUSED -> 1000L
                    }
                    delay(delayMs)
                    val nextWorld = SimulationEngine.stepDay(_worldState.value)
                    _worldState.value = nextWorld

                    // Auto-save check
                    val interval = _autoSaveIntervalDays.value
                    if (nextWorld.campaignStarted && nextWorld.tickDay - lastAutoSavedDay >= interval) {
                        lastAutoSavedDay = nextWorld.tickDay
                        launch {
                            repository.saveWorldToSlot(
                                userId = currentUserId,
                                slotId = "autosave",
                                slotName = "Auto-Save (${nextWorld.playerCountry?.name ?: ""})",
                                autoSave = true,
                                world = nextWorld
                            )
                        }
                    }
                }
            }
        }
    }

    fun navigateTo(screen: GameScreen) {
        _currentScreen.value = screen
    }

    fun selectCountry(countryId: String?) {
        _selectedCountryId.value = countryId
        if (countryId == null) {
            _selectedTerritoryId.value = null
        } else if (_selectedTerritoryId.value != null && _worldState.value.territories[_selectedTerritoryId.value]?.ownerCountryId != countryId) {
            _selectedTerritoryId.value = _worldState.value.territoriesOf(countryId).firstOrNull()?.id
        }
    }

    fun selectMapRegion(countryId: String?, territoryId: String?) {
        _selectedCountryId.value = countryId
        _selectedTerritoryId.value = territoryId
    }

    fun setMapMode(mode: MapMode) {
        _mapMode.value = mode
    }

    fun setSpeed(speed: SimulationSpeed) {
        _worldState.value = _worldState.value.copy(speed = speed)
    }

    fun beginNewGameSelection() {
        _worldState.value = DefaultWorldTemplate.createDefaultWorld("")
        _selectedCountryId.value = null
        _selectedTerritoryId.value = null
        _currentScreen.value = GameScreen.COUNTRY_SELECTION
    }

    fun startNewCampaign(playerCountryId: String, customTemplate: WorldState? = null) {
        val base = customTemplate ?: DefaultWorldTemplate.createDefaultWorld(playerCountryId)
        val territories = base.territories.ifEmpty {
            TerritoryBuilder.buildTerritoriesForCountries(base.countries)
        }
        val updatedCountries = base.countries.mapValues { (id, c) ->
            c.copy(playerControlled = id == playerCountryId)
        }
        val finalWorld = base.copy(
            playerCountryId = playerCountryId,
            campaignStarted = updatedCountries.containsKey(playerCountryId),
            countries = updatedCountries,
            territories = territories,
            speed = SimulationSpeed.X1
        )
        _worldState.value = finalWorld
        _selectedCountryId.value = playerCountryId
        _selectedTerritoryId.value = territories.values.firstOrNull { it.ownerCountryId == playerCountryId }?.id
        lastAutoSavedDay = finalWorld.tickDay
        _currentScreen.value = GameScreen.WORLD_MAP
        val cName = finalWorld.playerCountry?.name ?: playerCountryId
        showMsg(if (_languageCode.value == LanguageCode.BN) "$cName হিসেবে অভিযান শুরু হয়েছে!" else "Campaign started as $cName!")
    }

    fun loadFromSlot(slotId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.loadWorldFromSlot(currentUserId, slotId)
            _isBusy.value = false
            res.onSuccess { loaded ->
                val territories = loaded.territories.ifEmpty {
                    TerritoryBuilder.buildTerritoriesForCountries(loaded.countries)
                }
                val finalLoaded = loaded.copy(
                    speed = SimulationSpeed.PAUSED,
                    campaignStarted = loaded.playerCountryId.isNotBlank() && loaded.countries.containsKey(loaded.playerCountryId),
                    territories = territories
                )
                _worldState.value = finalLoaded
                _selectedCountryId.value = finalLoaded.playerCountryId.ifBlank { null }
                _selectedTerritoryId.value = null
                lastAutoSavedDay = finalLoaded.tickDay
                _currentScreen.value = if (finalLoaded.campaignStarted) GameScreen.WORLD_MAP else GameScreen.COUNTRY_SELECTION
                showMsg(if (_languageCode.value == LanguageCode.BN) "সেভ লোড সম্পন্ন হয়েছে" else "Campaign loaded from cloud")
            }.onFailure { err ->
                showMsg(err.localizedMessage ?: "Failed to load save slot")
            }
        }
    }

    fun saveToSlot(slotId: String, slotName: String, autoSave: Boolean = false) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveWorldToSlot(
                userId = currentUserId,
                slotId = slotId,
                slotName = slotName,
                autoSave = autoSave,
                world = _worldState.value
            )
            _isBusy.value = false
            res.onSuccess {
                showMsg(if (_languageCode.value == LanguageCode.BN) "ক্লাউডে সংরক্ষিত হয়েছে" else "Saved to cloud slot")
            }.onFailure { err ->
                showMsg(err.localizedMessage ?: "Cloud save failed")
            }
        }
    }

    fun deleteSlot(slotId: String) {
        viewModelScope.launch {
            val res = repository.deleteSaveSlot(currentUserId, slotId)
            res.onSuccess {
                showMsg(if (_languageCode.value == LanguageCode.BN) "সেভ মুছে ফেলা হয়েছে" else "Save slot deleted")
            }.onFailure { err ->
                showMsg(err.localizedMessage ?: "Delete failed")
            }
        }
    }

    fun updatePreferences(theme: ThemeMode? = null, lang: LanguageCode? = null, intervalDays: Int? = null) {
        val nextTheme = theme ?: _themeMode.value
        val nextLang = lang ?: _languageCode.value
        val nextInterval = intervalDays ?: _autoSaveIntervalDays.value
        _themeMode.value = nextTheme
        _languageCode.value = nextLang
        _autoSaveIntervalDays.value = nextInterval
        viewModelScope.launch {
            repository.savePreferences(
                userId = currentUserId,
                themeMode = nextTheme,
                languageCode = nextLang,
                autoSaveIntervalDays = nextInterval,
                preferredSpeed = _worldState.value.speed.multiplier.coerceIn(1, 8)
            )
        }
    }

    // --- GAMEPLAY ACTIONS ---
    private fun applyActionResult(res: ActionResult) {
        _worldState.value = res.world
        val msg = if (_languageCode.value == LanguageCode.BN) res.messageBn else res.messageEn
        showMsg(msg)
    }

    fun setTaxRate(rate: Double) { _worldState.value = WorldActionHandler.setTaxRate(_worldState.value, rate) }
    fun updateBudget(budget: BudgetAllocation) { _worldState.value = WorldActionHandler.updateBudget(_worldState.value, budget) }
    fun borrowCoins() = applyActionResult(WorldActionHandler.borrowCoins(_worldState.value))
    fun repayDebt() = applyActionResult(WorldActionHandler.repayDebt(_worldState.value))
    fun recruitBranch(branch: String) = applyActionResult(WorldActionHandler.recruitBranch(_worldState.value, branch))
    fun buildPort(name: String) = applyActionResult(WorldActionHandler.buildPort(_worldState.value, name))
    fun upgradePort(portId: String) = applyActionResult(WorldActionHandler.upgradePort(_worldState.value, portId))
    fun establishTradeRoute(partnerId: String) = applyActionResult(WorldActionHandler.establishTradeRoute(_worldState.value, partnerId))
    fun startUpgrade(category: UpgradeCategory) = applyActionResult(WorldActionHandler.startUpgrade(_worldState.value, category))
    fun switchPlayerCountry(newCountryId: String) {
        val res = WorldActionHandler.switchPlayerCountry(_worldState.value, newCountryId)
        _selectedCountryId.value = newCountryId
        _selectedTerritoryId.value = res.world.territoriesOf(newCountryId).firstOrNull()?.id
        applyActionResult(res)
    }
    fun declareWar(targetId: String) = applyActionResult(WorldActionHandler.declareWar(_worldState.value, targetId))
    fun attackTerritory(territoryId: String) {
        val res = WorldActionHandler.attackTerritory(_worldState.value, territoryId)
        if (!res.world.countries.containsKey(_selectedCountryId.value)) {
            _selectedCountryId.value = res.world.playerCountryId
        }
        if (_selectedTerritoryId.value == territoryId) {
            _selectedCountryId.value = res.world.territories[territoryId]?.ownerCountryId
        }
        applyActionResult(res)
    }
    fun launchOffensive(warId: String) {
        val res = WorldActionHandler.launchOffensive(_worldState.value, warId)
        if (!res.world.countries.containsKey(_selectedCountryId.value)) {
            _selectedCountryId.value = res.world.playerCountryId
        }
        applyActionResult(res)
    }
    fun fabricateClaim(territoryId: String) = applyActionResult(WorldActionHandler.fabricateClaim(_worldState.value, territoryId))
    fun offerPeace(warId: String, keepConquered: Boolean = true) = applyActionResult(WorldActionHandler.offerPeace(_worldState.value, warId, keepConquered))
    fun acceptPeaceOffer(warId: String) = applyActionResult(WorldActionHandler.acceptPeaceOffer(_worldState.value, warId))
    fun rejectPeaceOffer(warId: String) = applyActionResult(WorldActionHandler.rejectPeaceOffer(_worldState.value, warId))
    fun cancelPactOrAlliance(targetId: String) = applyActionResult(WorldActionHandler.cancelPactOrAlliance(_worldState.value, targetId))
    fun proposePeace(warId: String) = applyActionResult(WorldActionHandler.proposePeace(_worldState.value, warId))
    fun sendDiplomaticAction(targetId: String, action: String) = applyActionResult(WorldActionHandler.sendDiplomaticAction(_worldState.value, targetId, action))
    fun enactGovAction(action: String) = applyActionResult(WorldActionHandler.enactGovAction(_worldState.value, action))
    fun changeGovernmentType(gov: GovernmentType) = applyActionResult(WorldActionHandler.changeGovernmentType(_worldState.value, gov))
    fun resolveEventChoice(eventId: String, choiceId: String) {
        _worldState.value = WorldActionHandler.resolveEventChoice(_worldState.value, eventId, choiceId)
    }

    // --- WORLD EDITOR MUTATIONS ---
    fun replaceWorld(newWorld: WorldState) {
        val synced = if (newWorld.territories.isEmpty()) {
            newWorld.copy(territories = TerritoryBuilder.buildTerritoriesForCountries(newWorld.countries))
        } else newWorld
        _worldState.value = synced
        _selectedCountryId.value = synced.playerCountryId.ifBlank { null }
        _selectedTerritoryId.value = null
        showMsg(if (_languageCode.value == LanguageCode.BN) "বিশ্ব মানচিত্র আপডেট হয়েছে" else "World data updated")
    }

    fun updateEditedCountry(updated: Country) {
        val w = _worldState.value
        val updatedCountries = w.countries + (updated.id to updated)
        val updatedTerritories = w.territories.mapValues { (_, t) ->
            if (t.ownerCountryId == updated.id) t.copy(continent = updated.continent, coastal = updated.coastal) else t
        }
        _worldState.value = w.copy(countries = updatedCountries, territories = updatedTerritories)
    }

    fun addEditorCountry(name: String, continent: String, centerX: Double, centerY: Double, coastal: Boolean) {
        val w = _worldState.value
        val id = name.lowercase().replace(Regex("[^a-z0-9]"), "_").ifBlank { "nation_${w.countries.size + 1}" } + "_${w.countries.size + 1}"
        val palette = listOf(0xFF2563EB, 0xFF10B981, 0xFFF59E0B, 0xFFEC4899, 0xFF8B5CF6, 0xFF06B6D4)
        val color = palette[w.countries.size % palette.size]
        val cx = centerX.coerceIn(0.08, 0.92)
        val cy = centerY.coerceIn(0.08, 0.92)
        val poly = MapPolygon(
            id = "poly_$id",
            ownerCountryId = id,
            points = listOf(
                MapPoint(cx - 0.04, cy - 0.03),
                MapPoint(cx + 0.04, cy - 0.03),
                MapPoint(cx + 0.045, cy + 0.03),
                MapPoint(cx - 0.035, cy + 0.035)
            )
        )
        val newCountry = Country(
            id = id,
            name = name.ifBlank { "New Nation" },
            continent = continent.ifBlank { "Valoria" },
            colorHex = color,
            labelX = cx,
            labelY = cy,
            polygons = listOf(poly),
            neighborIds = emptyList(),
            coastal = coastal,
            ports = if (coastal) listOf(Port("port_$id", "$name Bay", 1, 140, cx, cy + 0.02)) else emptyList(),
            areaKm2 = 120_000.0,
            population = 10_000_000L,
            gdp = 800.0,
            treasury = 10_000.0,
            coinName = "Crowns",
            inflationRate = 2.0,
            debt = 300.0,
            taxRate = 17.5,
            budget = BudgetAllocation(),
            resources = ResourceStock(),
            army = 120,
            navy = if (coastal) 60 else 0,
            airForce = 40,
            defence = 80,
            militaryTech = 3,
            trainingLevel = 3,
            techLevel = 3,
            infrastructure = 3,
            education = 3,
            healthcare = 3,
            agriculture = 3,
            industry = 3,
            stability = 78.0,
            happiness = 75.0,
            corruption = 14.0,
            approval = 74.0,
            governmentType = GovernmentType.REPUBLIC
        )
        val updatedCountries = w.countries + (id to newCountry)
        val newTerrs = TerritoryBuilder.buildTerritoriesForCountries(mapOf(id to newCountry))
        _worldState.value = w.copy(
            countries = updatedCountries,
            territories = w.territories + newTerrs
        )
        _selectedCountryId.value = id
        _selectedTerritoryId.value = newTerrs.keys.firstOrNull()
        showMsg("Added ${newCountry.name}")
    }

    fun setEditorRelation(countryA: String, countryB: String, status: RelationStatus, score: Int) {
        if (countryA == countryB) return
        val w = _worldState.value
        val key = w.relationKey(countryA, countryB)
        val (a, b) = if (countryA <= countryB) countryA to countryB else countryB to countryA
        val rel = DiplomaticRelation(
            countryA = a,
            countryB = b,
            score = score.coerceIn(-100, 100),
            status = status,
            alliance = status == RelationStatus.ALLY,
            tradeAgreement = status == RelationStatus.ALLY || status == RelationStatus.FRIEND,
            nonAggressionPact = status == RelationStatus.ALLY || status == RelationStatus.FRIEND
        )
        _worldState.value = w.copy(relations = w.relations + (key to rel))
    }

    fun clearSnackbar() { _snackbarMessage.value = null }
    private fun showMsg(msg: String) { _snackbarMessage.value = msg }
}
