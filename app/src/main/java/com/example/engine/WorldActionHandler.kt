package com.example.engine

import com.example.model.*
import kotlin.math.max

data class ActionResult(
    val world: WorldState,
    val messageEn: String,
    val messageBn: String,
    val success: Boolean = true
)

object WorldActionHandler {

    fun setTaxRate(world: WorldState, newRate: Double): WorldState {
        val player = world.playerCountry ?: return world
        val clamped = newRate.coerceIn(5.0, 45.0)
        return updateCountry(world, player.id) { it.copy(taxRate = clamped) }
    }

    fun updateBudget(world: WorldState, budget: BudgetAllocation): WorldState {
        val player = world.playerCountry ?: return world
        return updateCountry(world, player.id) { it.copy(budget = budget) }
    }

    fun borrowCoins(world: WorldState): ActionResult {
        val player = world.playerCountry ?: return ActionResult(world, "No country.", "কোনো দেশ নেই।", false)
        val updated = updateCountry(world, player.id) {
            it.copy(
                treasury = it.treasury + 2000.0,
                debt = it.debt + 2000.0,
                inflationRate = (it.inflationRate + 0.35).coerceAtMost(18.0)
            )
        }
        return ActionResult(updated, "Issued 2,000 coins in sovereign bonds.", "২,০০০ মুদ্রার সরকারি বন্ড ইস্যু করা হয়েছে।")
    }

    fun repayDebt(world: WorldState): ActionResult {
        val player = world.playerCountry ?: return ActionResult(world, "No country.", "কোনো দেশ নেই।", false)
        val pay = minOf(1500.0, player.debt)
        if (pay <= 0.0) return ActionResult(world, "No debt to repay.", "পরিশোধের জন্য কোনো ঋণ নেই।", false)
        if (player.treasury < pay) return ActionResult(world, "Insufficient treasury.", "কোষাগারে পর্যাপ্ত অর্থ নেই।", false)
        val updated = updateCountry(world, player.id) {
            it.copy(
                treasury = it.treasury - pay,
                debt = max(0.0, it.debt - pay),
                inflationRate = (it.inflationRate - 0.25).coerceAtLeast(0.6)
            )
        }
        return ActionResult(updated, "Repaid ${pay.toInt()} debt.", "${pay.toInt()} ঋণ পরিশোধ করা হয়েছে।")
    }

    fun recruitBranch(world: WorldState, branch: String): ActionResult {
        val player = world.playerCountry ?: return ActionResult(world, "No country.", "কোনো দেশ নেই।", false)
        val cost = when (branch) {
            "ARMY" -> 900.0
            "NAVY" -> 1250.0
            "AIR" -> 1500.0
            else -> 850.0
        }
        if (branch == "NAVY" && !player.hasOperationalPort) {
            return ActionResult(
                world,
                "Cannot commission Navy without an operational coastal Port.",
                "সক্রিয় সমুদ্রবন্দর ছাড়া নৌবাহিনী গঠন করা যাবে না।",
                false
            )
        }
        if (player.treasury < cost) {
            return ActionResult(world, "Need ${cost.toInt()} coins.", "${cost.toInt()} মুদ্রা প্রয়োজন।", false)
        }
        val updated = updateCountry(world, player.id) { c ->
            when (branch) {
                "ARMY" -> c.copy(treasury = c.treasury - cost, army = c.army + 25)
                "NAVY" -> c.copy(treasury = c.treasury - cost, navy = c.navy + 20)
                "AIR" -> c.copy(treasury = c.treasury - cost, airForce = c.airForce + 15)
                else -> c.copy(treasury = c.treasury - cost, defence = c.defence + 25)
            }
        }
        return ActionResult(updated, "Military unit commissioned.", "সামরিক ইউনিট সংযুক্ত হয়েছে।")
    }

    fun buildPort(world: WorldState, portName: String): ActionResult {
        val player = world.playerCountry ?: return ActionResult(world, "No country.", "কোনো দেশ নেই।", false)
        if (!player.coastal) {
            return ActionResult(world, "Landlocked countries cannot build maritime ports.", "স্থলবেষ্টিত দেশ সমুদ্রবন্দর নির্মাণ করতে পারে না।", false)
        }
        val cost = 2200.0
        if (player.treasury < cost) {
            return ActionResult(world, "Need 2,200 coins to build a Port.", "বন্দর নির্মাণে ২,২০০ মুদ্রা প্রয়োজন।", false)
        }
        val newPort = Port(
            id = "port_${player.id}_${player.ports.size + 1}_${world.tickDay}",
            name = portName.ifBlank { "${player.name} Port ${player.ports.size + 1}" },
            level = 1,
            capacity = 150,
            x = (player.labelX + (player.ports.size * 0.015)).coerceIn(0.05, 0.95),
            y = (player.labelY + 0.02).coerceIn(0.05, 0.95)
        )
        val updated = updateCountry(world, player.id) {
            it.copy(treasury = it.treasury - cost, ports = it.ports + newPort)
        }
        return ActionResult(updated, "Constructed ${newPort.name}.", "${newPort.name} নির্মিত হয়েছে।")
    }

