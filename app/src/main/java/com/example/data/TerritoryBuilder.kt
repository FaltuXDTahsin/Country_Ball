package com.example.data

import com.example.model.*
import kotlin.math.hypot
import kotlin.math.max

object TerritoryBuilder {

    fun buildTerritoriesForCountries(countries: Map<String, Country>): Map<String, Territory> {
        val rawTerritories = mutableMapOf<String, Territory>()

        for (country in countries.values) {
            if (country.polygons.size > 1) {
                // Country already has distinct polygons (e.g., from save or editor)
                val count = country.polygons.size
                country.polygons.forEachIndexed { idx, poly ->
                    val cx = poly.points.map { it.x }.average()
                    val cy = poly.points.map { it.y }.average()
                    val id = if (poly.id.startsWith("terr_")) poly.id else "terr_${country.id}_${idx + 1}"
                    val weight = if (idx == 0) 0.40 else (0.60 / max(1, count - 1))
                    rawTerritories[id] = Territory(
                        id = id,
                        name = territoryDisplayName(country.name, idx, cx, cy, country.labelX, country.labelY),
                        ownerCountryId = country.id,
                        originalCountryId = country.id,
                        continent = country.continent,
                        areaKm2 = country.areaKm2 * weight,
                        population = (country.population * weight).toLong().coerceAtLeast(100_000L),
                        gdpContribution = country.gdp * weight,
                        resources = ResourceStock(
                            food = country.resources.food * weight,
                            iron = country.resources.iron * weight,
                            energy = country.resources.energy * weight,
                            rareMinerals = country.resources.rareMinerals * weight
                        ),
                        defenseBonus = if (idx == 0) 18 else 10,
                        coastal = country.coastal,
                        isCapital = idx == 0,
                        centerX = cx,
                        centerY = cy,
                        points = poly.points
                    )
                }
            } else {
                val poly = country.polygons.firstOrNull() ?: continue
                val sectors = subdividePolygonIntoThree(poly.points, country.labelX, country.labelY)
                val weights = listOf(0.40, 0.32, 0.28)
                sectors.forEachIndexed { idx, pts ->
                    val cx = pts.map { it.x }.average()
                    val cy = pts.map { it.y }.average()
                    val w = weights.getOrElse(idx) { 0.33 }
                    val id = "terr_${country.id}_${idx + 1}"
                    val portNear = country.coastal && (idx == 0 || country.ports.any { hypot(it.x - cx, it.y - cy) < 0.08 })
                    rawTerritories[id] = Territory(
                        id = id,
                        name = territoryDisplayName(country.name, idx, cx, cy, country.labelX, country.labelY),
                        ownerCountryId = country.id,
                        originalCountryId = country.id,
                        continent = country.continent,
                        areaKm2 = country.areaKm2 * w,
                        population = (country.population * w).toLong().coerceAtLeast(100_000L),
                        gdpContribution = country.gdp * w,
                        resources = ResourceStock(
                            food = country.resources.food * w,
                            iron = country.resources.iron * w,
                            energy = country.resources.energy * w,
                            rareMinerals = country.resources.rareMinerals * w
                        ),
                        defenseBonus = if (idx == 0) 18 else 10,
                        coastal = country.coastal && (portNear || idx != 1),
                        isCapital = idx == 0,
                        centerX = cx,
                        centerY = cy,
                        points = pts
                    )
                }
            }
        }

        // Compute deterministic territory adjacency graph:
        // 1. All territories within same country that share vertices/centroid are mutually adjacent
        // 2. For every country neighbor pair (A, B), wire the closest border territories between A and B
        //    (plus any pair whose centroids/edges are close across the shared border)
        val adjMap = mutableMapOf<String, MutableSet<String>>()
        rawTerritories.keys.forEach { adjMap[it] = mutableSetOf() }

        val byCountry = rawTerritories.values.groupBy { it.ownerCountryId }
        for ((_, list) in byCountry) {
            for (i in list.indices) {
                for (j in i + 1 until list.size) {
                    adjMap[list[i].id]?.add(list[j].id)
                    adjMap[list[j].id]?.add(list[i].id)
                }
            }
        }

        for (country in countries.values) {
            val myTerrs = byCountry[country.id].orEmpty()
            for (neighborId in country.neighborIds) {
                val neighborTerrs = byCountry[neighborId].orEmpty()
                if (myTerrs.isEmpty() || neighborTerrs.isEmpty()) continue

                // Connect the closest pair(s) between touching countries so land fronts behave naturally
                val pairs = mutableListOf<Triple<Territory, Territory, Double>>()
                for (t1 in myTerrs) {
                    for (t2 in neighborTerrs) {
                        val d = minVertexDistance(t1.points, t2.points)
                        pairs.add(Triple(t1, t2, d))
                    }
                }
                pairs.sortBy { it.third }
                val threshold = (pairs.firstOrNull()?.third ?: 0.05) + 0.04
                var linked = 0
                for ((t1, t2, d) in pairs) {
                    if (d <= threshold || linked < 2) {
                        adjMap[t1.id]?.add(t2.id)
                        adjMap[t2.id]?.add(t1.id)
                        linked++
                    }
                    if (linked >= 3 && d > threshold) break
                }
            }
        }

        return rawTerritories.mapValues { (id, t) ->
            t.copy(adjacentTerritoryIds = adjMap[id]?.toList()?.sorted() ?: emptyList())
        }
    }

