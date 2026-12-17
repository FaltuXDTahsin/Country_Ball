package com.example.engine

import com.example.model.*
import kotlin.math.max
import kotlin.random.Random

object SimulationEngine {

    fun stepDay(state: WorldState, random: Random = Random.Default): WorldState {
        if (!state.campaignStarted || state.playerCountryId.isBlank()) {
            return state
        }
        val nextDay = state.tickDay + 1
        val countries = state.countries.toMutableMap()
        val territories = state.territories.toMutableMap()
        val relations = state.relations.toMutableMap()
        var alliances = state.alliances.toMutableList()
        var tradeRoutes = state.tradeRoutes.toMutableList()
        var wars = state.wars.toMutableList()
        var upgrades = state.upgradeQueue.toMutableList()
        val events = state.events.toMutableList()
        var recessionDays = max(0, state.globalRecessionDays - 1)

        // 1. Process Upgrade Queue
        val remainingUpgrades = mutableListOf<UpgradeProject>()
        for (proj in upgrades) {
            val updated = proj.copy(remainingDays = proj.remainingDays - 1)
            if (updated.remainingDays <= 0) {
                countries[proj.countryId]?.let { c ->
                    countries[proj.countryId] = applyUpgradeCompletion(c, proj.category)
                    if (c.id == state.playerCountryId) {
                        events.add(
                            WorldEvent(
                                id = "evt_upg_${nextDay}_${proj.id}",
                                day = nextDay,
                                category = EventCategory.TECH_DISCOVERY,
                                targetCountryId = c.id,
                                titleEn = "${proj.category.name.lowercase().replaceFirstChar { it.uppercase() }} Project Completed",
                                titleBn = "${proj.category.name} উন্নয়ন প্রকল্প সম্পন্ন",
                                descriptionEn = "${c.name} completed a ${proj.category.name.lowercase()} upgrade, boosting national output.",
                                descriptionBn = "${c.name} একটি উন্নয়ন প্রকল্প সম্পন্ন করেছে।",
                                resolved = true
                            )
                        )
                    }
                }
            } else {
                remainingUpgrades.add(updated)
            }
        }
        upgrades = remainingUpgrades

        // 2. Daily Economy, Population, Resources, Inflation, Debt, Politics per country
        val tradeIncomeByCountry = mutableMapOf<String, Double>()
        for (route in tradeRoutes) {
            val c1 = countries[route.fromCountryId]
            val c2 = countries[route.toCountryId]
            if (c1 != null && c2 != null) {
                val portBonus = if (route.maritime) {
                    1.0 + ((c1.portCapacity + c2.portCapacity) / 1200.0).coerceAtMost(0.6)
                } else 1.0
                val valPerDay = route.dailyValue * portBonus * (if (recessionDays > 0) 0.65 else 1.0)
                tradeIncomeByCountry[c1.id] = (tradeIncomeByCountry[c1.id] ?: 0.0) + valPerDay
                tradeIncomeByCountry[c2.id] = (tradeIncomeByCountry[c2.id] ?: 0.0) + valPerDay * 0.92
            }
        }

        val activeWarCountries = wars.filter { it.active }.flatMap {
            listOf(it.attackerId, it.defenderId) + it.coalitionAttackerIds + it.coalitionDefenderIds
        }.toSet()

        for ((id, c) in countries.toMap()) {
            val inWar = activeWarCountries.contains(id)
            val recessionFactor = if (recessionDays > 0) 0.80 else 1.0
            val recoveryFactor = if (c.recoveryDays > 0) 0.82 else 1.0

            // GDP growth
            val eduTechBoost = (c.education * 0.00018 + c.techLevel * 0.00022 + c.infrastructure * 0.00015)
            val taxDrag = ((c.taxRate - 18.0).coerceAtLeast(0.0) * 0.00012)
            val inflationDrag = (c.inflationRate * 0.00010)
            val stabilityFactor = (c.stability / 100.0).coerceIn(0.4, 1.15)
            val gdpDeltaRate = ((0.00035 + eduTechBoost - taxDrag - inflationDrag) * stabilityFactor * recessionFactor * recoveryFactor)
                .coerceIn(-0.004, 0.005)
            val newGdp = max(120.0, c.gdp * (1.0 + gdpDeltaRate))

            // Tax collection & trade
            val taxRevenue = (newGdp * (c.taxRate / 100.0) * c.governmentType.taxEfficiency * 0.24) * (1.0 - c.corruption / 200.0)
            val tradeRev = tradeIncomeByCountry[id] ?: 0.0
            val resourceRev = (c.resources.iron * 0.14 + c.resources.energy * 0.16 + c.resources.rareMinerals * 0.28) * 0.35

            // Upkeep
            val milUpkeep = (c.army * 0.22 + c.navy * 0.28 + c.airForce * 0.36 + c.defence * 0.14) *
                (0.75 + c.budget.militaryPercent / 55.0) * (if (inWar) 1.45 else 1.0)
            val civicUpkeep = (newGdp * 0.032) * ((c.budget.educationPercent + c.budget.healthcarePercent + c.budget.infrastructurePercent + c.budget.researchPercent) / 68.0)
            val debtInterest = c.debt * 0.0012
            val portUpkeep = c.ports.sumOf { it.level * 12.0 }

            val netIncome = (taxRevenue + tradeRev + resourceRev) - (milUpkeep + civicUpkeep + debtInterest + portUpkeep)
            var newTreasury = c.treasury + netIncome
            var newDebt = c.debt
            if (newTreasury < 0.0) {
                newDebt += (-newTreasury) + 250.0
                newTreasury = 250.0
            }

            // Inflation
            val moneyPressure = if (newDebt > newGdp * 1.4) 0.03 else -0.01
            val taxInflation = if (c.taxRate > 25.0) 0.015 else 0.0
            val newInflation = (c.inflationRate + moneyPressure + taxInflation + (if (inWar) 0.02 else -0.008)).coerceIn(0.6, 18.0)

            // Resources
            val foodProd = (c.agriculture * 2.2 + c.areaKm2 / 65000.0) * recoveryFactor
            val foodCons = (c.population / 10_000_000.0) * 1.5
            val ironProd = (c.industry * 1.6 + 1.4) * recoveryFactor
            val energyProd = (c.industry * 1.2 + c.infrastructure * 1.1) * recoveryFactor
            val rareProd = (c.techLevel * 0.55 + 0.6)
            val newResources = ResourceStock(
                food = (c.resources.food + foodProd - foodCons).coerceIn(10.0, 999.0),
                iron = (c.resources.iron + ironProd - (if (inWar) 2.2 else 0.5)).coerceIn(10.0, 999.0),
                energy = (c.resources.energy + energyProd - (if (inWar) 2.0 else 0.6)).coerceIn(10.0, 999.0),
                rareMinerals = (c.resources.rareMinerals + rareProd - 0.2).coerceIn(5.0, 999.0)
            )

            // Population
            val foodBonus = if (newResources.food > 40.0) 0.00018 else -0.00025
            val healthBonus = c.healthcare * 0.00004
            val warCasualties = if (inWar) -0.00018 else 0.0
            val popGrowth = (foodBonus + healthBonus + warCasualties).coerceIn(-0.001, 0.0012)
            val newPop = max(500_000L, (c.population * (1.0 + popGrowth)).toLong())

            // Political factors
            val taxPressure = ((c.taxRate - 18.0) * 0.08)
            val healthcareBoost = (c.budget.healthcarePercent - 14) * 0.025
            val eduBoost = (c.budget.educationPercent - 14) * 0.02
            val newCorruption = (c.corruption + (c.governmentType.corruptionBase - c.corruption) * 0.015 - c.budget.administrationPercent * 0.006).coerceIn(2.0, 65.0)
            val warExh = if (inWar) (c.warExhaustion + 0.45).coerceAtMost(100.0) else (c.warExhaustion - 0.55).coerceAtLeast(0.0)
            val targetHappiness = (72.0 + healthcareBoost * 15 + eduBoost * 10 - taxPressure * 8 - newInflation * 1.4 - warExh * 0.35 - newCorruption * 0.25).coerceIn(10.0, 98.0)
            val newHappiness = (c.happiness + (targetHappiness - c.happiness) * 0.08).coerceIn(5.0, 99.0)
            val targetStability = (70.0 + c.governmentType.stabilityBonus + (newHappiness - 60.0) * 0.35 - newCorruption * 0.3 - warExh * 0.3).coerceIn(8.0, 99.0)
            val newStability = (c.stability + (targetStability - c.stability) * 0.08).coerceIn(5.0, 99.0)
            val newApproval = ((newHappiness * 0.55 + newStability * 0.45) - taxPressure * 2.0).coerceIn(5.0, 98.0)

            var updatedCountry = c.copy(
                population = newPop,
                gdp = newGdp,
                treasury = newTreasury,
                debt = newDebt,
                inflationRate = newInflation,
                resources = newResources,
                stability = newStability,
                happiness = newHappiness,
                corruption = newCorruption,
                approval = newApproval,
                warExhaustion = warExh,
                recoveryDays = max(0, c.recoveryDays - 1),
                tradeExportVolume = tradeRev,
                tradeImportVolume = tradeRev * 0.78,
                lastNetIncome = netIncome
            )

            // Revolution / Crisis check when stability is dangerously low
            if (newStability < 24.0 && nextDay % 10 == 0) {
                if (c.id == state.playerCountryId) {
                    events.add(
                        WorldEvent(
                            id = "evt_rev_${nextDay}_${c.id}",
                            day = nextDay,
                            category = EventCategory.POLITICAL_CRISIS,
                            targetCountryId = c.id,
                            titleEn = "Revolution & Civil Instability!",
                            titleBn = "বিপ্লব ও নাগরিক অস্থিরতা!",
                            descriptionEn = "Low stability (${newStability.toInt()}%) has sparked mass protests in ${c.name}.",
                            descriptionBn = "নিম্ন স্থিতিশীলতার (${newStability.toInt()}%) কারণে ${c.name}-এ গণবিক্ষোভ শুরু হয়েছে।",
                            choices = listOf(
                                EventChoice("ch_reform", "Grant Concessions (-1,500, +16 Stability)", "সংস্কার ঘোষণা (-১,৫০০, +১৬ স্থিতিশীলতা)", treasuryDelta = -1500.0, stabilityDelta = 16.0, happinessDelta = 14.0, approvalDelta = 12.0),
                                EventChoice("ch_crackdown", "Emergency Decree (+8 Stability, -10 Happiness)", "জরুরি আইন (+৮ স্থিতিশীলতা, -১০ সুখ)", stabilityDelta = 8.0, happinessDelta = -10.0, approvalDelta = -8.0)
                            )
                        )
                    )
                } else {
                    val altGov = GovernmentType.values().filter { it != updatedCountry.governmentType }.random(random)
                    updatedCountry = updatedCountry.copy(
                        governmentType = altGov,
                        stability = 48.0,
                        happiness = 46.0,
                        approval = 50.0,
                        warExhaustion = 0.0
                    )
                }
            }

            countries[id] = updatedCountry
        }

        // 3. Resolve Active Wars (Coalitions + Territory Capture + Peace Offers)
        val updatedWars = mutableListOf<War>()
        for (war in wars) {
            if (!war.active) continue
            val att = countries[war.attackerId]
            val def = countries[war.defenderId]
            if (att == null || def == null) continue

            val coalitionAttPower = war.coalitionAttackerIds.sumOf { (countries[it]?.militaryPower ?: 0.0) * 0.25 }
            val coalitionDefPower = war.coalitionDefenderIds.sumOf { (countries[it]?.militaryPower ?: 0.0) * 0.25 }

            val attPower = (att.militaryPower + coalitionAttPower) * (0.92 + random.nextDouble() * 0.16)
            val defPower = (def.militaryPower + coalitionDefPower + def.defence * 0.35) * (0.92 + random.nextDouble() * 0.16)
            val ratio = (attPower - defPower) / max(80.0, attPower + defPower)
            val shift = (ratio * 16.0).coerceIn(-7.0, 7.0)

            var newAttScore = (war.attackerScore + shift).coerceIn(0.0, 100.0)
            var newDefScore = (100.0 - newAttScore).coerceIn(0.0, 100.0)

            // Daily war cost & attrition
            val dailyWarCostAtt = 140.0 + att.army * 0.35
            val dailyWarCostDef = 130.0 + def.army * 0.32
            val attLoss = max(1, (att.army * 0.008).toInt())
            val defLoss = max(1, (def.army * 0.008).toInt())
            countries[att.id] = att.copy(
                army = max(12, att.army - attLoss),
                treasury = max(0.0, att.treasury - dailyWarCostAtt * 0.4)
            )
            countries[def.id] = def.copy(
                army = max(12, def.army - defLoss),
                treasury = max(0.0, def.treasury - dailyWarCostDef * 0.4)
            )

            var currentWar = war.copy(
                attackerScore = newAttScore,
                defenderScore = newDefScore,
                warCostAttacker = war.warCostAttacker + dailyWarCostAtt,
                warCostDefender = war.warCostDefender + dailyWarCostDef
            )

            val tempState = state.copy(
                tickDay = nextDay,
                countries = countries,
                territories = territories,
                relations = relations,
                alliances = alliances,
                tradeRoutes = tradeRoutes,
                wars = updatedWars + currentWar,
                upgradeQueue = upgrades
            )

            // Territory capture on decisive battle thresholds
            var warEnded = false
            if (newAttScore >= 85.0) {
                val targetTerr = pickBestCaptureTerritory(tempState, att.id, def.id)
                if (targetTerr != null) {
                    val outcome = applyTerritoryTransferInternal(
                        countries = countries,
                        territories = territories,
                        relations = relations,
                        alliances = alliances,
                        tradeRoutes = tradeRoutes,
                        upgrades = upgrades,
                        territoryId = targetTerr.id,
                        winnerId = att.id,
                        playerCountryId = state.playerCountryId,
                        day = nextDay,
                        war = currentWar
                    )
                    outcome.event?.let { events.add(it) }
                    currentWar = outcome.updatedWar ?: currentWar
                    warEnded = outcome.warConcluded
                    if (!warEnded) {
                        newAttScore = 62.0
                        newDefScore = 38.0
                        currentWar = currentWar.copy(attackerScore = newAttScore, defenderScore = newDefScore)
                    }
                }
            } else if (newDefScore >= 85.0) {
                val targetTerr = pickBestCaptureTerritory(tempState, def.id, att.id)
                if (targetTerr != null) {
                    val outcome = applyTerritoryTransferInternal(
                        countries = countries,
                        territories = territories,
                        relations = relations,
                        alliances = alliances,
                        tradeRoutes = tradeRoutes,
                        upgrades = upgrades,
                        territoryId = targetTerr.id,
                        winnerId = def.id,
                        playerCountryId = state.playerCountryId,
                        day = nextDay,
                        war = currentWar
                    )
                    outcome.event?.let { events.add(it) }
                    currentWar = outcome.updatedWar ?: currentWar
                    warEnded = outcome.warConcluded
                    if (!warEnded) {
                        newDefScore = 62.0
                        newAttScore = 38.0
                        currentWar = currentWar.copy(attackerScore = newAttScore, defenderScore = newDefScore)
                    }
                }
            }

            if (warEnded) continue

            // AI-only wars settle for peace if both/either exhausted
            if (att.id != state.playerCountryId && def.id != state.playerCountryId &&
                !currentWar.coalitionAttackerIds.contains(state.playerCountryId) &&
                !currentWar.coalitionDefenderIds.contains(state.playerCountryId) &&
                (att.warExhaustion > 52.0 || def.warExhaustion > 52.0)
            ) {
                setPeaceRelation(relations, att.id, def.id, nextDay + 20)
                continue
            }

            // AI sends Peace Offer to player if AI is losing or exhausted
            val playerIsAttacker = currentWar.attackerId == state.playerCountryId
            val playerIsDefender = currentWar.defenderId == state.playerCountryId
            if ((playerIsAttacker || playerIsDefender) && currentWar.pendingPeaceOfferFromId == null && nextDay - currentWar.startDay >= 4) {
                val aiId = if (playerIsAttacker) def.id else att.id
                val aiCountry = countries[aiId]
                val aiScore = if (playerIsAttacker) currentWar.defenderScore else currentWar.attackerScore
                val aiLostLand = if (playerIsAttacker) currentWar.capturedByAttackerIds.isNotEmpty() else currentWar.capturedByDefenderIds.isNotEmpty()
                if (aiCountry != null && (aiCountry.warExhaustion > 36.0 || aiScore < 35.0 || aiLostLand) && random.nextDouble() < 0.25) {
                    currentWar = currentWar.copy(
                        pendingPeaceOfferFromId = aiId,
                        pendingPeaceOfferTermsEn = "${aiCountry.name} proposes a 25-day Peace Treaty & border freeze (captured territories remain yours).",
                        pendingPeaceOfferTermsBn = "${aiCountry.name} ২৫ দিনের শান্তি চুক্তির প্রস্তাব দিয়েছে (দখলকৃত প্রদেশ আপনারই থাকবে)।"
                    )
                    events.add(
                        WorldEvent(
                            id = "evt_peaceoffer_${nextDay}_${currentWar.id}",
                            day = nextDay,
                            category = EventCategory.DIPLOMATIC_EVENT,
                            targetCountryId = state.playerCountryId,
                            titleEn = "Peace Offer from ${aiCountry.name}",
                            titleBn = "${aiCountry.name}-এর শান্তি প্রস্তাব",
                            descriptionEn = currentWar.pendingPeaceOfferTermsEn,
                            descriptionBn = currentWar.pendingPeaceOfferTermsBn,
                            resolved = true
                        )
                    )
                }
            }

            updatedWars.add(currentWar)
        }
        updatedWars.retainAll { countries.containsKey(it.attackerId) && countries.containsKey(it.defenderId) }
        wars = updatedWars

        // 4. Independence Movements in Conquered Territories (every 15 days)
        if (nextDay % 15 == 0) {
            val occupiedTerrs = territories.values.filter { it.ownerCountryId != it.originalCountryId }
            for (occ in occupiedTerrs) {
                val holder = countries[occ.ownerCountryId] ?: continue
                if (holder.stability < 45.0 || holder.warExhaustion > 62.0) {
                    if (holder.id == state.playerCountryId && events.none { it.category == EventCategory.INDEPENDENCE_MOVEMENT && !it.resolved }) {
                        events.add(
                            WorldEvent(
                                id = "evt_indep_${nextDay}_${occ.id}",
                                day = nextDay,
                                category = EventCategory.INDEPENDENCE_MOVEMENT,
                                targetCountryId = holder.id,
                                titleEn = "Independence Movement in ${occ.name}!",
                                titleBn = "${occ.name}-এ স্বাধীনতা আন্দোলন!",
                                descriptionEn = "Local resistance in conquered ${occ.name} demands autonomy due to low stability (${holder.stability.toInt()}%).",
                                descriptionBn = "অস্থিরতার কারণে দখলকৃত ${occ.name}-এ স্থানীয় বিদ্রোহ ও স্বাধীনতার দাবি উঠেছে।",
                                choices = listOf(
                                    EventChoice("ch_garrison", "Reinforce Garrison (-900 Coins, +6 Stability)", "সামরিক টহল জোরদার (-৯০০ মুদ্রা, +৬ স্থিতিশীলতা)", treasuryDelta = -900.0, stabilityDelta = 6.0),
                                    EventChoice("ch_autonomy", "Local Autonomy Charter (-600 Coins, +10 Happiness)", "স্বায়ত্তশাসন সনদ (-৬০০ মুদ্রা, +১০ সুখ)", treasuryDelta = -600.0, happinessDelta = 10.0, approvalDelta = 5.0)
                                )
                            )
                        )
                        break
                    } else if (holder.id != state.playerCountryId && holder.stability < 28.0 && random.nextDouble() < 0.25) {
                        // AI loses unrest-ridden conquered province back to original nation if original exists
                        if (countries.containsKey(occ.originalCountryId)) {
                            val outcome = applyTerritoryTransferInternal(
                                countries = countries,
                                territories = territories,
                                relations = relations,
                                alliances = alliances,
                                tradeRoutes = tradeRoutes,
                                upgrades = upgrades,
                                territoryId = occ.id,
                                winnerId = occ.originalCountryId,
                                playerCountryId = state.playerCountryId,
                                day = nextDay,
                                war = null
                            )
                            outcome.event?.let { events.add(it) }
                        }
                    }
                }
            }
        }

        // 5. Autonomous AI Nations Cycle (every 7 days)
        if (nextDay % 7 == 0) {
            val aiResult = runAiCycle(
                nextDay = nextDay,
                playerId = state.playerCountryId,
                countries = countries,
                territories = territories,
                relations = relations,
                alliances = alliances,
                tradeRoutes = tradeRoutes,
                wars = wars,
                upgrades = upgrades,
                events = events,
                random = random
            )
            alliances = aiResult.alliances.toMutableList()
            tradeRoutes = aiResult.tradeRoutes.toMutableList()
            wars = aiResult.wars.toMutableList()
            upgrades = aiResult.upgrades.toMutableList()
        }

        // 6. Dynamic World Events (every 12 days)
        if (nextDay % 12 == 0) {
            val spawned = generateDynamicEvent(nextDay, state.playerCountryId, countries, random)
            if (spawned != null) {
                events.add(spawned)
                if (spawned.category == EventCategory.GLOBAL_RECESSION) {
                    recessionDays = 18
                } else if (spawned.choices.isEmpty()) {
                    countries[spawned.targetCountryId]?.let { tc ->
                        val deltaTreasury = when (spawned.category) {
                            EventCategory.NATURAL_DISASTER -> -900.0
                            EventCategory.TRADE_OPPORTUNITY -> 1200.0
                            EventCategory.TECH_DISCOVERY -> 600.0
                            else -> 0.0
                        }
                        countries[tc.id] = tc.copy(
                            treasury = max(0.0, tc.treasury + deltaTreasury),
                            stability = (tc.stability + if (spawned.category == EventCategory.NATURAL_DISASTER) -5.0 else 3.0).coerceIn(10.0, 99.0)
                        )
                    }
                }
            }
        }

        return state.copy(
            tickDay = nextDay,
            countries = countries,
            territories = territories,
            relations = relations,
            alliances = alliances,
            tradeRoutes = tradeRoutes,
            wars = wars,
            upgradeQueue = upgrades,
            events = events.takeLast(50),
            globalRecessionDays = recessionDays
        )
    }