    fun upgradePort(world: WorldState, portId: String): ActionResult {
        val player = world.playerCountry ?: return ActionResult(world, "No country.", "কোনো দেশ নেই।", false)
        val port = player.ports.firstOrNull { it.id == portId } ?: return ActionResult(world, "Port not found.", "বন্দর পাওয়া যায়নি।", false)
        val cost = 1500.0 * port.level
        if (player.treasury < cost) {
            return ActionResult(world, "Need ${cost.toInt()} coins.", "${cost.toInt()} মুদ্রা প্রয়োজন।", false)
        }
        val updated = updateCountry(world, player.id) { c ->
            c.copy(
                treasury = c.treasury - cost,
                ports = c.ports.map { p -> if (p.id == portId) p.copy(level = p.level + 1, capacity = p.capacity + 90) else p }
            )
        }
        return ActionResult(updated, "Upgraded ${port.name} to Lv ${port.level + 1}.", "${port.name} উন্নীত হয়েছে।")
    }

    fun establishTradeRoute(world: WorldState, partnerId: String): ActionResult {
        val player = world.playerCountry ?: return ActionResult(world, "No country.", "কোনো দেশ নেই।", false)
        val partner = world.countries[partnerId] ?: return ActionResult(world, "Partner not found.", "দেশ পাওয়া যায়নি।", false)
        val rel = world.getRelation(player.id, partnerId)
        if (rel.status == RelationStatus.AT_WAR) {
            return ActionResult(world, "Cannot trade during war.", "যুদ্ধের সময় বাণিজ্য সম্ভব নয়।", false)
        }
        val isLandNeighbor = ReachabilityGraph.sharesLandBorder(world, player.id, partnerId)
        if (!isLandNeighbor && (!ReachabilityGraph.hasMaritimeAccess(world, player) || !ReachabilityGraph.hasMaritimeAccess(world, partner))) {
            return ActionResult(
                world,
                "Overseas trade requires operational Ports for both countries.",
                "আন্তর্জাতিক সমুদ্র বাণিজ্যের জন্য উভয় দেশের বন্দর প্রয়োজন।",
                false
            )
        }
        val alreadyExists = world.tradeRoutes.any {
            (it.fromCountryId == player.id && it.toCountryId == partnerId) ||
                (it.fromCountryId == partnerId && it.toCountryId == player.id)
        }
        if (alreadyExists) {
            return ActionResult(world, "Trade route already active.", "বাণিজ্য রুট ইতিমধ্যেই সক্রিয়।", false)
        }
        val cost = 750.0
        if (player.treasury < cost) {
            return ActionResult(world, "Need 750 coins to establish route.", "৭৫০ মুদ্রা প্রয়োজন।", false)
        }
        val route = TradeRoute(
            id = "tr_${world.tickDay}_${player.id}_$partnerId",
            fromCountryId = player.id,
            toCountryId = partnerId,
            resourceType = if (isLandNeighbor) "Land Freight" else "Maritime Cargo",
            dailyValue = if (isLandNeighbor) 115.0 else 155.0,
            maritime = !isLandNeighbor
        )
        val key = world.relationKey(player.id, partnerId)
        val newRel = rel.copy(
            tradeAgreement = true,
            score = (rel.score + 12).coerceAtMost(100),
            status = if (rel.score + 12 >= 40 && !rel.alliance) RelationStatus.FRIEND else rel.status
        )
        val updated = updateCountry(world, player.id) { it.copy(treasury = it.treasury - cost) }
            .copy(
                tradeRoutes = world.tradeRoutes + route,
                relations = world.relations + (key to newRel)
            )
        return ActionResult(updated, "Opened trade route with ${partner.name}.", "${partner.name}-এর সাথে বাণিজ্য রুট চালু হয়েছে।")
    }

    fun startUpgrade(world: WorldState, category: UpgradeCategory): ActionResult {
        val player = world.playerCountry ?: return ActionResult(world, "No country.", "কোনো দেশ নেই।", false)
        if (category == UpgradeCategory.PORTS && !player.coastal) {
            return ActionResult(world, "Landlocked nations cannot upgrade coastal ports.", "স্থলবেষ্টিত দেশে বন্দর উন্নয়ন সম্ভব নয়।", false)
        }
        if (world.upgradeQueue.any { it.countryId == player.id && it.category == category }) {
            return ActionResult(world, "Project already in progress.", "এই প্রকল্পটি ইতিমধ্যেই চলমান।", false)
        }
        val cost = category.baseCost
        if (player.treasury < cost) {
            return ActionResult(world, "Need ${cost.toInt()} coins.", "${cost.toInt()} মুদ্রা প্রয়োজন।", false)
        }
        val proj = UpgradeProject(
            id = "upg_${world.tickDay}_${player.id}_${category.name}",
            countryId = player.id,
            category = category,
            cost = cost,
            totalDays = category.baseDurationDays,
            remainingDays = category.baseDurationDays
        )
        val updated = updateCountry(world, player.id) { it.copy(treasury = it.treasury - cost) }
            .copy(upgradeQueue = world.upgradeQueue + proj)
        return ActionResult(updated, "Started ${category.name.lowercase()} project.", "উন্নয়ন প্রকল্প শুরু হয়েছে।")
    }

