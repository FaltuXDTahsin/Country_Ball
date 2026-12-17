package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class LanguageCode { EN, BN }

enum class SimulationSpeed(val multiplier: Int, val label: String) {
    PAUSED(0, "||"),
    X1(1, "1x"),
    X2(2, "2x"),
    X4(4, "4x"),
    X8(8, "8x")
}

enum class MapMode {
    POLITICAL,
    DIPLOMATIC,
    MILITARY,
    ECONOMIC,
    MARITIME
}

enum class GovernmentType(val taxEfficiency: Double, val stabilityBonus: Double, val militaryBonus: Double, val corruptionBase: Double) {
    KINGDOM(0.95, 6.0, 1.05, 18.0),
    EMPIRE(1.05, 2.0, 1.18, 22.0),
    REPUBLIC(1.08, 5.0, 1.00, 14.0),
    DEMOCRACY(1.12, 8.0, 0.96, 10.0),
    MILITARY_GOVERNMENT(0.90, -4.0, 1.25, 26.0)
}

enum class RelationStatus {
    ALLY,
    FRIEND,
    NEUTRAL,
    RIVAL,
    ENEMY,
    AT_WAR
}

enum class UpgradeCategory(val baseCost: Double, val baseDurationDays: Int) {
    ECONOMY(1800.0, 14),
    EDUCATION(1600.0, 16),
    HEALTHCARE(1700.0, 16),
    INFRASTRUCTURE(2100.0, 18),
    TECHNOLOGY(2400.0, 20),
    AGRICULTURE(1400.0, 12),
    PORTS(2200.0, 18),
    MILITARY(2000.0, 15),
    DEFENCE(1900.0, 15),
    INDUSTRY(2300.0, 18)
}

enum class EventCategory {
    ECONOMIC_CRISIS,
    NATURAL_DISASTER,
    POLITICAL_CRISIS,
    TECH_DISCOVERY,
    TRADE_OPPORTUNITY,
    INDEPENDENCE_MOVEMENT,
    GLOBAL_RECESSION,
    DIPLOMATIC_EVENT
}

enum class LeaderboardCategory {
    LARGEST_COUNTRIES,
    STRONGEST_MILITARY,
    RICHEST_COUNTRIES,
    HIGHEST_GDP,
    LARGEST_POPULATION,
    MOST_DEVELOPED,
    POWERFUL_ALLIANCES,
    OVERALL_GLOBAL_POWER
}

enum class GameScreen {
    MAIN_MENU,
    COUNTRY_SELECTION,
    WORLD_MAP,
    COUNTRY_DASHBOARD,
    ECONOMY,
    MILITARY,
    WAR_DASHBOARD,
    DIPLOMACY,
    PORTS_AND_TRADE,
    TECHNOLOGY,
    GOVERNMENT,
    GLOBAL_RANKINGS,
    EVENTS,
    SETTINGS,
    WORLD_EDITOR
}

data class MapPoint(
    val x: Double,
    val y: Double
)

data class MapPolygon(
    val id: String,
    val points: List<MapPoint>,
    val ownerCountryId: String
)

data class Territory(
    val id: String,
    val name: String,
    val ownerCountryId: String,
    val originalCountryId: String,
    val continent: String,
    val areaKm2: Double,
    val population: Long,
    val gdpContribution: Double,
    val resources: ResourceStock = ResourceStock(40.0, 30.0, 25.0, 10.0),
    val defenseBonus: Int = 10,
    val coastal: Boolean = false,
    val isCapital: Boolean = false,
    val centerX: Double,
    val centerY: Double,
    val points: List<MapPoint>,
    val adjacentTerritoryIds: List<String> = emptyList(),
    val claimCountryIds: List<String> = emptyList()
)

data class Port(
    val id: String,
    val name: String,
    val level: Int,
    val capacity: Int,
    val x: Double,
    val y: Double
)