    private fun pickBestCaptureTerritory(world: WorldState, winnerId: String, loserId: String): Territory? {
        val eligible = ReachabilityGraph.eligibleAttackTerritories(world, winnerId, loserId)
        if (eligible.isNotEmpty()) return eligible.first()
        return world.territoriesOf(loserId).sortedBy { it.isCapital }.firstOrNull()
    }

    private fun applyUpgradeCompletion(c: Country, category: UpgradeCategory): Country {
        return when (category) {
            UpgradeCategory.ECONOMY -> c.copy(gdp = c.gdp * 1.07, treasury = c.treasury + 600.0)
            UpgradeCategory.EDUCATION -> c.copy(education = c.education + 1, happiness = (c.happiness + 3.0).coerceAtMost(99.0))
            UpgradeCategory.HEALTHCARE -> c.copy(healthcare = c.healthcare + 1, happiness = (c.happiness + 4.0).coerceAtMost(99.0))
            UpgradeCategory.INFRASTRUCTURE -> c.copy(infrastructure = c.infrastructure + 1, gdp = c.gdp * 1.04)
            UpgradeCategory.TECHNOLOGY -> c.copy(techLevel = c.techLevel + 1, militaryTech = c.militaryTech + 1)
            UpgradeCategory.AGRICULTURE -> c.copy(agriculture = c.agriculture + 1, resources = c.resources.copy(food = c.resources.food + 60.0))
            UpgradeCategory.PORTS -> {
                val updatedPorts = if (c.ports.isEmpty() && c.coastal) {
                    listOf(Port("port_${c.id}_1", "${c.name} Harbor", 1, 150, c.labelX, c.labelY))
                } else {
                    c.ports.mapIndexed { idx, p -> if (idx == 0) p.copy(level = p.level + 1, capacity = p.capacity + 75) else p }
                }
                c.copy(ports = updatedPorts)
            }
            UpgradeCategory.MILITARY -> c.copy(trainingLevel = c.trainingLevel + 1, army = c.army + 25)
            UpgradeCategory.DEFENCE -> c.copy(defence = c.defence + 30)
            UpgradeCategory.INDUSTRY -> c.copy(industry = c.industry + 1, resources = c.resources.copy(iron = c.resources.iron + 40.0, energy = c.resources.energy + 35.0))
        }
    }