    fun switchPlayerCountry(world: WorldState, newCountryId: String): ActionResult {
        val target = world.countries[newCountryId]
            ?: return ActionResult(world, "Country not found.", "দেশ পাওয়া যায়নি।", false)
        val updatedCountries = world.countries.mapValues { (id, c) ->
            c.copy(playerControlled = id == newCountryId)
        }
        val updated = world.copy(
            playerCountryId = newCountryId,
            campaignStarted = true,
            countries = updatedCountries
        )
        return ActionResult(
            updated,
            "Now commanding ${target.name}!",
            "এখন আপনি ${target.name} পরিচালনা করছেন!"
        )
    }

    fun declareWar(world: WorldState, targetId: String): ActionResult {
        val player = world.playerCountry ?: return ActionResult(world, "No country.", "কোনো দেশ নেই।", false)
        val target = world.countries[targetId] ?: return ActionResult(world, "Target not found.", "দেশ পাওয়া যায়নি।", false)
        val eligibility = ReachabilityGraph.checkAttackEligibility(world, player.id, targetId)
        if (!eligibility.allowed) {
            return ActionResult(world, eligibility.reasonEn, eligibility.reasonBn, false)
        }

        val updatedRelations = world.relations.toMutableMap()
        val mainKey = world.relationKey(player.id, targetId)
        updatedRelations[mainKey] = world.getRelation(player.id, targetId).copy(
            score = -100,
            status = RelationStatus.AT_WAR,
            alliance = false,
            tradeAgreement = false,
            nonAggressionPact = false,
            militaryAccess = false
        )

        // Defensive alliances: allies of target join defender coalition (unless also allied to player)
        val coalitionDefenders = world.countries.keys.filter { allyId ->
            allyId != player.id && allyId != targetId &&
                world.getRelation(targetId, allyId).alliance &&
                !world.getRelation(player.id, allyId).alliance
        }
        for (defAllyId in coalitionDefenders) {
            val k = world.relationKey(player.id, defAllyId)
            updatedRelations[k] = world.getRelation(player.id, defAllyId).copy(
                score = -75,
                status = RelationStatus.AT_WAR,
                tradeAgreement = false,
                nonAggressionPact = false,
                militaryAccess = false
            )
        }

        // Player allies that have border/maritime reachability join attacker coalition
        val coalitionAttackers = world.countries.keys.filter { allyId ->
            allyId != player.id && allyId != targetId &&
                !coalitionDefenders.contains(allyId) &&
                world.getRelation(player.id, allyId).alliance &&
                !world.getRelation(targetId, allyId).alliance
        }
        for (attAllyId in coalitionAttackers) {
            val k = world.relationKey(attAllyId, targetId)
            updatedRelations[k] = world.getRelation(attAllyId, targetId).copy(
                score = -75,
                status = RelationStatus.AT_WAR,
                tradeAgreement = false,
                nonAggressionPact = false,
                militaryAccess = false
            )
        }

        val war = War(
            id = "war_${world.tickDay}_${player.id}_$targetId",
            attackerId = player.id,
            defenderId = targetId,
            startDay = world.tickDay,
            overseas = eligibility.isOverseas,
            coalitionAttackerIds = coalitionAttackers,
            coalitionDefenderIds = coalitionDefenders
        )

        val coalitionNoteEn = if (coalitionDefenders.isNotEmpty()) {
            " Defensive allies joined ${target.name}: ${coalitionDefenders.mapNotNull { world.countries[it]?.name }.joinToString(", ")}."
        } else ""
        val coalitionNoteBn = if (coalitionDefenders.isNotEmpty()) {
            " ${target.name}-এর মিত্ররা প্রতিরক্ষা জোটে যোগ দিয়েছে।"
        } else ""

        val evt = WorldEvent(
            id = "evt_war_${world.tickDay}_$targetId",
            day = world.tickDay,
            category = EventCategory.DIPLOMATIC_EVENT,
            targetCountryId = player.id,
            titleEn = "War Declared on ${target.name}",
            titleBn = "${target.name}-এর বিরুদ্ধে যুদ্ধ ঘোষণা",
            descriptionEn = "${eligibility.reasonEn}$coalitionNoteEn",
            descriptionBn = "${eligibility.reasonBn}$coalitionNoteBn",
            resolved = true
        )
        val cleanedTrade = world.tradeRoutes.filterNot {
            (it.fromCountryId == player.id && it.toCountryId == targetId) ||
                (it.fromCountryId == targetId && it.toCountryId == player.id)
        }
        val nextSpeed = if (world.speed == SimulationSpeed.PAUSED) SimulationSpeed.X1 else world.speed
        val updated = world.copy(
            speed = nextSpeed,
            relations = updatedRelations,
            wars = world.wars + war,
            tradeRoutes = cleanedTrade,
            events = (world.events + evt).takeLast(50)
        )
        return ActionResult(
            updated,
            "War declared on ${target.name}!$coalitionNoteEn Select an enemy territory to attack.",
            "${target.name}-এর বিরুদ্ধে যুদ্ধ ঘোষিত!$coalitionNoteBn আক্রমণ করতে শত্রুর প্রদেশ নির্বাচন করুন।"
        )
    }

