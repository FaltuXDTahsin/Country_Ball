package com.example.engine

import com.example.model.Country
import com.example.model.Territory
import com.example.model.WorldState
import java.util.ArrayDeque

data class AttackEligibility(
    val allowed: Boolean,
    val isOverseas: Boolean,
    val reasonEn: String,
    val reasonBn: String
)

object ReachabilityGraph {

    fun sharesLandBorder(world: WorldState, aId: String, bId: String): Boolean {
        if (world.territories.isNotEmpty()) {
            val aTerrIds = world.territories.values.asSequence()
                .filter { it.ownerCountryId == aId }
                .map { it.id }
                .toHashSet()
            if (aTerrIds.isNotEmpty()) {
                val touches = world.territories.values.any { t ->
                    t.ownerCountryId == bId && t.adjacentTerritoryIds.any { aTerrIds.contains(it) }
                }
                if (touches) return true
            }
        }
        return world.countries[aId]?.neighborIds?.contains(bId) == true
    }

    fun checkAttackEligibility(world: WorldState, attackerId: String, defenderId: String): AttackEligibility {
        if (attackerId == defenderId) {
            return AttackEligibility(false, false, "Cannot attack yourself.", "নিজের দেশে আক্রমণ করা যায় না।")
        }
        val attacker = world.countries[attackerId]
            ?: return AttackEligibility(false, false, "Attacker not found.", "আক্রমণকারী দেশ পাওয়া যায়নি।")
        val defender = world.countries[defenderId]
            ?: return AttackEligibility(false, false, "Target not found.", "লক্ষ্য দেশ পাওয়া যায়নি।")

        if (world.wars.any {
                it.active && (
                    (it.attackerId == attackerId && (it.defenderId == defenderId || it.coalitionDefenderIds.contains(defenderId))) ||
                        (it.defenderId == attackerId && (it.attackerId == defenderId || it.coalitionAttackerIds.contains(defenderId)))
                    )
            }
        ) {
            return AttackEligibility(
                false, false,
                "Already at war — select an enemy territory to attack!",
                "ইতিমধ্যেই যুদ্ধ চলছে — দখল করতে শত্রুর প্রদেশ নির্বাচন করুন!"
            )
        }

        val rel = world.getRelation(attackerId, defenderId)
        if (rel.peaceTreatyUntilDay > world.tickDay) {
            val left = rel.peaceTreatyUntilDay - world.tickDay
            return AttackEligibility(
                false, false,
                "Peace treaty active for $left more days.",
                "আরও $left দিন শান্তি চুক্তি বলবৎ রয়েছে।"
            )
        }
        if (rel.alliance) {
            return AttackEligibility(
                false, false,
                "Cannot declare war on an Ally.",
                "মিত্র দেশের বিরুদ্ধে যুদ্ধ ঘোষণা করা যায় না।"
            )
        }
        if (rel.nonAggressionPact) {
            return AttackEligibility(
                false, false,
                "Non-Aggression Pact is active.",
                "অনাক্রমণ চুক্তি বলবৎ রয়েছে।"
            )
        }

        // 1. Direct land border (computed from live territory graph + country neighbors)
        if (sharesLandBorder(world, attackerId, defenderId)) {
            return AttackEligibility(true, false, "Direct land border campaign.", "সরাসরি স্থল সীমান্ত অভিযান।")
        }

        // 2. Land path via countries granting Military Access or Alliance
        if (hasLandAccessPath(world, attackerId, defenderId)) {
            return AttackEligibility(
                true, false,
                "Land campaign via authorized military access.",
                "অনুমোদিত সামরিক প্রবেশাধিকারের মাধ্যমে স্থল অভিযান।"
            )
        }

        // 3. Overseas maritime campaign check
        val attackerMaritimeAccess = hasMaritimeAccess(world, attacker)
        if (!attackerMaritimeAccess) {
            return AttackEligibility(
                false, true,
                "Overseas campaign blocked: requires an operational coastal Port & Navy (or maritime access treaty).",
                "সমুদ্র অভিযান অসম্ভব: বৈধ সমুদ্রবন্দর ও নৌবাহিনী (অথবা মিত্র বন্দর প্রবেশাধিকার) প্রয়োজন।"
            )
        }
        if (attacker.navy < 10) {
            return AttackEligibility(
                false, true,
                "Overseas campaign blocked: build at least 10 Navy strength to transport troops.",
                "সমুদ্র অভিযান অসম্ভব: সৈন্য পরিবহনের জন্য কমপক্ষে ১০ নৌ-শক্তি প্রয়োজন।"
            )
        }

        val targetReachableBySea = defender.coastal ||
            world.territoriesOf(defenderId).any { it.coastal } ||
            world.countries.keys.any { nId ->
                nId != attackerId && nId != defenderId &&
                    sharesLandBorder(world, defenderId, nId) &&
                    (world.countries[nId]?.coastal == true) &&
                    (world.getRelation(attackerId, nId).militaryAccess || world.getRelation(attackerId, nId).alliance)
            }
        if (!targetReachableBySea) {
            return AttackEligibility(
                false, true,
                "Target is landlocked behind neutral territory; secure land access first.",
                "লক্ষ্য দেশটি স্থলবেষ্টিত; আগে প্রতিবেশী দেশের সামরিক প্রবেশাধিকার নিন।"
            )
        }

        return AttackEligibility(
            true, true,
            "Overseas naval campaign via port & fleet.",
            "সমুদ্রবন্দর ও নৌবহরের মাধ্যমে সামুদ্রিক অভিযান।"
        )
    }