    fun transferTerritory(
        world: WorldState,
        territoryId: String,
        winnerId: String,
        warId: String? = null
    ): Pair<WorldState, WorldEvent?> {
        val countries = world.countries.toMutableMap()
        val territories = world.territories.toMutableMap()
        val relations = world.relations.toMutableMap()
        val alliances = world.alliances.toMutableList()
        val tradeRoutes = world.tradeRoutes.toMutableList()
        val upgrades = world.upgradeQueue.toMutableList()
        val existingWar = warId?.let { id -> world.wars.firstOrNull { it.id == id } }

        val outcome = applyTerritoryTransferInternal(
            countries = countries,
            territories = territories,
            relations = relations,
            alliances = alliances,
            tradeRoutes = tradeRoutes,
            upgrades = upgrades,
            territoryId = territoryId,
            winnerId = winnerId,
            playerCountryId = world.playerCountryId,
            day = world.tickDay,
            war = existingWar
        )

        val updatedWars = world.wars.mapNotNull { w ->
            if (warId != null && w.id == warId) {
                if (outcome.warConcluded) null else outcome.updatedWar ?: w
            } else if (!countries.containsKey(w.attackerId) || !countries.containsKey(w.defenderId)) {
                null
            } else {
                w
            }
        }
        val nextEvents = if (outcome.event != null) (world.events + outcome.event).takeLast(50) else world.events
        return world.copy(
            countries = countries,
            territories = territories,
            relations = relations,
            alliances = alliances,
            tradeRoutes = tradeRoutes,
            upgradeQueue = upgrades,
            wars = updatedWars,
            events = nextEvents
        ) to outcome.event
    }