    fun attackTerritory(world: WorldState, territoryId: String): ActionResult {
        val player = world.playerCountry ?: return ActionResult(world, "No country.", "কোনো দেশ নেই।", false)
        val terr = world.territories[territoryId]
            ?: return ActionResult(world, "Territory not found.", "অঞ্চল পাওয়া যায়নি।", false)
        val defenderId = terr.ownerCountryId
        val defender = world.countries[defenderId]
            ?: return ActionResult(world, "Defender country not found.", "প্রতিপক্ষ দেশ পাওয়া যায়নি।", false)

        val eligibility = ReachabilityGraph.checkTerritoryAttackEligibility(world, player.id, territoryId)
        if (!eligibility.allowed) {
            return ActionResult(world, eligibility.reasonEn, eligibility.reasonBn, false)
        }

        val war = world.wars.firstOrNull { w ->
            w.active && (
                (w.attackerId == player.id && (w.defenderId == defenderId || w.coalitionDefenderIds.contains(defenderId))) ||
                    (w.defenderId == player.id && (w.attackerId == defenderId || w.coalitionAttackerIds.contains(defenderId))) ||
                    (w.coalitionAttackerIds.contains(player.id) && (w.defenderId == defenderId || w.coalitionDefenderIds.contains(defenderId))) ||
                    (w.coalitionDefenderIds.contains(player.id) && (w.attackerId == defenderId || w.coalitionAttackerIds.contains(defenderId)))
                )
        } ?: return ActionResult(world, "No active war against ${defender.name}.", "${defender.name}-এর সাথে কোনো সক্রিয় যুদ্ধ নেই।", false)

        val isPlayerAttackerSide = war.attackerId == player.id || war.coalitionAttackerIds.contains(player.id)
        val supplyCost = if (player.treasury >= 320.0) 320.0 else if (player.treasury >= 120.0) 120.0 else 0.0
        val extraExhaustion = if (player.treasury < 320.0) 3.5 else 1.8

        val claimMult = if (terr.claimCountryIds.contains(player.id)) 1.15 else 1.0
        val coalitionPower = if (isPlayerAttackerSide) {
            war.coalitionAttackerIds.sumOf { (world.countries[it]?.militaryPower ?: 0.0) * 0.2 }
        } else {
            war.coalitionDefenderIds.sumOf { (world.countries[it]?.militaryPower ?: 0.0) * 0.2 }
        }
        val playerEffective = (player.militaryPower + coalitionPower) *
            (if (eligibility.isOverseas) 1.0 + (player.navy / 400.0) else 1.0) *
            claimMult *
            (1.0 - player.warExhaustion / 350.0)

        // Provincial garrison resistance scales with defender military & territory fortification
        val defCoalitionPower = if (isPlayerAttackerSide) {
            war.coalitionDefenderIds.sumOf { (world.countries[it]?.militaryPower ?: 0.0) * 0.15 }
        } else {
            war.coalitionAttackerIds.sumOf { (world.countries[it]?.militaryPower ?: 0.0) * 0.15 }
        }
        val defenderGarrisonPower = ((defender.militaryPower * 0.72) + defCoalitionPower + defender.defence * 0.35 + terr.defenseBonus * 10.0) *
            (1.0 - defender.warExhaustion / 350.0)

        val advantage = (playerEffective - defenderGarrisonPower) / max(80.0, playerEffective + defenderGarrisonPower)
        val delta = (14.0 + advantage * 28.0).coerceIn(-10.0, 32.0)

        val currentPlayerScore = if (isPlayerAttackerSide) war.attackerScore else war.defenderScore
        val newPlayerScore = (currentPlayerScore + delta).coerceIn(0.0, 100.0)
        val newAttScore = if (isPlayerAttackerSide) newPlayerScore else (100.0 - newPlayerScore).coerceIn(0.0, 100.0)
        val newDefScore = (100.0 - newAttScore).coerceIn(0.0, 100.0)

        val playerWonProvince = playerEffective >= defenderGarrisonPower * 0.90 || newPlayerScore >= 65.0
        val playerArmyLoss = max(2, (player.army * if (playerWonProvince) 0.024 else 0.045).toInt())
        val enemyArmyLoss = max(3, (defender.army * if (playerWonProvince) 0.065 else 0.028).toInt())

        val worldWithBattle = updateCountry(world, player.id) {
            it.copy(
                treasury = max(0.0, it.treasury - supplyCost),
                army = max(10, it.army - playerArmyLoss),
                warExhaustion = (it.warExhaustion + extraExhaustion).coerceAtMost(100.0)
            )
        }.let { w ->
            updateCountry(w, defender.id) {
                it.copy(
                    army = max(8, it.army - enemyArmyLoss),
                    warExhaustion = (it.warExhaustion + 2.5).coerceAtMost(100.0)
                )
            }
        }.let { w ->
            w.copy(
                wars = w.wars.map { item ->
                    if (item.id == war.id) {
                        item.copy(
                            attackerScore = newAttScore,
                            defenderScore = newDefScore,
                            warCostAttacker = item.warCostAttacker + if (isPlayerAttackerSide) supplyCost else 0.0,
                            warCostDefender = item.warCostDefender + if (!isPlayerAttackerSide) supplyCost else 0.0
                        )
                    } else item
                }
            )
        }

        if (playerWonProvince) {
            val (conqueredWorld, evt) = SimulationEngine.transferTerritory(
                world = worldWithBattle,
                territoryId = territoryId,
                winnerId = player.id,
                warId = war.id
            )
            // Keep war progress solid after capturing a province (unless country was fully annexed)
            val adjustedWars = conqueredWorld.wars.map { item ->
                if (item.id == war.id) {
                    val resetScore = 62.0
                    if (isPlayerAttackerSide) item.copy(attackerScore = resetScore, defenderScore = 100.0 - resetScore)
                    else item.copy(defenderScore = resetScore, attackerScore = 100.0 - resetScore)
                } else item
            }
            val finalWorld = conqueredWorld.copy(wars = adjustedWars)
            return ActionResult(
                finalWorld,
                evt?.titleEn ?: "${player.name} conquered ${terr.name}!",
                evt?.titleBn ?: "${player.name} ${terr.name} দখল করেছে!"
            )
        }

        // If enemy decisively repulses player (< 14 score), enemy can counter-capture a player border province
        if (newPlayerScore <= 14.0) {
            val counterTarget = ReachabilityGraph.eligibleAttackTerritories(worldWithBattle, defender.id, player.id).firstOrNull()
            if (counterTarget != null) {
                val (counterWorld, evt) = SimulationEngine.transferTerritory(
                    world = worldWithBattle,
                    territoryId = counterTarget.id,
                    winnerId = defender.id,
                    warId = war.id
                )
                return ActionResult(
                    counterWorld,
                    evt?.titleEn ?: "${defender.name} counter-attacked and took ${counterTarget.name}!",
                    evt?.titleBn ?: "${defender.name} পাল্টা আক্রমণে ${counterTarget.name} দখল করেছে!",
                    false
                )
            }
        }

        return ActionResult(
            worldWithBattle,
            "Assault on ${terr.name} pressed enemy lines (${newPlayerScore.toInt()}% momentum). Strike again or reinforce army!",
            "${terr.name}-এ আক্রমণ চালানো হয়েছে (অগ্রগতি: ${newPlayerScore.toInt()}%)। পুনরায় আক্রমণ করুন বা সেনা বাড়ান!",
            delta >= 0
        )
    }