data class ResourceStock(
    val food: Double = 100.0,
    val iron: Double = 80.0,
    val energy: Double = 70.0,
    val rareMinerals: Double = 30.0
)

data class BudgetAllocation(
    val militaryPercent: Int = 22,
    val educationPercent: Int = 16,
    val healthcarePercent: Int = 16,
    val infrastructurePercent: Int = 18,
    val researchPercent: Int = 14,
    val administrationPercent: Int = 14
) {
    val totalPercent: Int
        get() = militaryPercent + educationPercent + healthcarePercent + infrastructurePercent + researchPercent + administrationPercent
}

data class Country(
    val id: String,
    val name: String,
    val continent: String,
    val colorHex: Long,
    val labelX: Double,
    val labelY: Double,
    val polygons: List<MapPolygon>,
    val neighborIds: List<String>,
    val coastal: Boolean,
    val ports: List<Port>,
    val areaKm2: Double,
    val population: Long,
    val gdp: Double,
    val treasury: Double,
    val coinName: String,
    val inflationRate: Double,
    val debt: Double,
    val taxRate: Double,
    val budget: BudgetAllocation,
    val resources: ResourceStock,
    val army: Int,
    val navy: Int,
    val airForce: Int,
    val defence: Int,
    val militaryTech: Int,
    val trainingLevel: Int,
    val techLevel: Int,
    val infrastructure: Int,
    val education: Int,
    val healthcare: Int,
    val agriculture: Int,
    val industry: Int,
    val stability: Double,
    val happiness: Double,
    val corruption: Double,
    val approval: Double,
    val governmentType: GovernmentType,
    val warExhaustion: Double = 0.0,
    val recoveryDays: Int = 0,
    val tradeExportVolume: Double = 0.0,
    val tradeImportVolume: Double = 0.0,
    val lastNetIncome: Double = 0.0,
    val playerControlled: Boolean = false
) {
    val portCapacity: Int
        get() = ports.sumOf { it.capacity }

    val hasOperationalPort: Boolean
        get() = coastal && ports.isNotEmpty()

    val militaryPower: Double
        get() {
            val resourceFactor = (1.0 + (resources.iron + resources.energy) / 1000.0).coerceIn(0.85, 1.35)
            val techMult = 1.0 + (militaryTech * 0.08)
            val trainMult = 0.8 + (trainingLevel * 0.05)
            val govMult = governmentType.militaryBonus
            val raw = (army * 1.15 + navy * 1.30 + airForce * 1.50 + defence * 0.95)
            return raw * techMult * trainMult * govMult * resourceFactor
        }

    val developmentScore: Double
        get() = (techLevel * 14.0 + infrastructure * 12.0 + education * 11.0 + healthcare * 11.0 + industry * 10.0 + agriculture * 8.0 + stability * 0.4 + happiness * 0.4)

    val overallPowerScore: Double
        get() = militaryPower * 0.36 + (gdp / 40.0) * 0.30 + developmentScore * 0.22 + (population / 1_000_000.0) * 1.4 + (areaKm2 / 15_000.0)
}

data class DiplomaticRelation(
    val countryA: String,
    val countryB: String,
    val score: Int, // -100 to +100
    val status: RelationStatus,
    val alliance: Boolean = false,
    val tradeAgreement: Boolean = false,
    val nonAggressionPact: Boolean = false,
    val militaryAccess: Boolean = false,
    val peaceTreatyUntilDay: Int = 0
) {
    fun involves(id: String): Boolean = countryA == id || countryB == id
    fun other(id: String): String = if (countryA == id) countryB else countryA
}

data class Alliance(
    val id: String,
    val name: String,
    val memberIds: List<String>,
    val leaderId: String,
    val formedDay: Int
)

data class TradeRoute(
    val id: String,
    val fromCountryId: String,
    val toCountryId: String,
    val resourceType: String,
    val dailyValue: Double,
    val maritime: Boolean
)