    fun conquerOrTransferTerritory(
        world: WorldState,
        winnerId: String,
        loserId: String,
        warId: String
    ): Pair<WorldState, WorldEvent?> {
        val targetTerr = pickBestCaptureTerritory(world, winnerId, loserId)
        if (targetTerr != null) {
            return transferTerritory(world, targetTerr.id, winnerId, warId)
        }
        return world to null
    }

    private data class TransferOutcome(
        val event: WorldEvent?,
        val updatedWar: War?,
        val warConcluded: Boolean
    )

    private fun applyTerritoryTransferInternal(
        countries: MutableMap<String, Country>,
        territories: MutableMap<String, Territory>,
        relations: MutableMap<String, DiplomaticRelation>,
        alliances: MutableList<Alliance>,
        tradeRoutes: MutableList<TradeRoute>,
        upgrades: MutableList<UpgradeProject>,
        territoryId: String,
        winnerId: String,
        playerCountryId: String,
        day: Int,
        war: War?
    ): TransferOutcome {
        val terr = territories[territoryId] ?: return TransferOutcome(null, war, false)
        val loserId = terr.ownerCountryId
        if (loserId == winnerId) return TransferOutcome(null, war, false)
        val winner = countries[winnerId] ?: return TransferOutcome(null, war, false)
        val loser = countries[loserId] ?: return TransferOutcome(null, war, false)

        val loserRemainingBefore = territories.values.filter { it.ownerCountryId == loserId }

        // Guard player from total deletion if only 1 province remains -> peace reparations
        if (loser.id == playerCountryId && loserRemainingBefore.size <= 1) {
            val reparations = (loser.treasury * 0.25).coerceAtLeast(300.0)
            countries[winner.id] = winner.copy(
                treasury = winner.treasury + reparations,
                warExhaustion = 0.0,
                recoveryDays = 10
            )
            countries[loser.id] = loser.copy(
                treasury = max(250.0, loser.treasury - reparations),
                stability = (loser.stability - 8.0).coerceAtLeast(15.0),
                warExhaustion = 0.0,
                recoveryDays = 15
            )
            setPeaceRelation(relations, winner.id, loser.id, day + 25)
            val evt = WorldEvent(
                id = "evt_rep_${day}_${loser.id}",
                day = day,
                category = EventCategory.DIPLOMATIC_EVENT,
                targetCountryId = winner.id,
                titleEn = "${winner.name} Wins Reparations vs ${loser.name}",
                titleBn = "${winner.name} ${loser.name}-এর বিরুদ্ধে যুদ্ধে জয়ী",
                descriptionEn = "${loser.name} preserved its capital under a 25-day peace treaty.",
                descriptionBn = "${loser.name} রাজধানী রক্ষা করে ২৫ দিনের শান্তি চুক্তি স্বাক্ষর করেছে।",
                resolved = true
            )
            return TransferOutcome(evt, war?.copy(active = false), true)
        }

        // Update territory ownership in world.territories
        territories[territoryId] = terr.copy(
            ownerCountryId = winner.id,
            isCapital = false
        )

        val winnerTerrs = territories.values.filter { it.ownerCountryId == winner.id }
        val loserTerrs = territories.values.filter { it.ownerCountryId == loser.id }

        // Calculate area, population, GDP, and port transfers
        val popGain = (terr.population * 0.85).toLong().coerceAtLeast(100_000L)
        val gdpGain = terr.gdpContribution * 0.85
        val loot = if (loserTerrs.isEmpty()) (loser.treasury * 0.45).coerceAtLeast(800.0) else 450.0
        val transferredPorts = if (terr.coastal && loser.ports.isNotEmpty() && !winner.coastal) {
            listOf(loser.ports.first().copy(x = terr.centerX, y = terr.centerY))
        } else emptyList()

        val updatedWinner = winner.copy(
            areaKm2 = winner.areaKm2 + terr.areaKm2,
            population = winner.population + popGain,
            gdp = winner.gdp + gdpGain,
            treasury = winner.treasury + loot,
            resources = ResourceStock(
                food = (winner.resources.food + terr.resources.food * 0.4).coerceAtMost(999.0),
                iron = (winner.resources.iron + terr.resources.iron * 0.4).coerceAtMost(999.0),
                energy = (winner.resources.energy + terr.resources.energy * 0.4).coerceAtMost(999.0),
                rareMinerals = (winner.resources.rareMinerals + terr.resources.rareMinerals * 0.4).coerceAtMost(999.0)
            ),
            polygons = winnerTerrs.map { MapPolygon(it.id, it.points, winner.id) },
            coastal = winner.coastal || terr.coastal,
            ports = winner.ports + transferredPorts,
            stability = (winner.stability - 1.5).coerceAtLeast(25.0),
            warExhaustion = (winner.warExhaustion - 2.0).coerceAtLeast(0.0),
            recoveryDays = 6
        )
        countries[winner.id] = updatedWinner

        // Record territory capture on War
        val nextWar = war?.let { w ->
            val attSide = w.attackerId == winner.id || w.coalitionAttackerIds.contains(winner.id)
            if (attSide) {
                w.copy(capturedByAttackerIds = (w.capturedByAttackerIds + territoryId).distinct())
            } else {
                w.copy(capturedByDefenderIds = (w.capturedByDefenderIds + territoryId).distinct())
            }
        }

        if (loserTerrs.isEmpty()) {
            // Full annexation: loser has 0 territories left
            countries.remove(loser.id)
            relations.entries.removeAll { it.value.involves(loser.id) }
            tradeRoutes.removeAll { it.fromCountryId == loser.id || it.toCountryId == loser.id }
            upgrades.removeAll { it.countryId == loser.id }
            val updatedAlliances = alliances.mapNotNull { all ->
                val members = all.memberIds.filter { it != loser.id }
                if (members.size >= 2) all.copy(memberIds = members, leaderId = if (all.leaderId == loser.id) members.first() else all.leaderId)
                else null
            }
            alliances.clear()
            alliances.addAll(updatedAlliances)
            recomputeAllNeighborsFromTerritories(countries, territories)

            val evt = WorldEvent(
                id = "evt_annex_${day}_${terr.id}",
                day = day,
                category = EventCategory.DIPLOMATIC_EVENT,
                targetCountryId = winner.id,
                titleEn = "${winner.name} Conquered ${loser.name}!",
                titleBn = "${winner.name} সম্পূর্ণ ${loser.name} দখল করেছে!",
                descriptionEn = "${winner.name} captured ${terr.name}, completing the conquest of ${loser.name}.",
                descriptionBn = "${winner.name} ${terr.name} দখলের মাধ্যমে ${loser.name} সম্পূর্ণ সাম্রাজ্যভুক্ত করেছে।",
                resolved = true
            )
            return TransferOutcome(evt, nextWar?.copy(active = false), true)
        } else {
            // Loser continues with remaining territories
            if (terr.isCapital) {
                val newCap = loserTerrs.first()
                territories[newCap.id] = newCap.copy(isCapital = true)
            }
            val newLoserCap = territories.values.firstOrNull { it.ownerCountryId == loser.id && it.isCapital } ?: loserTerrs.first()
            val loserStillCoastal = loserTerrs.any { it.coastal }
            val loserPorts = if (transferredPorts.isNotEmpty()) loser.ports.drop(1) else loser.ports

            countries[loser.id] = loser.copy(
                areaKm2 = max(10_000.0, loser.areaKm2 - terr.areaKm2),
                population = max(300_000L, loser.population - terr.population),
                gdp = max(90.0, loser.gdp - gdpGain),
                treasury = max(150.0, loser.treasury - 250.0),
                labelX = newLoserCap.centerX,
                labelY = newLoserCap.centerY,
                polygons = loserTerrs.map { MapPolygon(it.id, it.points, loser.id) },
                coastal = loserStillCoastal,
                ports = if (loserStillCoastal) loserPorts else emptyList(),
                stability = (loser.stability - 4.0).coerceAtLeast(12.0),
                recoveryDays = 10
            )
            recomputeAllNeighborsFromTerritories(countries, territories)

            val evt = WorldEvent(
                id = "evt_cap_${day}_${terr.id}",
                day = day,
                category = EventCategory.DIPLOMATIC_EVENT,
                targetCountryId = winner.id,
                titleEn = "${winner.name} Captured ${terr.name}",
                titleBn = "${winner.name} ${terr.name} দখল করেছে",
                descriptionEn = "${winner.name} annexed ${terr.name} (${terr.areaKm2.toInt()} km²) from ${loser.name}.",
                descriptionBn = "${winner.name} ${loser.name}-এর কাছ থেকে ${terr.name} দখল করেছে।",
                resolved = true
            )
            return TransferOutcome(evt, nextWar, false)
        }
    }