    fun launchOffensive(world: WorldState, warId: String): ActionResult {
        val war = world.wars.firstOrNull { it.id == warId && it.active }
            ?: return ActionResult(world, "War not found.", "যুদ্ধ পাওয়া যায়নি।", false)
        val player = world.playerCountry ?: return ActionResult(world, "No country.", "কোনো দেশ নেই।", false)
        val isPlayerAttacker = war.attackerId == player.id || war.coalitionAttackerIds.contains(player.id)
        val enemyId = if (isPlayerAttacker) war.defenderId else war.attackerId
        val nextTarget = ReachabilityGraph.eligibleAttackTerritories(world, player.id, enemyId).firstOrNull()
            ?: return ActionResult(
                world,
                "No eligible border or coastal enemy territory reachable right now. Secure a Port/Navy or coastal border.",
                "এই মুহূর্তে কোনো সীমান্তবর্তী বা উপকূলীয় শত্রু প্রদেশ আক্রমণের নাগালে নেই।",
                false
            )
        return attackTerritory(world, nextTarget.id)
    }

    fun fabricateClaim(world: WorldState, territoryId: String): ActionResult {
        val player = world.playerCountry ?: return ActionResult(world, "No country.", "কোনো দেশ নেই।", false)
        val terr = world.territories[territoryId] ?: return ActionResult(world, "Territory not found.", "অঞ্চল পাওয়া যায়নি।", false)
        if (terr.ownerCountryId == player.id) {
            return ActionResult(world, "You already own this territory.", "এই অঞ্চল ইতিমধ্যেই আপনার।", false)
        }
        if (terr.claimCountryIds.contains(player.id)) {
            return ActionResult(world, "Claim already fabricated (+15% combat bonus).", "দাবি ইতিমধ্যেই প্রতিষ্ঠিত (+১৫% যুদ্ধ বোনাস)।", false)
        }
        val cost = 400.0
        if (player.treasury < cost) {
            return ActionResult(world, "Need 400 coins to fabricate a territorial claim.", "দাবি প্রতিষ্ঠায় ৪০০ মুদ্রা প্রয়োজন।", false)
        }
        val updatedTerr = terr.copy(claimCountryIds = terr.claimCountryIds + player.id)
        val relKey = world.relationKey(player.id, terr.ownerCountryId)
        val curRel = world.getRelation(player.id, terr.ownerCountryId)
        val updatedRel = curRel.copy(score = (curRel.score - 10).coerceIn(-100, 100))
        val updated = updateCountry(world, player.id) { it.copy(treasury = it.treasury - cost) }.copy(
            territories = world.territories + (territoryId to updatedTerr),
            relations = world.relations + (relKey to updatedRel)
        )
        return ActionResult(
            updated,
            "Fabricated claim on ${terr.name} (+15% combat bonus when attacking).",
            "${terr.name}-এর উপর ঐতিহাসিক দাবি প্রতিষ্ঠিত (+১৫% আক্রমণ শক্তি)।"
        )
    }

