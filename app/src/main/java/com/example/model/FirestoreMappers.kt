package com.example.model

import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject

object FirestoreMappers {

    fun worldToMap(world: WorldState): Map<String, Any> {
        return mapOf(
            "worldName" to world.worldName,
            "tickDay" to world.tickDay,
            "speed" to world.speed.name,
            "playerCountryId" to world.playerCountryId,
            "campaignStarted" to world.campaignStarted,
            "globalRecessionDays" to world.globalRecessionDays,
            "countries" to world.countries.values.map { countryToMap(it) },
            "territories" to world.territories.values.map { territoryToMap(it) },
            "relations" to world.relations.values.map { relationToMap(it) },
            "alliances" to world.alliances.map { allianceToMap(it) },
            "tradeRoutes" to world.tradeRoutes.map { tradeRouteToMap(it) },
            "wars" to world.wars.map { warToMap(it) },
            "upgradeQueue" to world.upgradeQueue.map { upgradeToMap(it) },
            "events" to world.events.takeLast(40).map { eventToMap(it) }
        )
    }

    @Suppress("UNCHECKED_CAST")
    fun mapToWorld(data: Map<String, Any?>): WorldState {
        val worldName = (data["worldName"] as? String)?.ifBlank { "Aethelgardia" } ?: "Aethelgardia"
        val tickDay = (data["tickDay"] as? Number)?.toInt() ?: 1
        val speedName = data["speed"] as? String ?: SimulationSpeed.PAUSED.name
        val speed = enumValues<SimulationSpeed>().firstOrNull { it.name == speedName } ?: SimulationSpeed.PAUSED
        val playerCountryId = data["playerCountryId"] as? String ?: ""
        val campaignStarted = data["campaignStarted"] as? Boolean ?: playerCountryId.isNotBlank()
        val recessionDays = (data["globalRecessionDays"] as? Number)?.toInt() ?: 0

        val rawCountries = data["countries"] as? List<Map<String, Any?>> ?: emptyList()
        val countries = rawCountries.mapNotNull { mapToCountry(it) }.associateBy { it.id }

        val rawTerritories = data["territories"] as? List<Map<String, Any?>> ?: emptyList()
        val parsedTerritories = rawTerritories.mapNotNull { mapToTerritory(it) }.associateBy { it.id }
        val territories = if (parsedTerritories.isNotEmpty()) {
            parsedTerritories
        } else {
            com.example.data.TerritoryBuilder.buildTerritoriesForCountries(countries)
        }

        val rawRelations = data["relations"] as? List<Map<String, Any?>> ?: emptyList()
        val relations = rawRelations.mapNotNull { mapToRelation(it) }
            .associateBy { rel -> if (rel.countryA <= rel.countryB) "${rel.countryA}__${rel.countryB}" else "${rel.countryB}__${rel.countryA}" }

        val rawAlliances = data["alliances"] as? List<Map<String, Any?>> ?: emptyList()
        val alliances = rawAlliances.mapNotNull { mapToAlliance(it) }

        val rawTradeRoutes = data["tradeRoutes"] as? List<Map<String, Any?>> ?: emptyList()
        val tradeRoutes = rawTradeRoutes.mapNotNull { mapToTradeRoute(it) }

        val rawWars = data["wars"] as? List<Map<String, Any?>> ?: emptyList()
        val wars = rawWars.mapNotNull { mapToWar(it) }

        val rawUpgrades = data["upgradeQueue"] as? List<Map<String, Any?>> ?: emptyList()
        val upgrades = rawUpgrades.mapNotNull { mapToUpgrade(it) }

        val rawEvents = data["events"] as? List<Map<String, Any?>> ?: emptyList()
        val events = rawEvents.mapNotNull { mapToEvent(it) }

        val resolvedPlayerId = when {
            playerCountryId.isBlank() -> ""
            countries.containsKey(playerCountryId) -> playerCountryId
            else -> countries.keys.firstOrNull() ?: ""
        }

        return WorldState(
            worldName = worldName,
            tickDay = tickDay,
            speed = speed,
            playerCountryId = resolvedPlayerId,
            campaignStarted = campaignStarted && resolvedPlayerId.isNotBlank(),
            countries = countries,
            territories = territories,
            relations = relations,
            alliances = alliances,
            tradeRoutes = tradeRoutes,
            wars = wars,
            upgradeQueue = upgrades,
            events = events,
            globalRecessionDays = recessionDays
        )
    }