    fun recomputeAllNeighborsFromTerritories(
        countries: MutableMap<String, Country>,
        territories: Map<String, Territory>
    ) {
        if (territories.isEmpty()) return
        val byOwner = territories.values.groupBy { it.ownerCountryId }
        for ((cId, country) in countries.toMap()) {
            val owned = byOwner[cId].orEmpty()
            val neighbors = owned.asSequence()
                .flatMap { it.adjacentTerritoryIds.asSequence() }
                .mapNotNull { adjId -> territories[adjId]?.ownerCountryId }
                .filter { it != cId && countries.containsKey(it) }
                .distinct()
                .sorted()
                .toList()
            countries[cId] = country.copy(neighborIds = neighbors)
        }
    }

    fun setPeaceRelation(
        relations: MutableMap<String, DiplomaticRelation>,
        a: String,
        b: String,
        untilDay: Int
    ) {
        val (cA, cB) = if (a <= b) a to b else b to a
        val key = "${cA}__${cB}"
        val existing = relations[key]
        relations[key] = DiplomaticRelation(
            countryA = cA,
            countryB = cB,
            score = ((existing?.score ?: -40) + 25).coerceIn(-60, 20),
            status = RelationStatus.NEUTRAL,
            alliance = false,
            tradeAgreement = existing?.tradeAgreement ?: false,
            nonAggressionPact = true,
            militaryAccess = false,
            peaceTreatyUntilDay = untilDay
        )
    }