    fun offerPeace(world: WorldState, warId: String, keepConquered: Boolean = true): ActionResult {
        val war = world.wars.firstOrNull { it.id == warId && it.active }
            ?: return ActionResult(world, "War not found.", "যুদ্ধ পাওয়া যায়নি।", false)
        val player = world.playerCountry ?: return ActionResult(world, "No country.", "কোনো দেশ নেই।", false)
        val isPlayerAttacker = war.attackerId == player.id || war.coalitionAttackerIds.contains(player.id)
        val otherId = if (isPlayerAttacker) war.defenderId else war.attackerId
        val other = world.countries[otherId] ?: return ActionResult(world, "Opponent not found.", "প্রতিপক্ষ পাওয়া যায়নি।", false)

        val playerScore = if (isPlayerAttacker) war.attackerScore else war.defenderScore
        val capturedByPlayer = if (isPlayerAttacker) war.capturedByAttackerIds else war.capturedByDefenderIds

        // AI accepts if player leads, captured provinces, or AI is war-exhausted, OR if player pays reparations
        val aiWilling = playerScore >= 48.0 || capturedByPlayer.isNotEmpty() || other.warExhaustion >= 28.0 || !keepConquered
        val tributeCost = if (playerScore >= 55.0 || capturedByPlayer.isNotEmpty()) 0.0 else 450.0

        if (!aiWilling) {
            return ActionResult(
                world,
                "${other.name} rejected peace — capture a province or raise war score above 48%.",
                "${other.name} শান্তি প্রস্তাব প্রত্যাখ্যান করেছে — প্রদেশ দখল করুন বা যুদ্ধ স্কোর ৪৮% বাড়ান।",
                false
            )
        }
        if (player.treasury < tributeCost) {
            return ActionResult(
                world,
                "Need ${tributeCost.toInt()} coins for peace settlement.",
                "শান্তি চুক্তির জন্য ${tributeCost.toInt()} মুদ্রা প্রয়োজন।",
                false
            )
        }
        return concludePeaceTreaty(world, war, player.id, otherId, tributeCost)
    }

    fun acceptPeaceOffer(world: WorldState, warId: String): ActionResult {
        val war = world.wars.firstOrNull { it.id == warId && it.active }
            ?: return ActionResult(world, "War not found.", "যুদ্ধ পাওয়া যায়নি।", false)
        val player = world.playerCountry ?: return ActionResult(world, "No country.", "কোনো দেশ নেই।", false)
        val otherId = if (war.attackerId == player.id || war.coalitionAttackerIds.contains(player.id)) war.defenderId else war.attackerId
        return concludePeaceTreaty(world, war, player.id, otherId, 0.0)
    }

    fun rejectPeaceOffer(world: WorldState, warId: String): ActionResult {
        val war = world.wars.firstOrNull { it.id == warId && it.active }
            ?: return ActionResult(world, "War not found.", "যুদ্ধ পাওয়া যায়নি।", false)
        val updatedWars = world.wars.map {
            if (it.id == warId) it.copy(pendingPeaceOfferFromId = null, pendingPeaceOfferTermsEn = "", pendingPeaceOfferTermsBn = "") else it
        }
        return ActionResult(
            world.copy(wars = updatedWars),
            "Peace offer rejected — the campaign continues!",
            "শান্তি প্রস্তাব প্রত্যাখ্যাত হয়েছে — যুদ্ধ অব্যাহত রয়েছে!"
        )
    }

    fun proposePeace(world: WorldState, warId: String): ActionResult = offerPeace(world, warId, keepConquered = true)

    private fun concludePeaceTreaty(
        world: WorldState,
        war: War,
        playerId: String,
        otherId: String,
        tributeCost: Double
    ): ActionResult {
        val otherName = world.countries[otherId]?.name ?: otherId
        val updatedRelations = world.relations.toMutableMap()
        val participantIdsA = (listOf(war.attackerId) + war.coalitionAttackerIds).distinct()
        val participantIdsB = (listOf(war.defenderId) + war.coalitionDefenderIds).distinct()
        for (a in participantIdsA) {
            for (b in participantIdsB) {
                if (world.countries.containsKey(a) && world.countries.containsKey(b)) {
                    SimulationEngine.setPeaceRelation(updatedRelations, a, b, world.tickDay + 25)
                }
            }
        }

        val evt = WorldEvent(
            id = "evt_peace_${world.tickDay}_${war.id}",
            day = world.tickDay,
            category = EventCategory.DIPLOMATIC_EVENT,
            targetCountryId = playerId,
            titleEn = "Peace Treaty Signed with $otherName",
            titleBn = "$otherName-এর সাথে শান্তি চুক্তি স্বাক্ষরিত",
            descriptionEn = "A 25-day peace treaty ended hostilities; all conquered territories remain under their new owners.",
            descriptionBn = "২৫ দিনের শান্তি চুক্তির মাধ্যমে যুদ্ধ শেষ হয়েছে এবং দখলকৃত অঞ্চল স্থায়ী হয়েছে।",
            resolved = true
        )

        val updated = updateCountry(world, playerId) {
            it.copy(treasury = max(0.0, it.treasury - tributeCost), warExhaustion = 0.0, recoveryDays = 10)
        }.let { w ->
            updateCountry(w, otherId) { it.copy(treasury = it.treasury + tributeCost, warExhaustion = 0.0, recoveryDays = 10) }
        }.copy(
            wars = world.wars.filterNot { it.id == war.id },
            relations = updatedRelations,
            events = (world.events + evt).takeLast(50)
        )
        return ActionResult(
            updated,
            "Signed 25-day Peace Treaty with $otherName!",
            "$otherName-এর সাথে ২৫ দিনের শান্তি চুক্তি স্বাক্ষরিত হয়েছে!"
        )
    }