    private fun countryToMap(c: Country): Map<String, Any> {
        return mapOf(
            "id" to c.id,
            "name" to c.name,
            "continent" to c.continent,
            "colorHex" to c.colorHex,
            "labelX" to c.labelX,
            "labelY" to c.labelY,
            "polygons" to c.polygons.map { poly ->
                mapOf(
                    "id" to poly.id,
                    "ownerCountryId" to poly.ownerCountryId,
                    "points" to poly.points.map { pt -> mapOf("x" to pt.x, "y" to pt.y) }
                )
            },
            "neighborIds" to c.neighborIds,
            "coastal" to c.coastal,
            "ports" to c.ports.map { p ->
                mapOf(
                    "id" to p.id,
                    "name" to p.name,
                    "level" to p.level,
                    "capacity" to p.capacity,
                    "x" to p.x,
                    "y" to p.y
                )
            },
            "areaKm2" to c.areaKm2,
            "population" to c.population,
            "gdp" to c.gdp,
            "treasury" to c.treasury,
            "coinName" to c.coinName,
            "inflationRate" to c.inflationRate,
            "debt" to c.debt,
            "taxRate" to c.taxRate,
            "budget" to mapOf(
                "militaryPercent" to c.budget.militaryPercent,
                "educationPercent" to c.budget.educationPercent,
                "healthcarePercent" to c.budget.healthcarePercent,
                "infrastructurePercent" to c.budget.infrastructurePercent,
                "researchPercent" to c.budget.researchPercent,
                "administrationPercent" to c.budget.administrationPercent
            ),
            "resources" to mapOf(
                "food" to c.resources.food,
                "iron" to c.resources.iron,
                "energy" to c.resources.energy,
                "rareMinerals" to c.resources.rareMinerals
            ),
            "army" to c.army,
            "navy" to c.navy,
            "airForce" to c.airForce,
            "defence" to c.defence,
            "militaryTech" to c.militaryTech,
            "trainingLevel" to c.trainingLevel,
            "techLevel" to c.techLevel,
            "infrastructure" to c.infrastructure,
            "education" to c.education,
            "healthcare" to c.healthcare,
            "agriculture" to c.agriculture,
            "industry" to c.industry,
            "stability" to c.stability,
            "happiness" to c.happiness,
            "corruption" to c.corruption,
            "approval" to c.approval,
            "governmentType" to c.governmentType.name,
            "warExhaustion" to c.warExhaustion,
            "recoveryDays" to c.recoveryDays,
            "tradeExportVolume" to c.tradeExportVolume,
            "tradeImportVolume" to c.tradeImportVolume,
            "lastNetIncome" to c.lastNetIncome,
            "playerControlled" to c.playerControlled
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun mapToCountry(m: Map<String, Any?>): Country? {
        val id = m["id"] as? String ?: return null
        val name = m["name"] as? String ?: id
        val continent = m["continent"] as? String ?: "Valoria"
        val colorHex = (m["colorHex"] as? Number)?.toLong() ?: 0xFF3B82F6L
        val labelX = (m["labelX"] as? Number)?.toDouble() ?: 0.5
        val labelY = (m["labelY"] as? Number)?.toDouble() ?: 0.5

        val rawPolys = m["polygons"] as? List<Map<String, Any?>> ?: emptyList()
        val polygons = rawPolys.mapNotNull { pm ->
            val pid = pm["id"] as? String ?: "${id}_poly"
            val ownerId = pm["ownerCountryId"] as? String ?: id
            val rawPts = pm["points"] as? List<Map<String, Any?>> ?: emptyList()
            val pts = rawPts.mapNotNull { pt ->
                val x = (pt["x"] as? Number)?.toDouble() ?: return@mapNotNull null
                val y = (pt["y"] as? Number)?.toDouble() ?: return@mapNotNull null
                MapPoint(x, y)
            }
            if (pts.size < 3) null else MapPolygon(pid, pts, ownerId)
        }

        val neighborIds = (m["neighborIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val coastal = m["coastal"] as? Boolean ?: true

        val rawPorts = m["ports"] as? List<Map<String, Any?>> ?: emptyList()
        val ports = rawPorts.mapNotNull { pm ->
            Port(
                id = pm["id"] as? String ?: "${id}_port",
                name = pm["name"] as? String ?: "Port",
                level = (pm["level"] as? Number)?.toInt() ?: 1,
                capacity = (pm["capacity"] as? Number)?.toInt() ?: 100,
                x = (pm["x"] as? Number)?.toDouble() ?: labelX,
                y = (pm["y"] as? Number)?.toDouble() ?: labelY
            )
        }

        val budgetMap = m["budget"] as? Map<String, Any?> ?: emptyMap()
        val budget = BudgetAllocation(
            militaryPercent = (budgetMap["militaryPercent"] as? Number)?.toInt() ?: 22,
            educationPercent = (budgetMap["educationPercent"] as? Number)?.toInt() ?: 16,
            healthcarePercent = (budgetMap["healthcarePercent"] as? Number)?.toInt() ?: 16,
            infrastructurePercent = (budgetMap["infrastructurePercent"] as? Number)?.toInt() ?: 18,
            researchPercent = (budgetMap["researchPercent"] as? Number)?.toInt() ?: 14,
            administrationPercent = (budgetMap["administrationPercent"] as? Number)?.toInt() ?: 14
        )

        val resMap = m["resources"] as? Map<String, Any?> ?: emptyMap()
        val resources = ResourceStock(
            food = (resMap["food"] as? Number)?.toDouble() ?: 100.0,
            iron = (resMap["iron"] as? Number)?.toDouble() ?: 80.0,
            energy = (resMap["energy"] as? Number)?.toDouble() ?: 70.0,
            rareMinerals = (resMap["rareMinerals"] as? Number)?.toDouble() ?: 30.0
        )

        val govName = m["governmentType"] as? String ?: GovernmentType.REPUBLIC.name
        val gov = enumValues<GovernmentType>().firstOrNull { it.name == govName } ?: GovernmentType.REPUBLIC

        return Country(
            id = id,
            name = name,
            continent = continent,
            colorHex = colorHex,
            labelX = labelX,
            labelY = labelY,
            polygons = polygons,
            neighborIds = neighborIds,
            coastal = coastal,
            ports = ports,
            areaKm2 = (m["areaKm2"] as? Number)?.toDouble() ?: 100000.0,
            population = (m["population"] as? Number)?.toLong() ?: 5_000_000L,
            gdp = (m["gdp"] as? Number)?.toDouble() ?: 500.0,
            treasury = (m["treasury"] as? Number)?.toDouble() ?: 5000.0,
            coinName = m["coinName"] as? String ?: "Crowns",
            inflationRate = (m["inflationRate"] as? Number)?.toDouble() ?: 2.4,
            debt = (m["debt"] as? Number)?.toDouble() ?: 0.0,
            taxRate = (m["taxRate"] as? Number)?.toDouble() ?: 18.0,
            budget = budget,
            resources = resources,
            army = (m["army"] as? Number)?.toInt() ?: 100,
            navy = (m["navy"] as? Number)?.toInt() ?: 40,
            airForce = (m["airForce"] as? Number)?.toInt() ?: 30,
            defence = (m["defence"] as? Number)?.toInt() ?: 60,
            militaryTech = (m["militaryTech"] as? Number)?.toInt() ?: 2,
            trainingLevel = (m["trainingLevel"] as? Number)?.toInt() ?: 3,
            techLevel = (m["techLevel"] as? Number)?.toInt() ?: 2,
            infrastructure = (m["infrastructure"] as? Number)?.toInt() ?: 3,
            education = (m["education"] as? Number)?.toInt() ?: 3,
            healthcare = (m["healthcare"] as? Number)?.toInt() ?: 3,
            agriculture = (m["agriculture"] as? Number)?.toInt() ?: 3,
            industry = (m["industry"] as? Number)?.toInt() ?: 3,
            stability = (m["stability"] as? Number)?.toDouble() ?: 75.0,
            happiness = (m["happiness"] as? Number)?.toDouble() ?: 72.0,
            corruption = (m["corruption"] as? Number)?.toDouble() ?: 15.0,
            approval = (m["approval"] as? Number)?.toDouble() ?: 70.0,
            governmentType = gov,
            warExhaustion = (m["warExhaustion"] as? Number)?.toDouble() ?: 0.0,
            recoveryDays = (m["recoveryDays"] as? Number)?.toInt() ?: 0,
            tradeExportVolume = (m["tradeExportVolume"] as? Number)?.toDouble() ?: 0.0,
            tradeImportVolume = (m["tradeImportVolume"] as? Number)?.toDouble() ?: 0.0,
            lastNetIncome = (m["lastNetIncome"] as? Number)?.toDouble() ?: 0.0,
            playerControlled = m["playerControlled"] as? Boolean ?: false
        )
    }

    private fun territoryToMap(t: Territory): Map<String, Any> = mapOf(
        "id" to t.id,
        "name" to t.name,
        "ownerCountryId" to t.ownerCountryId,
        "originalCountryId" to t.originalCountryId,
        "continent" to t.continent,
        "areaKm2" to t.areaKm2,
        "population" to t.population,
        "gdpContribution" to t.gdpContribution,
        "resources" to mapOf(
            "food" to t.resources.food,
            "iron" to t.resources.iron,
            "energy" to t.resources.energy,
            "rareMinerals" to t.resources.rareMinerals
        ),
        "defenseBonus" to t.defenseBonus,
        "coastal" to t.coastal,
        "isCapital" to t.isCapital,
        "centerX" to t.centerX,
        "centerY" to t.centerY,
        "points" to t.points.map { pt -> mapOf("x" to pt.x, "y" to pt.y) },
        "adjacentTerritoryIds" to t.adjacentTerritoryIds,
        "claimCountryIds" to t.claimCountryIds
    )

    @Suppress("UNCHECKED_CAST")
    private fun mapToTerritory(m: Map<String, Any?>): Territory? {
        val id = m["id"] as? String ?: return null
        val ownerCountryId = m["ownerCountryId"] as? String ?: return null
        val rawPts = m["points"] as? List<Map<String, Any?>> ?: emptyList()
        val pts = rawPts.mapNotNull { pt ->
            val x = (pt["x"] as? Number)?.toDouble() ?: return@mapNotNull null
            val y = (pt["y"] as? Number)?.toDouble() ?: return@mapNotNull null
            MapPoint(x, y)
        }
        if (pts.size < 3) return null
        val resMap = m["resources"] as? Map<String, Any?> ?: emptyMap()
        return Territory(
            id = id,
            name = m["name"] as? String ?: id,
            ownerCountryId = ownerCountryId,
            originalCountryId = m["originalCountryId"] as? String ?: ownerCountryId,
            continent = m["continent"] as? String ?: "Valoria",
            areaKm2 = (m["areaKm2"] as? Number)?.toDouble() ?: 40_000.0,
            population = (m["population"] as? Number)?.toLong() ?: 2_000_000L,
            gdpContribution = (m["gdpContribution"] as? Number)?.toDouble() ?: 200.0,
            resources = ResourceStock(
                food = (resMap["food"] as? Number)?.toDouble() ?: 40.0,
                iron = (resMap["iron"] as? Number)?.toDouble() ?: 30.0,
                energy = (resMap["energy"] as? Number)?.toDouble() ?: 25.0,
                rareMinerals = (resMap["rareMinerals"] as? Number)?.toDouble() ?: 10.0
            ),
            defenseBonus = (m["defenseBonus"] as? Number)?.toInt() ?: 10,
            coastal = m["coastal"] as? Boolean ?: false,
            isCapital = m["isCapital"] as? Boolean ?: false,
            centerX = (m["centerX"] as? Number)?.toDouble() ?: pts.map { it.x }.average(),
            centerY = (m["centerY"] as? Number)?.toDouble() ?: pts.map { it.y }.average(),
            points = pts,
            adjacentTerritoryIds = (m["adjacentTerritoryIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            claimCountryIds = (m["claimCountryIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        )
    }

    private fun relationToMap(r: DiplomaticRelation): Map<String, Any> = mapOf(
        "countryA" to r.countryA,
        "countryB" to r.countryB,
        "score" to r.score,
        "status" to r.status.name,
        "alliance" to r.alliance,
        "tradeAgreement" to r.tradeAgreement,
        "nonAggressionPact" to r.nonAggressionPact,
        "militaryAccess" to r.militaryAccess,
        "peaceTreatyUntilDay" to r.peaceTreatyUntilDay
    )

    private fun mapToRelation(m: Map<String, Any?>): DiplomaticRelation? {
        val a = m["countryA"] as? String ?: return null
        val b = m["countryB"] as? String ?: return null
        val statusName = m["status"] as? String ?: RelationStatus.NEUTRAL.name
        val status = enumValues<RelationStatus>().firstOrNull { it.name == statusName } ?: RelationStatus.NEUTRAL
        return DiplomaticRelation(
            countryA = a,
            countryB = b,
            score = (m["score"] as? Number)?.toInt() ?: 0,
            status = status,
            alliance = m["alliance"] as? Boolean ?: false,
            tradeAgreement = m["tradeAgreement"] as? Boolean ?: false,
            nonAggressionPact = m["nonAggressionPact"] as? Boolean ?: false,
            militaryAccess = m["militaryAccess"] as? Boolean ?: false,
            peaceTreatyUntilDay = (m["peaceTreatyUntilDay"] as? Number)?.toInt() ?: 0
        )
    }

    private fun allianceToMap(a: Alliance): Map<String, Any> = mapOf(
        "id" to a.id,
        "name" to a.name,
        "memberIds" to a.memberIds,
        "leaderId" to a.leaderId,
        "formedDay" to a.formedDay
    )

    private fun mapToAlliance(m: Map<String, Any?>): Alliance? {
        val id = m["id"] as? String ?: return null
        return Alliance(
            id = id,
            name = m["name"] as? String ?: "Coalition",
            memberIds = (m["memberIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            leaderId = m["leaderId"] as? String ?: "",
            formedDay = (m["formedDay"] as? Number)?.toInt() ?: 1
        )
    }

    private fun tradeRouteToMap(t: TradeRoute): Map<String, Any> = mapOf(
        "id" to t.id,
        "fromCountryId" to t.fromCountryId,
        "toCountryId" to t.toCountryId,
        "resourceType" to t.resourceType,
        "dailyValue" to t.dailyValue,
        "maritime" to t.maritime
    )

    private fun mapToTradeRoute(m: Map<String, Any?>): TradeRoute? {
        val id = m["id"] as? String ?: return null
        return TradeRoute(
            id = id,
            fromCountryId = m["fromCountryId"] as? String ?: return null,
            toCountryId = m["toCountryId"] as? String ?: return null,
            resourceType = m["resourceType"] as? String ?: "Goods",
            dailyValue = (m["dailyValue"] as? Number)?.toDouble() ?: 50.0,
            maritime = m["maritime"] as? Boolean ?: false
        )
    }

    private fun warToMap(w: War): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "id" to w.id,
            "attackerId" to w.attackerId,
            "defenderId" to w.defenderId,
            "startDay" to w.startDay,
            "attackerScore" to w.attackerScore,
            "defenderScore" to w.defenderScore,
            "overseas" to w.overseas,
            "active" to w.active,
            "capturedByAttackerIds" to w.capturedByAttackerIds,
            "capturedByDefenderIds" to w.capturedByDefenderIds,
            "warCostAttacker" to w.warCostAttacker,
            "warCostDefender" to w.warCostDefender,
            "coalitionAttackerIds" to w.coalitionAttackerIds,
            "coalitionDefenderIds" to w.coalitionDefenderIds,
            "pendingPeaceOfferTermsEn" to w.pendingPeaceOfferTermsEn,
            "pendingPeaceOfferTermsBn" to w.pendingPeaceOfferTermsBn
        )
        if (w.pendingPeaceOfferFromId != null) {
            map["pendingPeaceOfferFromId"] = w.pendingPeaceOfferFromId
        }
        return map
    }

    private fun mapToWar(m: Map<String, Any?>): War? {
        val id = m["id"] as? String ?: return null
        return War(
            id = id,
            attackerId = m["attackerId"] as? String ?: return null,
            defenderId = m["defenderId"] as? String ?: return null,
            startDay = (m["startDay"] as? Number)?.toInt() ?: 1,
            attackerScore = (m["attackerScore"] as? Number)?.toDouble() ?: 50.0,
            defenderScore = (m["defenderScore"] as? Number)?.toDouble() ?: 50.0,
            overseas = m["overseas"] as? Boolean ?: false,
            active = m["active"] as? Boolean ?: true,
            capturedByAttackerIds = (m["capturedByAttackerIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            capturedByDefenderIds = (m["capturedByDefenderIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            warCostAttacker = (m["warCostAttacker"] as? Number)?.toDouble() ?: 0.0,
            warCostDefender = (m["warCostDefender"] as? Number)?.toDouble() ?: 0.0,
            coalitionAttackerIds = (m["coalitionAttackerIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            coalitionDefenderIds = (m["coalitionDefenderIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            pendingPeaceOfferFromId = m["pendingPeaceOfferFromId"] as? String,
            pendingPeaceOfferTermsEn = m["pendingPeaceOfferTermsEn"] as? String ?: "",
            pendingPeaceOfferTermsBn = m["pendingPeaceOfferTermsBn"] as? String ?: ""
        )
    }

    private fun upgradeToMap(u: UpgradeProject): Map<String, Any> = mapOf(
        "id" to u.id,
        "countryId" to u.countryId,
        "category" to u.category.name,
        "cost" to u.cost,
        "totalDays" to u.totalDays,
        "remainingDays" to u.remainingDays
    )

    private fun mapToUpgrade(m: Map<String, Any?>): UpgradeProject? {
        val id = m["id"] as? String ?: return null
        val catName = m["category"] as? String ?: UpgradeCategory.ECONOMY.name
        val cat = enumValues<UpgradeCategory>().firstOrNull { it.name == catName } ?: UpgradeCategory.ECONOMY
        return UpgradeProject(
            id = id,
            countryId = m["countryId"] as? String ?: return null,
            category = cat,
            cost = (m["cost"] as? Number)?.toDouble() ?: 1500.0,
            totalDays = (m["totalDays"] as? Number)?.toInt() ?: 14,
            remainingDays = (m["remainingDays"] as? Number)?.toInt() ?: 14
        )
    }

    private fun eventToMap(e: WorldEvent): Map<String, Any> = mapOf(
        "id" to e.id,
        "day" to e.day,
        "category" to e.category.name,
        "targetCountryId" to e.targetCountryId,
        "titleEn" to e.titleEn,
        "titleBn" to e.titleBn,
        "descriptionEn" to e.descriptionEn,
        "descriptionBn" to e.descriptionBn,
        "resolved" to e.resolved,
        "choices" to e.choices.map { ch ->
            mapOf(
                "id" to ch.id,
                "labelEn" to ch.labelEn,
                "labelBn" to ch.labelBn,
                "treasuryDelta" to ch.treasuryDelta,
                "stabilityDelta" to ch.stabilityDelta,
                "happinessDelta" to ch.happinessDelta,
                "corruptionDelta" to ch.corruptionDelta,
                "approvalDelta" to ch.approvalDelta,
                "gdpPercentDelta" to ch.gdpPercentDelta
            )
        }
    )

    @Suppress("UNCHECKED_CAST")
    private fun mapToEvent(m: Map<String, Any?>): WorldEvent? {
        val id = m["id"] as? String ?: return null
        val catName = m["category"] as? String ?: EventCategory.DIPLOMATIC_EVENT.name
        val cat = enumValues<EventCategory>().firstOrNull { it.name == catName } ?: EventCategory.DIPLOMATIC_EVENT
        val rawChoices = m["choices"] as? List<Map<String, Any?>> ?: emptyList()
        val choices = rawChoices.mapNotNull { ch ->
            EventChoice(
                id = ch["id"] as? String ?: return@mapNotNull null,
                labelEn = ch["labelEn"] as? String ?: "Accept",
                labelBn = ch["labelBn"] as? String ?: "গ্রহণ করুন",
                treasuryDelta = (ch["treasuryDelta"] as? Number)?.toDouble() ?: 0.0,
                stabilityDelta = (ch["stabilityDelta"] as? Number)?.toDouble() ?: 0.0,
                happinessDelta = (ch["happinessDelta"] as? Number)?.toDouble() ?: 0.0,
                corruptionDelta = (ch["corruptionDelta"] as? Number)?.toDouble() ?: 0.0,
                approvalDelta = (ch["approvalDelta"] as? Number)?.toDouble() ?: 0.0,
                gdpPercentDelta = (ch["gdpPercentDelta"] as? Number)?.toDouble() ?: 0.0
            )
        }
        return WorldEvent(
            id = id,
            day = (m["day"] as? Number)?.toInt() ?: 1,
            category = cat,
            targetCountryId = m["targetCountryId"] as? String ?: "",
            titleEn = m["titleEn"] as? String ?: "",
            titleBn = m["titleBn"] as? String ?: "",
            descriptionEn = m["descriptionEn"] as? String ?: "",
            descriptionBn = m["descriptionBn"] as? String ?: "",
            choices = choices,
            resolved = m["resolved"] as? Boolean ?: false
        )
    }

    // --- JSON IMPORT/EXPORT FOR WORLD EDITOR ---
    fun worldToJsonString(world: WorldState): String {
        return toJsonObject(worldToMap(world)).toString(2)
    }

    fun jsonStringToWorld(jsonStr: String): WorldState {
        val obj = JSONObject(jsonStr)
        return mapToWorld(jsonObjectToMap(obj))
    }

    private fun toJsonObject(map: Map<*, *>): JSONObject {
        val json = JSONObject()
        for ((k, v) in map) {
            val key = k?.toString() ?: continue
            json.put(key, wrapJsonValue(v))
        }
        return json
    }

    private fun wrapJsonValue(v: Any?): Any {
        return when (v) {
            null -> JSONObject.NULL
            is Map<*, *> -> toJsonObject(v)
            is List<*> -> JSONArray().apply { v.forEach { put(wrapJsonValue(it)) } }
            is Timestamp -> v.seconds
            else -> v
        }
    }

    private fun jsonObjectToMap(obj: JSONObject): Map<String, Any?> {
        val map = mutableMapOf<String, Any?>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            map[key] = unwrapJsonValue(obj.get(key))
        }
        return map
    }

    private fun unwrapJsonValue(v: Any?): Any? {
        return when (v) {
            JSONObject.NULL -> null
            is JSONObject -> jsonObjectToMap(v)
            is JSONArray -> (0 until v.length()).map { unwrapJsonValue(v.get(it)) }
            else -> v
        }
    }
}