    private data class AiCycleResult(
        val alliances: List<Alliance>,
        val tradeRoutes: List<TradeRoute>,
        val wars: List<War>,
        val upgrades: List<UpgradeProject>
    )

    private fun runAiCycle(
        nextDay: Int,
        playerId: String,
        countries: MutableMap<String, Country>,
        territories: MutableMap<String, Territory>,
        relations: MutableMap<String, DiplomaticRelation>,
        alliances: MutableList<Alliance>,
        tradeRoutes: MutableList<TradeRoute>,
        wars: MutableList<War>,
        upgrades: MutableList<UpgradeProject>,
        events: MutableList<WorldEvent>,
        random: Random
    ): AiCycleResult {
        val aiCountries = countries.values.filter { it.id != playerId }.shuffled(random).take(6)
        for (ai in aiCountries) {
            // Check if AI lost territory recently -> shift to defense/counter-mobilization & hostility
            val lostProvinces = territories.values.filter { it.originalCountryId == ai.id && it.ownerCountryId != ai.id }
            if (lostProvinces.isNotEmpty()) {
                for (lost in lostProvinces) {
                    val occupierId = lost.ownerCountryId
                    val (cA, cB) = if (ai.id <= occupierId) ai.id to occupierId else occupierId to ai.id
                    val key = "${cA}__${cB}"
                    val curRel = relations[key] ?: DiplomaticRelation(cA, cB, 0, RelationStatus.NEUTRAL)
                    if (curRel.status != RelationStatus.AT_WAR && curRel.status != RelationStatus.ENEMY) {
                        relations[key] = curRel.copy(status = RelationStatus.ENEMY, score = minOf(curRel.score, -60))
                    }
                    if (!lost.claimCountryIds.contains(ai.id)) {
                        territories[lost.id] = lost.copy(claimCountryIds = lost.claimCountryIds + ai.id)
                    }
                }
            }

            // 1. AI Upgrade if rich enough and no active project
            val hasProj = upgrades.any { it.countryId == ai.id }
            if (!hasProj && ai.treasury > 3400.0) {
                val cat = when {
                    ai.coastal && ai.ports.isEmpty() -> UpgradeCategory.PORTS
                    ai.stability < 55.0 -> UpgradeCategory.HEALTHCARE
                    ai.militaryPower < 480.0 || lostProvinces.isNotEmpty() -> UpgradeCategory.MILITARY
                    else -> listOf(UpgradeCategory.ECONOMY, UpgradeCategory.TECHNOLOGY, UpgradeCategory.INFRASTRUCTURE, UpgradeCategory.INDUSTRY).random(random)
                }
                val cost = cat.baseCost
                if (ai.treasury >= cost) {
                    countries[ai.id] = ai.copy(treasury = ai.treasury - cost)
                    upgrades.add(UpgradeProject("upg_${nextDay}_${ai.id}", ai.id, cat, cost, cat.baseDurationDays, cat.baseDurationDays))
                }
            }

            // 2. AI Military recruitment (especially during war or lost territory)
            val refreshedAi = countries[ai.id] ?: continue
            val atWar = wars.any { it.active && (it.attackerId == ai.id || it.defenderId == ai.id) }
            if (refreshedAi.treasury > 3200.0 && (atWar || lostProvinces.isNotEmpty() || random.nextDouble() < 0.45)) {
                countries[ai.id] = refreshedAi.copy(
                    treasury = refreshedAi.treasury - 1100.0,
                    army = refreshedAi.army + 20,
                    navy = if (refreshedAi.hasOperationalPort) refreshedAi.navy + 8 else refreshedAi.navy,
                    airForce = refreshedAi.airForce + 6,
                    defence = refreshedAi.defence + (if (atWar) 10 else 4)
                )
            }

            // 3. AI Trade, Alliance, or War with candidate
            val candidate = countries.values.filter { it.id != ai.id }.randomOrNull(random) ?: continue
            val (cA, cB) = if (ai.id <= candidate.id) ai.id to candidate.id else candidate.id to ai.id
            val key = "${cA}__${cB}"
            val rel = relations[key] ?: DiplomaticRelation(cA, cB, 0, RelationStatus.NEUTRAL)

            if (rel.status != RelationStatus.AT_WAR && rel.score >= 55 && !rel.alliance && random.nextDouble() < 0.20) {
                relations[key] = rel.copy(alliance = true, status = RelationStatus.ALLY, nonAggressionPact = true, militaryAccess = true)
                alliances.add(
                    Alliance(
                        id = "all_${nextDay}_${ai.id}_${candidate.id}",
                        name = "${ai.name}–${candidate.name} Accord",
                        memberIds = listOf(ai.id, candidate.id),
                        leaderId = ai.id,
                        formedDay = nextDay
                    )
                )
            } else if (rel.status != RelationStatus.AT_WAR && rel.score >= 25 && !rel.tradeAgreement && tradeRoutes.size < 36) {
                val maritime = !(ai.neighborIds.contains(candidate.id))
                val canTrade = !maritime || (ai.hasOperationalPort && candidate.hasOperationalPort)
                if (canTrade) {
                    relations[key] = rel.copy(tradeAgreement = true, score = (rel.score + 10).coerceAtMost(100), status = RelationStatus.FRIEND)
                    tradeRoutes.add(TradeRoute("tr_${nextDay}_${ai.id}_${candidate.id}", ai.id, candidate.id, "Strategic Trade", 90.0 + random.nextInt(70), maritime))
                }
            } else if (rel.score <= -45 && wars.count { it.active } < 3 && candidate.id != playerId && random.nextDouble() < 0.16) {
                val tempWorld = WorldState(
                    tickDay = nextDay,
                    playerCountryId = playerId,
                    countries = countries,
                    territories = territories,
                    relations = relations
                )
                val check = ReachabilityGraph.checkAttackEligibility(tempWorld, ai.id, candidate.id)
                if (check.allowed && ai.militaryPower > candidate.militaryPower * 0.95) {
                    relations[key] = rel.copy(status = RelationStatus.AT_WAR, score = -95, alliance = false, tradeAgreement = false)
                    wars.add(War("war_${nextDay}_${ai.id}_${candidate.id}", ai.id, candidate.id, nextDay, overseas = check.isOverseas))
                    events.add(
                        WorldEvent(
                            id = "evt_aiwar_${nextDay}_${ai.id}",
                            day = nextDay,
                            category = EventCategory.DIPLOMATIC_EVENT,
                            targetCountryId = ai.id,
                            titleEn = "War Declared: ${ai.name} vs ${candidate.name}",
                            titleBn = "যুদ্ধ ঘোষণা: ${ai.name} বনাম ${candidate.name}",
                            descriptionEn = "${ai.name} launched a ${if (check.isOverseas) "maritime" else "border"} campaign against ${candidate.name}.",
                            descriptionBn = "${ai.name} এবং ${candidate.name}-এর মধ্যে যুদ্ধ শুরু হয়েছে।",
                            resolved = true
                        )
                    )
                }
            }
        }
        return AiCycleResult(alliances, tradeRoutes, wars, upgrades)
    }