data class War(
    val id: String,
    val attackerId: String,
    val defenderId: String,
    val startDay: Int,
    val attackerScore: Double = 50.0,
    val defenderScore: Double = 50.0,
    val overseas: Boolean = false,
    val active: Boolean = true,
    val capturedByAttackerIds: List<String> = emptyList(),
    val capturedByDefenderIds: List<String> = emptyList(),
    val warCostAttacker: Double = 0.0,
    val warCostDefender: Double = 0.0,
    val coalitionAttackerIds: List<String> = emptyList(),
    val coalitionDefenderIds: List<String> = emptyList(),
    val pendingPeaceOfferFromId: String? = null,
    val pendingPeaceOfferTermsEn: String = "",
    val pendingPeaceOfferTermsBn: String = ""
)

data class UpgradeProject(
    val id: String,
    val countryId: String,
    val category: UpgradeCategory,
    val cost: Double,
    val totalDays: Int,
    val remainingDays: Int
)

data class EventChoice(
    val id: String,
    val labelEn: String,
    val labelBn: String,
    val treasuryDelta: Double = 0.0,
    val stabilityDelta: Double = 0.0,
    val happinessDelta: Double = 0.0,
    val corruptionDelta: Double = 0.0,
    val approvalDelta: Double = 0.0,
    val gdpPercentDelta: Double = 0.0
)

data class WorldEvent(
    val id: String,
    val day: Int,
    val category: EventCategory,
    val targetCountryId: String,
    val titleEn: String,
    val titleBn: String,
    val descriptionEn: String,
    val descriptionBn: String,
    val choices: List<EventChoice> = emptyList(),
    val resolved: Boolean = false
)

data class GlobalRankingEntry(
    val rank: Int,
    val id: String,
    val name: String,
    val secondaryLabel: String,
    val metricValue: Double,
    val colorHex: Long,
    val isPlayer: Boolean
)

data class WorldState(
    val worldName: String = "Aethelgardia",
    val tickDay: Int = 1,
    val speed: SimulationSpeed = SimulationSpeed.PAUSED,
    val playerCountryId: String = "",
    val campaignStarted: Boolean = false,
    val countries: Map<String, Country> = emptyMap(),
    val territories: Map<String, Territory> = emptyMap(),
    val relations: Map<String, DiplomaticRelation> = emptyMap(),
    val alliances: List<Alliance> = emptyList(),
    val tradeRoutes: List<TradeRoute> = emptyList(),
    val wars: List<War> = emptyList(),
    val upgradeQueue: List<UpgradeProject> = emptyList(),
    val events: List<WorldEvent> = emptyList(),
    val globalRecessionDays: Int = 0
) {
    val playerCountry: Country?
        get() = if (playerCountryId.isBlank()) null else countries[playerCountryId]

    fun territoriesOf(countryId: String): List<Territory> =
        territories.values.filter { it.ownerCountryId == countryId }

    fun territoryOwner(territoryId: String): Country? =
        territories[territoryId]?.let { countries[it.ownerCountryId] }

    fun relationKey(a: String, b: String): String =
        if (a <= b) "${a}__${b}" else "${b}__${a}"

    fun getRelation(a: String, b: String): DiplomaticRelation {
        val key = relationKey(a, b)
        return relations[key] ?: DiplomaticRelation(
            countryA = minOf(a, b),
            countryB = maxOf(a, b),
            score = 0,
            status = RelationStatus.NEUTRAL
        )
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class SaveSlotMetadata(
    @DocumentId val id: String = "",
    val userId: String = "",
    val slotName: String = "",
    val autoSave: Boolean = false,
    val playerCountryId: String = "",
    val playerCountryName: String = "",
    val worldName: String = "",
    val gameDay: Long = 1L,
    val globalRank: Long = 1L,
    val treasury: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPreferencesDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val themeMode: String = ThemeMode.SYSTEM.name,
    val languageCode: String = LanguageCode.EN.name,
    val autoSaveIntervalDays: Long = 30L,
    val preferredSpeed: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
