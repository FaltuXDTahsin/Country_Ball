package com.example

import com.example.data.DefaultWorldTemplate
import com.example.engine.ReachabilityGraph
import com.example.engine.SimulationEngine
import com.example.engine.WorldActionHandler
import com.example.model.FirestoreMappers
import com.example.model.LeaderboardCategory
import com.example.model.UpgradeCategory
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class WorldEmpireSimulationTest {

    @Test
    fun defaultWorld_has28Countries_and84Territories() {
        val unselected = DefaultWorldTemplate.createDefaultWorld("")
        assertFalse(unselected.campaignStarted)
        assertEquals("", unselected.playerCountryId)
        assertNull(unselected.playerCountry)
        assertEquals(28, unselected.countries.size)
        assertEquals(84, unselected.territories.size)

        val selected = DefaultWorldTemplate.createDefaultWorld("aurelia")
        assertTrue(selected.campaignStarted)
        assertEquals(3, selected.territoriesOf("aurelia").size)
    }

    @Test
    fun reachabilityGraph_enforcesPortAndLandRules() {
        val world = DefaultWorldTemplate.createDefaultWorld("drakonia")
        val drakToEldora = ReachabilityGraph.checkAttackEligibility(world, "drakonia", "eldora")
        assertFalse(drakToEldora.allowed)

        val drakToAurelia = ReachabilityGraph.checkAttackEligibility(world, "drakonia", "aurelia")
        assertTrue(drakToAurelia.allowed)
        assertFalse(drakToAurelia.isOverseas)

        val aureliaWorld = DefaultWorldTemplate.createDefaultWorld("aurelia")
        val aureliaToThalassia = ReachabilityGraph.checkAttackEligibility(aureliaWorld, "aurelia", "thalassia")
        assertTrue(aureliaToThalassia.allowed)
        assertTrue(aureliaToThalassia.isOverseas)

        val aureliaToEldora = ReachabilityGraph.checkAttackEligibility(aureliaWorld, "aurelia", "eldora")
        assertFalse(aureliaToEldora.allowed)
        val aureliaToLyria = ReachabilityGraph.checkAttackEligibility(aureliaWorld, "aurelia", "lyria")
        assertFalse(aureliaToLyria.allowed)
    }

    @Test
    fun simulationEngine_advancesEconomyUpgradesAndRankings() {
        var world = DefaultWorldTemplate.createDefaultWorld("aurelia")
        val startResult = WorldActionHandler.startUpgrade(world, UpgradeCategory.AGRICULTURE)
        assertTrue(startResult.success)
        world = startResult.world
        assertEquals(1, world.upgradeQueue.size)

        val rng = Random(42)
        repeat(20) {
            world = SimulationEngine.stepDay(world, rng)
        }
        assertEquals(21, world.tickDay)
        assertTrue(world.countries["aurelia"]!!.agriculture >= 5)

        LeaderboardCategory.entries.forEach { cat ->
            val list = SimulationEngine.computeRankings(world, cat)
            assertTrue("Ranking $cat should not be empty", list.isNotEmpty())
        }
    }

    @Test
    fun tests1To10_fullGameplayConquestSaveReloadAndPeaceFlow() {
        // TEST 1: Start a new game (no auto-assigned country) and select a country
        var world = DefaultWorldTemplate.createDefaultWorld("")
        assertFalse("New game must not auto-assign player country", world.campaignStarted)
        assertNull(world.playerCountry)
        val selectRes = WorldActionHandler.switchPlayerCountry(world, "aurelia")
        assertTrue(selectRes.success)
        world = selectRes.world
        assertTrue(world.campaignStarted)
        assertEquals("aurelia", world.playerCountryId)
        assertTrue(world.countries["aurelia"]!!.playerControlled)

        // TEST 2: Open another country's information (neighbors, stats, territories, relations)
        val targetCountry = world.countries["drakonia"]!!
        val drakTerritoriesBefore = world.territoriesOf("drakonia")
        assertEquals(3, drakTerritoriesBefore.size)
        val relBefore = world.getRelation("aurelia", "drakonia")
        assertTrue(targetCountry.areaKm2 > 0.0)
        assertTrue(targetCountry.population > 0L)
        assertNotNull(relBefore)

        // Boost Aurelia slightly for decisive battle verification in TEST 5
        val boostedAurelia = world.countries["aurelia"]!!.copy(army = 460, airForce = 160, treasury = 25_000.0)
        world = world.copy(countries = world.countries + ("aurelia" to boostedAurelia))

        val aureliaAreaBefore = world.countries["aurelia"]!!.areaKm2
        val drakAreaBefore = world.countries["drakonia"]!!.areaKm2

        // TEST 3: Declare war against an eligible neighboring country
        val elig = ReachabilityGraph.checkAttackEligibility(world, "aurelia", "drakonia")
        assertTrue("Drakonia shares a land border with Aurelia", elig.allowed)
        val warRes = WorldActionHandler.declareWar(world, "drakonia")
        assertTrue(warRes.success)
        world = warRes.world
        val activeWar = world.wars.first { it.active && it.attackerId == "aurelia" && it.defenderId == "drakonia" }
        assertEquals(com.example.model.RelationStatus.AT_WAR, world.getRelation("aurelia", "drakonia").status)

        // TEST 4: Select an eligible enemy territory
        val eligibleTargets = ReachabilityGraph.eligibleAttackTerritories(world, "aurelia", "drakonia")
        assertTrue("Should find eligible enemy border territories", eligibleTargets.isNotEmpty())
        val chosenTerritory = eligibleTargets.first()
        val chosenTerritoryArea = chosenTerritory.areaKm2
        assertEquals("drakonia", chosenTerritory.ownerCountryId)

        // TEST 5: Complete an abstract conquest calculation via attackTerritory
        val attackRes = WorldActionHandler.attackTerritory(world, chosenTerritory.id)
        assertTrue("Attack conquest should succeed", attackRes.success)
        world = attackRes.world

        // TEST 6: Verify territory ownership changes
        val conqueredTerritory = world.territories[chosenTerritory.id]!!
        assertEquals("Territory owner must update to Aurelia", "aurelia", conqueredTerritory.ownerCountryId)
        assertEquals(4, world.territoriesOf("aurelia").size)
        assertEquals(2, world.territoriesOf("drakonia").size)

        // TEST 7: Verify both countries' areas update
        val aureliaAreaAfter = world.countries["aurelia"]!!.areaKm2
        val drakAreaAfter = world.countries["drakonia"]!!.areaKm2
        assertEquals(aureliaAreaBefore + chosenTerritoryArea, aureliaAreaAfter, 1.0)
        assertEquals(drakAreaBefore - chosenTerritoryArea, drakAreaAfter, 1.0)

        // TEST 8: Save and reload the game via Firestore save mappers
        val firestoreMap = FirestoreMappers.worldToMap(world)
        val reloadedWorld = FirestoreMappers.mapToWorld(firestoreMap)

        // TEST 9: Verify selected country and conquered territories remain unchanged
        assertEquals("aurelia", reloadedWorld.playerCountryId)
        assertTrue(reloadedWorld.campaignStarted)
        assertEquals("aurelia", reloadedWorld.territories[chosenTerritory.id]?.ownerCountryId)
        assertEquals(4, reloadedWorld.territoriesOf("aurelia").size)
        assertEquals(2, reloadedWorld.territoriesOf("drakonia").size)
        assertEquals(aureliaAreaAfter, reloadedWorld.countries["aurelia"]!!.areaKm2, 1.0)
        assertEquals(drakAreaAfter, reloadedWorld.countries["drakonia"]!!.areaKm2, 1.0)

        // TEST 10: Test peace negotiations (reject incoming offer, offer peace treaty & verify conquered territory kept)
        val warAfterReload = reloadedWorld.wars.first { it.id == activeWar.id }
        val rejectRes = WorldActionHandler.rejectPeaceOffer(reloadedWorld, warAfterReload.id)
        assertTrue(rejectRes.success)
        assertTrue(rejectRes.world.wars.any { it.id == warAfterReload.id && it.active })

        val peaceRes = WorldActionHandler.offerPeace(rejectRes.world, warAfterReload.id, keepConquered = true)
        assertTrue("Peace treaty should be accepted after capturing a province", peaceRes.success)
        val postPeaceWorld = peaceRes.world
        assertTrue("Active war should end on peace", postPeaceWorld.wars.none { it.id == warAfterReload.id && it.active })
        assertTrue(
            "Peace treaty lock should be active",
            postPeaceWorld.getRelation("aurelia", "drakonia").peaceTreatyUntilDay > postPeaceWorld.tickDay
        )
        assertEquals(
            "Conquered territory must remain Aurelia's after peace",
            "aurelia",
            postPeaceWorld.territories[chosenTerritory.id]?.ownerCountryId
        )
    }
}