    fun cancelPactOrAlliance(world: WorldState, targetId: String): ActionResult {
        val player = world.playerCountry ?: return ActionResult(world, "No country.", "কোনো দেশ নেই।", false)
        val target = world.countries[targetId] ?: return ActionResult(world, "Country not found.", "দেশ পাওয়া যায়নি।", false)
        val key = world.relationKey(player.id, targetId)
        val rel = world.getRelation(player.id, targetId)
        if (!rel.alliance && !rel.nonAggressionPact) {
            return ActionResult(world, "No active pact or alliance.", "কোনো সক্রিয় চুক্তি বা জোট নেই।", false)
        }
        val newRel = rel.copy(
            alliance = false,
            nonAggressionPact = false,
            militaryAccess = false,
            score = (rel.score - 25).coerceIn(-100, 100),
            status = RelationStatus.RIVAL
        )
        val updatedAlliances = world.alliances.mapNotNull { all ->
            if (all.memberIds.contains(player.id) && all.memberIds.contains(targetId)) {
                val remaining = all.memberIds.filter { it != targetId }
                if (remaining.size >= 2) all.copy(memberIds = remaining) else null
            } else all
        }
        return ActionResult(
            world.copy(relations = world.relations + (key to newRel), alliances = updatedAlliances),
            "Cancelled pact with ${target.name}. War is now possible.",
            "${target.name}-এর সাথে চুক্তি বাতিল হয়েছে। এখন যুদ্ধ ঘোষণা করা যাবে।"
        )
    }

    fun sendDiplomaticAction(world: WorldState, targetId: String, actionType: String): ActionResult {
        val player = world.playerCountry ?: return ActionResult(world, "No country.", "কোনো দেশ নেই।", false)
        val target = world.countries[targetId] ?: return ActionResult(world, "Country not found.", "দেশ পাওয়া যায়নি।", false)
        val key = world.relationKey(player.id, targetId)
        val rel = world.getRelation(player.id, targetId)
        if (rel.status == RelationStatus.AT_WAR) {
            return ActionResult(world, "Negotiate peace before diplomacy.", "কূটনীতির আগে শান্তি চুক্তি করুন।", false)
        }
        return when (actionType) {
            "ENVOY" -> {
                if (player.treasury < 500.0) return ActionResult(world, "Need 500 coins.", "৫০০ মুদ্রা প্রয়োজন।", false)
                val newScore = (rel.score + 18).coerceAtMost(100)
                val newStatus = if (rel.alliance) RelationStatus.ALLY else if (newScore >= 35) RelationStatus.FRIEND else if (newScore <= -35) RelationStatus.RIVAL else RelationStatus.NEUTRAL
                val updated = updateCountry(world, player.id) { it.copy(treasury = it.treasury - 500.0) }
                    .copy(relations = world.relations + (key to rel.copy(score = newScore, status = newStatus)))
                ActionResult(updated, "Relations improved with ${target.name}.", "${target.name}-এর সাথে সম্পর্ক উন্নত হয়েছে।")
            }
            "NAP" -> {
                val newRel = rel.copy(nonAggressionPact = true, score = (rel.score + 8).coerceAtMost(100))
                ActionResult(world.copy(relations = world.relations + (key to newRel)), "Signed Non-Aggression Pact.", "অনাক্রমণ চুক্তি স্বাক্ষরিত হয়েছে।")
            }
            "ACCESS" -> {
                if (rel.score < 15 && !rel.alliance) {
                    return ActionResult(world, "Improve relations above +15 first.", "প্রথমে সম্পর্ক +১৫ এর উপরে আনুন।", false)
                }
                val newRel = rel.copy(militaryAccess = true)
                ActionResult(world.copy(relations = world.relations + (key to newRel)), "Military Access granted with ${target.name}.", "${target.name}-এর সাথে সামরিক প্রবেশাধিকার চুক্তি সম্পন্ন।")
            }
            "ALLIANCE" -> {
                if (rel.score < 45) {
                    return ActionResult(world, "Need +45 relations to form an Alliance.", "জোট গঠনের জন্য সম্পর্ক +৪৫ প্রয়োজন।", false)
                }
                val newRel = rel.copy(alliance = true, status = RelationStatus.ALLY, nonAggressionPact = true, militaryAccess = true)
                val updatedAlliances = world.alliances.toMutableList()
                val playerAllianceIdx = updatedAlliances.indexOfFirst { it.memberIds.contains(player.id) }
                if (playerAllianceIdx >= 0) {
                    val existingAll = updatedAlliances[playerAllianceIdx]
                    if (!existingAll.memberIds.contains(targetId)) {
                        updatedAlliances[playerAllianceIdx] = existingAll.copy(memberIds = existingAll.memberIds + targetId)
                    }
                } else {
                    updatedAlliances.add(
                        Alliance(
                            id = "all_${world.tickDay}_${player.id}",
                            name = "${player.name} Pact",
                            memberIds = listOf(player.id, targetId),
                            leaderId = player.id,
                            formedDay = world.tickDay
                        )
                    )
                }
                ActionResult(
                    world.copy(relations = world.relations + (key to newRel), alliances = updatedAlliances),
                    "Alliance formed with ${target.name}!",
                    "${target.name}-এর সাথে জোট গঠিত হয়েছে!"
                )
            }
            else -> ActionResult(world, "Unknown action.", "অজানা কূটনৈতিক পদক্ষেপ।", false)
        }
    }