    private fun generateDynamicEvent(
        day: Int,
        playerId: String,
        countries: Map<String, Country>,
        random: Random
    ): WorldEvent? {
        val player = countries[playerId] ?: return null
        return when (random.nextInt(6)) {
            0 -> WorldEvent(
                id = "evt_${day}_tech",
                day = day,
                category = EventCategory.TECH_DISCOVERY,
                targetCountryId = playerId,
                titleEn = "Industrial Research Breakthrough",
                titleBn = "শিল্প গবেষণায় যুগান্তকারী সাফল্য",
                descriptionEn = "Engineers in ${player.name} unlocked cleaner turbines, offering an opportunity to expand GDP or fund public welfare.",
                descriptionBn = "${player.name}-এর প্রকৌশলীরা নতুন প্রযুক্তি উদ্ভাবন করেছেন।",
                choices = listOf(
                    EventChoice("ch_gdp", "Subsidize Industry (-800 Coins, +5% GDP)", "শিল্পে ভর্তুকি (-৮০০ মুদ্রা, +৫% জিডিপি)", treasuryDelta = -800.0, gdpPercentDelta = 0.05, stabilityDelta = 2.0),
                    EventChoice("ch_tax", "Patent Royalties (+1,400 Coins)", "পেটেন্ট রাজস্ব (+১,৪০০ মুদ্রা)", treasuryDelta = 1400.0, happinessDelta = 2.0)
                )
            )
            1 -> WorldEvent(
                id = "evt_${day}_trade",
                day = day,
                category = EventCategory.TRADE_OPPORTUNITY,
                targetCountryId = playerId,
                titleEn = "Merchant Guild Summit",
                titleBn = "বণিক সংঘ সম্মেলন",
                descriptionEn = "Foreign merchants offer lucrative tariff-free shipping contracts to ${player.name}.",
                descriptionBn = "বিদেশি বণিকরা ${player.name}-কে নতুন বাণিজ্য চুক্তির প্রস্তাব দিয়েছে।",
                choices = listOf(
                    EventChoice("ch_accept", "Sign Maritime Charter (+1,800 Coins, +4 Happiness)", "বাণিজ্য সনদ স্বাক্ষর (+১,৮০০ মুদ্রা, +৪ সুখ)", treasuryDelta = 1800.0, happinessDelta = 4.0, approvalDelta = 3.0),
                    EventChoice("ch_tariff", "Protect Local Guilds (+600 Coins, +5 Stability)", "স্থানীয় শিল্প সুরক্ষা (+৬০০ মুদ্রা, +৫ স্থিতিশীলতা)", treasuryDelta = 600.0, stabilityDelta = 5.0)
                )
            )
            2 -> WorldEvent(
                id = "evt_${day}_econ",
                day = day,
                category = EventCategory.ECONOMIC_CRISIS,
                targetCountryId = playerId,
                titleEn = "Regional Credit Crunch",
                titleBn = "আঞ্চলিক অর্থনৈতিক সংকট",
                descriptionEn = "Market volatility threatens banking liquidity across ${player.continent}.",
                descriptionBn = "${player.continent} অঞ্চলে বাজার অস্থিরতা ব্যাংকিং খাতকে ঝুঁকিতে ফেলেছে।",
                choices = listOf(
                    EventChoice("ch_bailout", "Stabilize Banks (-1,200 Coins, +4 Stability)", "ব্যাংক সহায়তা (-১,২০০ মুদ্রা, +৪ স্থিতিশীলতা)", treasuryDelta = -1200.0, stabilityDelta = 4.0, approvalDelta = 2.0),
                    EventChoice("ch_austerity", "Tighten Spending (-5 Happiness, -4 Stability)", "ব্যয় সংকোচন (-৫ সুখ, -৪ স্থিতিশীলতা)", happinessDelta = -5.0, stabilityDelta = -4.0, approvalDelta = -4.0)
                )
            )
            3 -> WorldEvent(
                id = "evt_${day}_disaster",
                day = day,
                category = EventCategory.NATURAL_DISASTER,
                targetCountryId = playerId,
                titleEn = "Coastal Storm & Harvest Disruption",
                titleBn = "উপকূলীয় ঝড় ও ফসলের ক্ষতি",
                descriptionEn = "Severe storms struck provinces in ${player.name}, requiring emergency relief.",
                descriptionBn = "${player.name}-এর প্রদেশগুলোতে ঝড়ের কারণে জরুরি ত্রাণ প্রয়োজন।",
                choices = listOf(
                    EventChoice("ch_relief", "Dispatch Relief Corps (-1,000 Coins, +6 Approval)", "ত্রাণ বাহিনী প্রেরণ (-১,০০০ মুদ্রা, +৬ সমর্থন)", treasuryDelta = -1000.0, approvalDelta = 6.0, happinessDelta = 4.0),
                    EventChoice("ch_minimal", "Minimal Aid (-7 Happiness, -5 Stability)", "সীমিত সহায়তা (-৭ সুখ, -৫ স্থিতিশীলতা)", happinessDelta = -7.0, stabilityDelta = -5.0)
                )
            )
            4 -> WorldEvent(
                id = "evt_${day}_recession",
                day = day,
                category = EventCategory.GLOBAL_RECESSION,
                targetCountryId = playerId,
                titleEn = "Global Trade Slowdown",
                titleBn = "বৈশ্বিক বাণিজ্য মন্দা",
                descriptionEn = "Global shipping demand has cooled temporarily across Aethelgardia for 18 days.",
                descriptionBn = "আগামী ১৮ দিনের জন্য বিশ্বব্যাপী বাণিজ্য চাহিদা সাময়িকভাবে হ্রাস পেয়েছে।",
                resolved = true
            )
            else -> {
                val ai = countries.values.filter { it.id != playerId }.randomOrNull(random) ?: return null
                WorldEvent(
                    id = "evt_${day}_nat_${ai.id}",
                    day = day,
                    category = EventCategory.NATURAL_DISASTER,
                    targetCountryId = ai.id,
                    titleEn = "Earthquake Reported in ${ai.name}",
                    titleBn = "${ai.name}-এ ভূমিকম্প আঘাত হেনেছে",
                    descriptionEn = "Reconstruction efforts are underway across ${ai.name}.",
                    descriptionBn = "${ai.name}-এ পুনর্গঠন কাজ চলছে।",
                    resolved = true
                )
            }
        }
    }