    private fun subdividePolygonIntoThree(pts: List<MapPoint>, labelX: Double, labelY: Double): List<List<MapPoint>> {
        if (pts.size < 3) return listOf(pts)
        val cx = pts.map { it.x }.average().let { (it + labelX) / 2.0 }
        val cy = pts.map { it.y }.average().let { (it + labelY) / 2.0 }
        val center = MapPoint(cx, cy)

        // Build edge midpoints so 3 sectors partition the polygon with zero gaps/overlaps
        val n = pts.size
        val mids = (0 until n).map { i ->
            val a = pts[i]
            val b = pts[(i + 1) % n]
            MapPoint((a.x + b.x) / 2.0, (a.y + b.y) / 2.0)
        }

        return when {
            n >= 6 -> {
                val s1 = n / 3
                val s2 = (2 * n) / 3
                listOf(
                    listOf(center, mids[n - 1]) + (0..s1).map { pts[it] } + listOf(mids[s1]),
                    listOf(center, mids[s1]) + ((s1 + 1)..s2).map { pts[it] } + listOf(mids[s2]),
                    listOf(center, mids[s2]) + ((s2 + 1) until n).map { pts[it] } + listOf(mids[n - 1])
                )
            }
            n == 5 -> listOf(
                listOf(center, mids[4], pts[0], pts[1], mids[1]),
                listOf(center, mids[1], pts[2], pts[3], mids[3]),
                listOf(center, mids[3], pts[4], mids[4])
            )
            n == 4 -> listOf(
                listOf(center, mids[3], pts[0], pts[1], mids[1]),
                listOf(center, mids[1], pts[2], mids[2]),
                listOf(center, mids[2], pts[3], mids[3])
            )
            else -> listOf(
                listOf(center, mids[2], pts[0], mids[0]),
                listOf(center, mids[0], pts[1], mids[1]),
                listOf(center, mids[1], pts[2], mids[2])
            )
        }
    }

    private fun minVertexDistance(a: List<MapPoint>, b: List<MapPoint>): Double {
        var best = Double.MAX_VALUE
        for (pa in a) {
            for (pb in b) {
                val d = hypot(pa.x - pb.x, pa.y - pb.y)
                if (d < best) best = d
            }
        }
        return best
    }

    private fun territoryDisplayName(
        countryName: String,
        idx: Int,
        cx: Double,
        cy: Double,
        capX: Double,
        capY: Double
    ): String {
        if (idx == 0) return "$countryName Capital"
        val dx = cx - capX
        val dy = cy - capY
        val dir = when {
            kotlin.math.abs(dy) >= kotlin.math.abs(dx) -> if (dy < 0) "North" else "South"
            else -> if (dx < 0) "West" else "East"
        }
        val alt = if (idx == 1) "$dir $countryName" else "$countryName Frontier"
        return alt
    }
}