    fun checkTerritoryAttackEligibility(world: WorldState, attackerId: String, territoryId: String): AttackEligibility {
        val attacker = world.countries[attackerId]
            ?: return AttackEligibility(false, false, "Attacker not found.", "আক্রমণকারী দেশ পাওয়া যায়নি।")
        val territory = world.territories[territoryId]
            ?: return AttackEligibility(false, false, "Territory not found.", "অঞ্চল পাওয়া যায়নি।")
        if (territory.ownerCountryId == attackerId) {
            return AttackEligibility(false, false, "You already own this territory.", "এই অঞ্চল ইতিমধ্যেই আপনার দখলে।")
        }
        val defenderId = territory.ownerCountryId

        val activeWar = world.wars.firstOrNull { war ->
            war.active && (
                (war.attackerId == attackerId && (war.defenderId == defenderId || war.coalitionDefenderIds.contains(defenderId))) ||
                    (war.defenderId == attackerId && (war.attackerId == defenderId || war.coalitionAttackerIds.contains(defenderId))) ||
                    (war.coalitionAttackerIds.contains(attackerId) && (war.defenderId == defenderId || war.coalitionDefenderIds.contains(defenderId))) ||
                    (war.coalitionDefenderIds.contains(attackerId) && (war.attackerId == defenderId || war.coalitionAttackerIds.contains(defenderId)))
                )
        }
        if (activeWar == null) {
            return AttackEligibility(
                false, false,
                "Declare war on ${world.countries[defenderId]?.name ?: defenderId} first.",
                "প্রথমে ${world.countries[defenderId]?.name ?: defenderId}-এর বিরুদ্ধে যুদ্ধ ঘোষণা করুন।"
            )
        }

        // Check frontline land adjacency: adjacent to any territory owned by attacker OR military-access ally
        val friendlyOwnerIds = buildSet {
            add(attackerId)
            for (cId in world.countries.keys) {
                if (cId != attackerId && cId != defenderId) {
                    val rel = world.getRelation(attackerId, cId)
                    if (rel.alliance || rel.militaryAccess) add(cId)
                }
            }
        }
        val touchesFriendlyFront = territory.adjacentTerritoryIds.any { adjId ->
            val adjOwner = world.territories[adjId]?.ownerCountryId
            adjOwner != null && friendlyOwnerIds.contains(adjOwner)
        }
        if (touchesFriendlyFront) {
            return AttackEligibility(
                true, false,
                "Eligible frontline territory (connected by land border).",
                "স্থল সীমান্তের সাথে যুক্ত — আক্রমণের জন্য উপযুক্ত!"
            )
        }

        // Check overseas coastal invasion
        if (territory.coastal) {
            if (!hasMaritimeAccess(world, attacker)) {
                return AttackEligibility(
                    false, true,
                    "Naval landing blocked: operational coastal Port required.",
                    "নৌ-আক্রমণ অসম্ভব: সক্রিয় সমুদ্রবন্দর প্রয়োজন।"
                )
            }
            if (attacker.navy < 10) {
                return AttackEligibility(
                    false, true,
                    "Naval landing blocked: requires at least 10 Navy strength.",
                    "নৌ-আক্রমণ অসম্ভব: কমপক্ষে ১০ নৌ-শক্তি প্রয়োজন।"
                )
            }
            return AttackEligibility(
                true, true,
                "Eligible coastal territory (amphibious naval invasion).",
                "উপকূলীয় অঞ্চল — নৌ-অভিযানের মাধ্যমে আক্রমণযোগ্য!"
            )
        }

        return AttackEligibility(
            false, false,
            "Interior territory blocked: capture a bordering or coastal territory first.",
            "অভ্যন্তরীণ অঞ্চল: আগে সীমান্তবর্তী বা উপকূলীয় প্রদেশ দখল করুন।"
        )
    }

    fun eligibleAttackTerritories(world: WorldState, attackerId: String, defenderId: String): List<Territory> {
        return world.territories.values
            .filter { it.ownerCountryId == defenderId }
            .filter { checkTerritoryAttackEligibility(world, attackerId, it.id).allowed }
            .sortedBy { it.isCapital } // Non-capital border provinces first
    }

    fun hasMaritimeAccess(world: WorldState, country: Country): Boolean {
        if (country.hasOperationalPort) return true
        return world.countries.values.any { partner ->
            if (partner.id == country.id) return@any false
            val rel = world.getRelation(country.id, partner.id)
            partner.hasOperationalPort && (rel.alliance || rel.militaryAccess) &&
                (sharesLandBorder(world, country.id, partner.id) || hasLandAccessPath(world, country.id, partner.id))
        }
    }

    private fun hasLandAccessPath(world: WorldState, startId: String, targetId: String): Boolean {
        val visited = mutableSetOf(startId)
        val queue = ArrayDeque<String>()
        queue.add(startId)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for (nextId in world.countries.keys) {
                if (nextId == current || !sharesLandBorder(world, current, nextId)) continue
                if (nextId == targetId) return true
                if (!visited.contains(nextId)) {
                    val rel = world.getRelation(startId, nextId)
                    if (rel.alliance || rel.militaryAccess) {
                        visited.add(nextId)
                        queue.add(nextId)
                    }
                }
            }
        }
        return false
    }
}