    fun computeRankings(world: WorldState, category: LeaderboardCategory): List<GlobalRankingEntry> {
        val countries = world.countries.values.toList()
        return when (category) {
            LeaderboardCategory.LARGEST_COUNTRIES -> countries.sortedByDescending { it.areaKm2 }.mapIndexed { i, c ->
                GlobalRankingEntry(i + 1, c.id, c.name, "${world.territoriesOf(c.id).size} territories • ${c.continent}", c.areaKm2, c.colorHex, c.id == world.playerCountryId)
            }
            LeaderboardCategory.STRONGEST_MILITARY -> countries.sortedByDescending { it.militaryPower }.mapIndexed { i, c ->
                GlobalRankingEntry(i + 1, c.id, c.name, "${c.army}/${c.navy}/${c.airForce}", c.militaryPower, c.colorHex, c.id == world.playerCountryId)
            }
            LeaderboardCategory.RICHEST_COUNTRIES -> countries.sortedByDescending { it.treasury }.mapIndexed { i, c ->
                GlobalRankingEntry(i + 1, c.id, c.name, c.coinName, c.treasury, c.colorHex, c.id == world.playerCountryId)
            }
            LeaderboardCategory.HIGHEST_GDP -> countries.sortedByDescending { it.gdp }.mapIndexed { i, c ->
                GlobalRankingEntry(i + 1, c.id, c.name, c.continent, c.gdp, c.colorHex, c.id == world.playerCountryId)
            }
            LeaderboardCategory.LARGEST_POPULATION -> countries.sortedByDescending { it.population }.mapIndexed { i, c ->
                GlobalRankingEntry(i + 1, c.id, c.name, c.continent, c.population.toDouble(), c.colorHex, c.id == world.playerCountryId)
            }
            LeaderboardCategory.MOST_DEVELOPED -> countries.sortedByDescending { it.developmentScore }.mapIndexed { i, c ->
                GlobalRankingEntry(i + 1, c.id, c.name, "Tech ${c.techLevel} • Infra ${c.infrastructure}", c.developmentScore, c.colorHex, c.id == world.playerCountryId)
            }
            LeaderboardCategory.POWERFUL_ALLIANCES -> world.alliances.map { all ->
                val power = all.memberIds.sumOf { world.countries[it]?.overallPowerScore ?: 0.0 }
                val containsPlayer = all.memberIds.contains(world.playerCountryId)
                Triple(all, power, containsPlayer)
            }.sortedByDescending { it.second }.mapIndexed { i, (all, power, isPl) ->
                GlobalRankingEntry(i + 1, all.id, all.name, "${all.memberIds.size} members", power, 0xFF2563EB, isPl)
            }
            LeaderboardCategory.OVERALL_GLOBAL_POWER -> countries.sortedByDescending { it.overallPowerScore }.mapIndexed { i, c ->
                GlobalRankingEntry(i + 1, c.id, c.name, c.governmentType.name, c.overallPowerScore, c.colorHex, c.id == world.playerCountryId)
            }
        }
    }
}