    fun enactGovAction(world: WorldState, action: String): ActionResult {
        val player = world.playerCountry ?: return ActionResult(world, "No country.", "কোনো দেশ নেই।", false)
        return when (action) {
            "REFORM" -> {
                if (player.treasury < 1200.0) return ActionResult(world, "Need 1,200 coins.", "১,২০০ মুদ্রা প্রয়োজন।", false)
                val updated = updateCountry(world, player.id) {
                    it.copy(
                        treasury = it.treasury - 1200.0,
                        stability = (it.stability + 12.0).coerceAtMost(99.0),
                        approval = (it.approval + 10.0).coerceAtMost(98.0),
                        happiness = (it.happiness + 8.0).coerceAtMost(99.0)
                    )
                }
                ActionResult(updated, "Enacted civic reforms.", "জনকল্যাণমূলক সংস্কার কার্যকর হয়েছে।")
            }
            "ANTICORRUPTION" -> {
                if (player.treasury < 1000.0) return ActionResult(world, "Need 1,000 coins.", "১,০০০ মুদ্রা প্রয়োজন।", false)
                val updated = updateCountry(world, player.id) {
                    it.copy(
                        treasury = it.treasury - 1000.0,
                        corruption = (it.corruption - 6.0).coerceAtLeast(2.0),
                        stability = (it.stability + 6.0).coerceAtMost(99.0)
                    )
                }
                ActionResult(updated, "Anti-corruption taskforce deployed.", "দুর্নীতি দমন অভিযান শুরু হয়েছে।")
            }
            else -> {
                if (player.treasury < 900.0) return ActionResult(world, "Need 900 coins.", "৯০০ মুদ্রা প্রয়োজন।", false)
                val updated = updateCountry(world, player.id) {
                    it.copy(
                        treasury = it.treasury - 900.0,
                        happiness = (it.happiness + 12.0).coerceAtMost(99.0),
                        approval = (it.approval + 8.0).coerceAtMost(98.0)
                    )
                }
                ActionResult(updated, "Public relief & festival funded.", "নাগরিক সহায়তা প্রদান করা হয়েছে।")
            }
        }
    }

    fun changeGovernmentType(world: WorldState, gov: GovernmentType): ActionResult {
        val player = world.playerCountry ?: return ActionResult(world, "No country.", "কোনো দেশ নেই।", false)
        if (player.governmentType == gov) return ActionResult(world, "Already using this government.", "ইতিমধ্যেই এই সরকার ব্যবস্থা চালু।", false)
        if (player.treasury < 1500.0) return ActionResult(world, "Need 1,500 coins for transition.", "সরকার পরিবর্তনে ১,৫০০ মুদ্রা প্রয়োজন।", false)
        val updated = updateCountry(world, player.id) {
            it.copy(
                treasury = it.treasury - 1500.0,
                governmentType = gov,
                stability = (it.stability - 6.0).coerceAtLeast(25.0)
            )
        }
        return ActionResult(updated, "Transitioned government to ${gov.name}.", "সরকার ব্যবস্থা পরিবর্তিত হয়েছে।")
    }

    fun resolveEventChoice(world: WorldState, eventId: String, choiceId: String): WorldState {
        val event = world.events.firstOrNull { it.id == eventId && !it.resolved } ?: return world
        val choice = event.choices.firstOrNull { it.id == choiceId } ?: return world
        val updated = updateCountry(world, event.targetCountryId) { c ->
            c.copy(
                treasury = max(0.0, c.treasury + choice.treasuryDelta),
                stability = (c.stability + choice.stabilityDelta).coerceIn(5.0, 99.0),
                happiness = (c.happiness + choice.happinessDelta).coerceIn(5.0, 99.0),
                corruption = (c.corruption + choice.corruptionDelta).coerceIn(2.0, 65.0),
                approval = (c.approval + choice.approvalDelta).coerceIn(5.0, 98.0),
                gdp = max(100.0, c.gdp * (1.0 + choice.gdpPercentDelta))
            )
        }
        return updated.copy(
            events = updated.events.map { if (it.id == eventId) it.copy(resolved = true) else it }
        )
    }

    private fun updateCountry(world: WorldState, countryId: String, transform: (Country) -> Country): WorldState {
        val existing = world.countries[countryId] ?: return world
        return world.copy(countries = world.countries + (countryId to transform(existing)))
    }
}
