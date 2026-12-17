package com.example.data

import com.example.model.*

object DefaultWorldTemplate {

    private fun pts(vararg coords: Pair<Double, Double>): List<MapPoint> =
        coords.map { (x, y) -> MapPoint(x, y) }

    private fun poly(id: String, owner: String, vararg coords: Pair<Double, Double>): List<MapPolygon> =
        listOf(MapPolygon(id = id, points = pts(*coords), ownerCountryId = owner))

    fun createDefaultWorld(playerCountryId: String = ""): WorldState {
        val countries = listOf(
            // =========================================================
            // CONTINENT 1: VALORIA (West & Northwest) — 7 Countries
            // =========================================================
            Country(
                id = "aurelia",
                name = "Aurelia",
                continent = "Valoria",
                colorHex = 0xFF2563EB,
                labelX = 0.11,
                labelY = 0.31,
                polygons = poly(
                    "p_aurelia", "aurelia",
                    0.05 to 0.24, 0.15 to 0.22, 0.17 to 0.32, 0.14 to 0.39, 0.06 to 0.37
                ),
                neighborIds = listOf("valenmark", "drakonia", "lyria"),
                coastal = true,
                ports = listOf(Port("port_aurelia_1", "Port Aurelis", 2, 220, 0.065, 0.31)),
                areaKm2 = 248_000.0,
                population = 24_500_000L,
                gdp = 1480.0,
                treasury = 16500.0,
                coinName = "Aurels",
                inflationRate = 2.1,
                debt = 800.0,
                taxRate = 18.0,
                budget = BudgetAllocation(22, 17, 16, 18, 15, 12),
                resources = ResourceStock(160.0, 110.0, 105.0, 48.0),
                army = 185, navy = 95, airForce = 68, defence = 110,
                militaryTech = 3, trainingLevel = 4, techLevel = 4,
                infrastructure = 4, education = 4, healthcare = 4, agriculture = 4, industry = 4,
                stability = 80.0, happiness = 76.0, corruption = 12.0, approval = 75.0,
                governmentType = GovernmentType.REPUBLIC
            ),
            Country(
                id = "valenmark",
                name = "Valenmark",
                continent = "Valoria",
                colorHex = 0xFF0EA5E9,
                labelX = 0.16,
                labelY = 0.17,
                polygons = poly(
                    "p_valenmark", "valenmark",
                    0.07 to 0.14, 0.22 to 0.12, 0.25 to 0.21, 0.15 to 0.22, 0.05 to 0.24
                ),
                neighborIds = listOf("aurelia", "drakonia", "kaldor"),
                coastal = true,
                ports = listOf(Port("port_valen_1", "Fjordhaven", 2, 180, 0.11, 0.145)),
                areaKm2 = 212_000.0,
                population = 17_200_000L,
                gdp = 1120.0,
                treasury = 13200.0,
                coinName = "Marks",
                inflationRate = 1.9,
                debt = 500.0,
                taxRate = 17.0,
                budget = BudgetAllocation(20, 18, 18, 16, 15, 13),
                resources = ResourceStock(120.0, 155.0, 95.0, 42.0),
                army = 150, navy = 105, airForce = 55, defence = 115,
                militaryTech = 3, trainingLevel = 4, techLevel = 4,
                infrastructure = 4, education = 4, healthcare = 4, agriculture = 3, industry = 4,
                stability = 82.0, happiness = 78.0, corruption = 10.0, approval = 76.0,
                governmentType = GovernmentType.KINGDOM
            ),
            Country(
                id = "drakonia",
                name = "Drakonia",
                continent = "Valoria",
                colorHex = 0xFFDC2626,
                labelX = 0.21,
                labelY = 0.29,
                polygons = poly(
                    "p_drakonia", "drakonia",
                    0.15 to 0.22, 0.25 to 0.21, 0.28 to 0.30, 0.23 to 0.38, 0.14 to 0.39, 0.17 to 0.32
                ),
                neighborIds = listOf("aurelia", "valenmark", "kaldor", "ostria", "seraphis", "lyria"),
                coastal = false, // Landlocked heartland!
                ports = emptyList(),
                areaKm2 = 275_000.0,
                population = 29_000_000L,
                gdp = 1390.0,
                treasury = 14800.0,
                coinName = "Draks",
                inflationRate = 3.1,
                debt = 1400.0,
                taxRate = 21.0,
                budget = BudgetAllocation(30, 12, 12, 16, 16, 14),
                resources = ResourceStock(140.0, 210.0, 130.0, 52.0),
                army = 250, navy = 0, airForce = 82, defence = 145,
                militaryTech = 4, trainingLevel = 5, techLevel = 3,
                infrastructure = 4, education = 3, healthcare = 3, agriculture = 3, industry = 5,
                stability = 71.0, happiness = 64.0, corruption = 22.0, approval = 63.0,
                governmentType = GovernmentType.MILITARY_GOVERNMENT
            ),
            Country(
                id = "kaldor",
                name = "Kaldor",
                continent = "Valoria",
                colorHex = 0xFFF59E0B,
                labelX = 0.29,
                labelY = 0.20,
                polygons = poly(
                    "p_kaldor", "kaldor",
                    0.22 to 0.12, 0.33 to 0.15, 0.35 to 0.27, 0.28 to 0.30, 0.25 to 0.21
                ),
                neighborIds = listOf("valenmark", "drakonia", "ostria"),
                coastal = false, // Landlocked plateau
                ports = emptyList(),
                areaKm2 = 195_000.0,
                population = 18_400_000L,
                gdp = 960.0,
                treasury = 10900.0,
                coinName = "Kals",
                inflationRate = 2.6,
                debt = 900.0,
                taxRate = 19.0,
                budget = BudgetAllocation(26, 14, 14, 18, 14, 14),
                resources = ResourceStock(110.0, 175.0, 120.0, 65.0),
                army = 190, navy = 0, airForce = 54, defence = 110,
                militaryTech = 3, trainingLevel = 4, techLevel = 3,
                infrastructure = 3, education = 3, healthcare = 3, agriculture = 3, industry = 4,
                stability = 74.0, happiness = 68.0, corruption = 19.0, approval = 67.0,
                governmentType = GovernmentType.EMPIRE
            ),
            Country(
                id = "ostria",
                name = "Ostria",
                continent = "Valoria",
                colorHex = 0xFF8B5CF6,
                labelX = 0.32,
                labelY = 0.34,
                polygons = poly(
                    "p_ostria", "ostria",
                    0.28 to 0.30, 0.35 to 0.27, 0.38 to 0.36, 0.31 to 0.42, 0.23 to 0.38
                ),
                neighborIds = listOf("kaldor", "drakonia", "seraphis"),
                coastal = true,
                ports = listOf(Port("port_ostria_1", "Straitgate", 1, 140, 0.365, 0.34)),
                areaKm2 = 162_000.0,
                population = 15_100_000L,
                gdp = 1040.0,
                treasury = 11800.0,
                coinName = "Ostins",
                inflationRate = 2.2,
                debt = 600.0,
                taxRate = 17.5,
                budget = BudgetAllocation(21, 18, 16, 17, 16, 12),
                resources = ResourceStock(115.0, 120.0, 95.0, 40.0),
                army = 145, navy = 75, airForce = 60, defence = 105,
                militaryTech = 3, trainingLevel = 4, techLevel = 4,
                infrastructure = 4, education = 4, healthcare = 4, agriculture = 3, industry = 4,
                stability = 79.0, happiness = 75.0, corruption = 14.0, approval = 74.0,
                governmentType = GovernmentType.KINGDOM
            ),
            Country(
                id = "lyria",
                name = "Lyria",
                continent = "Valoria",
                colorHex = 0xFF10B981,
                labelX = 0.12,
                labelY = 0.43,
                polygons = poly(
                    "p_lyria", "lyria",
                    0.06 to 0.37, 0.14 to 0.39, 0.19 to 0.47, 0.11 to 0.49, 0.05 to 0.44
                ),
                neighborIds = listOf("aurelia", "drakonia", "seraphis"),
                coastal = true,
                ports = listOf(Port("port_lyria_1", "Emerald Bay", 2, 175, 0.075, 0.45)),
                areaKm2 = 145_000.0,
                population = 14_300_000L,
                gdp = 890.0,
                treasury = 10400.0,
                coinName = "Lyrs",
                inflationRate = 2.0,
                debt = 450.0,
                taxRate = 16.5,
                budget = BudgetAllocation(18, 19, 18, 18, 15, 12),
                resources = ResourceStock(185.0, 75.0, 80.0, 32.0),
                army = 120, navy = 85, airForce = 45, defence = 85,
                militaryTech = 3, trainingLevel = 3, techLevel = 3,
                infrastructure = 4, education = 4, healthcare = 4, agriculture = 5, industry = 3,
                stability = 83.0, happiness = 81.0, corruption = 11.0, approval = 79.0,
                governmentType = GovernmentType.DEMOCRACY
            ),
            Country(
                id = "seraphis",
                name = "Seraphis",
                continent = "Valoria",
                colorHex = 0xFFEC4899,
                labelX = 0.24,
                labelY = 0.44,
                polygons = poly(
                    "p_seraphis", "seraphis",
                    0.14 to 0.39, 0.23 to 0.38, 0.31 to 0.42, 0.28 to 0.49, 0.19 to 0.47
                ),
                neighborIds = listOf("lyria", "drakonia", "ostria"),
                coastal = true,
                ports = listOf(Port("port_seraphis_1", "Seraph Harbor", 1, 150, 0.25, 0.475)),
                areaKm2 = 168_000.0,
                population = 16_800_000L,
                gdp = 980.0,
                treasury = 11200.0,
                coinName = "Seras",
                inflationRate = 2.3,
                debt = 600.0,
                taxRate = 17.0,
                budget = BudgetAllocation(19, 18, 18, 18, 15, 12),
                resources = ResourceStock(170.0, 95.0, 90.0, 38.0),
                army = 135, navy = 78, airForce = 52, defence = 95,
                militaryTech = 3, trainingLevel = 3, techLevel = 4,
                infrastructure = 4, education = 4, healthcare = 4, agriculture = 4, industry = 3,
                stability = 80.0, happiness = 77.0, corruption = 13.0, approval = 75.0,
                governmentType = GovernmentType.REPUBLIC
            ),

            // =========================================================
            // CONTINENT 2: SOLARA (Southwest & South) — 6 Countries
            // =========================================================
            Country(
                id = "miranda",
                name = "Miranda",
                continent = "Solara",
                colorHex = 0xFF06B6D4,
                labelX = 0.11,
                labelY = 0.65,
                polygons = poly(
                    "p_miranda", "miranda",
                    0.06 to 0.59, 0.16 to 0.58, 0.18 to 0.70, 0.10 to 0.73, 0.05 to 0.67
                ),
                neighborIds = listOf("solaria", "zaphyra"),
                coastal = true,
                ports = listOf(Port("port_miranda_1", "Miramar Quay", 2, 165, 0.07, 0.65)),
                areaKm2 = 184_000.0,
                population = 15_900_000L,
                gdp = 940.0,
                treasury = 10600.0,
                coinName = "Miras",
                inflationRate = 2.0,
                debt = 400.0,
                taxRate = 17.0,
                budget = BudgetAllocation(19, 19, 18, 17, 15, 12),
                resources = ResourceStock(150.0, 90.0, 110.0, 35.0),
                army = 130, navy = 88, airForce = 48, defence = 92,
                militaryTech = 3, trainingLevel = 3, techLevel = 4,
                infrastructure = 4, education = 4, healthcare = 4, agriculture = 4, industry = 3,
                stability = 81.0, happiness = 79.0, corruption = 11.0, approval = 77.0,
                governmentType = GovernmentType.DEMOCRACY
            ),
            Country(
                id = "solaria",
                name = "Solaria",
                continent = "Solara",
                colorHex = 0xFFEAB308,
                labelX = 0.22,
                labelY = 0.61,
                polygons = poly(
                    "p_solaria", "solaria",
                    0.16 to 0.58, 0.28 to 0.56, 0.30 to 0.66, 0.18 to 0.70
                ),
                neighborIds = listOf("miranda", "zaphyra", "tarkon", "balthor"),
                coastal = true,
                ports = listOf(Port("port_solaria_1", "Sunport", 2, 200, 0.22, 0.57)),
                areaKm2 = 238_000.0,
                population = 22_400_000L,
                gdp = 1320.0,
                treasury = 15400.0,
                coinName = "Sols",
                inflationRate = 2.4,
                debt = 700.0,
                taxRate = 18.5,
                budget = BudgetAllocation(24, 15, 15, 18, 14, 14),
                resources = ResourceStock(190.0, 115.0, 140.0, 58.0),
                army = 180, navy = 90, airForce = 62, defence = 105,
                militaryTech = 3, trainingLevel = 4, techLevel = 3,
                infrastructure = 4, education = 3, healthcare = 3, agriculture = 5, industry = 4,
                stability = 76.0, happiness = 72.0, corruption = 17.0, approval = 71.0,
                governmentType = GovernmentType.EMPIRE
            ),
            Country(
                id = "zaphyra",
                name = "Zaphyra",
                continent = "Solara",
                colorHex = 0xFFF97316,
                labelX = 0.18,
                labelY = 0.75,
                polygons = poly(
                    "p_zaphyra", "zaphyra",
                    0.10 to 0.73, 0.18 to 0.70, 0.28 to 0.73, 0.25 to 0.82, 0.12 to 0.81
                ),
                neighborIds = listOf("miranda", "solaria", "balthor", "veridia"),
                coastal = false, // Landlocked oasis kingdom
                ports = emptyList(),
                areaKm2 = 205_000.0,
                population = 13_800_000L,
                gdp = 1080.0,
                treasury = 14100.0,
                coinName = "Zaphs",
                inflationRate = 2.8,
                debt = 350.0,
                taxRate = 16.0,
                budget = BudgetAllocation(23, 15, 16, 18, 14, 14),
                resources = ResourceStock(95.0, 110.0, 240.0, 44.0),
                army = 160, navy = 0, airForce = 65, defence = 100,
                militaryTech = 3, trainingLevel = 4, techLevel = 3,
                infrastructure = 3, education = 3, healthcare = 3, agriculture = 2, industry = 4,
                stability = 75.0, happiness = 71.0, corruption = 18.0, approval = 70.0,
                governmentType = GovernmentType.KINGDOM
            ),
            Country(
                id = "tarkon",
                name = "Tarkon",
                continent = "Solara",
                colorHex = 0xFF14B8A6,
                labelX = 0.34,
                labelY = 0.63,
                polygons = poly(
                    "p_tarkon", "tarkon",
                    0.28 to 0.56, 0.39 to 0.59, 0.40 to 0.69, 0.30 to 0.66
                ),
                neighborIds = listOf("solaria", "balthor"),
                coastal = true,
                ports = listOf(Port("port_tarkon_1", "Delta Wharf", 2, 185, 0.385, 0.63)),
                areaKm2 = 174_000.0,
                population = 18_100_000L,
                gdp = 1060.0,
                treasury = 11900.0,
                coinName = "Tarks",
                inflationRate = 2.2,
                debt = 550.0,
                taxRate = 17.5,
                budget = BudgetAllocation(21, 17, 16, 19, 14, 13),
                resources = ResourceStock(165.0, 105.0, 115.0, 40.0),
                army = 148, navy = 88, airForce = 50, defence = 95,
                militaryTech = 3, trainingLevel = 3, techLevel = 4,
                infrastructure = 4, education = 4, healthcare = 3, agriculture = 4, industry = 4,
                stability = 78.0, happiness = 74.0, corruption = 14.0, approval = 73.0,
                governmentType = GovernmentType.REPUBLIC
            ),
            Country(
                id = "balthor",
                name = "Balthor",
                continent = "Solara",
                colorHex = 0xFF6366F1,
                labelX = 0.31,
                labelY = 0.74,
                polygons = poly(
                    "p_balthor", "balthor",
                    0.18 to 0.70, 0.30 to 0.66, 0.40 to 0.69, 0.37 to 0.80, 0.28 to 0.73
                ),
                neighborIds = listOf("solaria", "tarkon", "zaphyra", "veridia"),
                coastal = false, // Landlocked industrial highlands
                ports = emptyList(),
                areaKm2 = 188_000.0,
                population = 16_500_000L,
                gdp = 990.0,
                treasury = 10500.0,
                coinName = "Balts",
                inflationRate = 3.0,
                debt = 1100.0,
                taxRate = 20.0,
                budget = BudgetAllocation(28, 13, 13, 17, 15, 14),
                resources = ResourceStock(110.0, 195.0, 135.0, 62.0),
                army = 210, navy = 0, airForce = 58, defence = 130,
                militaryTech = 3, trainingLevel = 4, techLevel = 3,
                infrastructure = 3, education = 3, healthcare = 3, agriculture = 3, industry = 5,
                stability = 70.0, happiness = 63.0, corruption = 21.0, approval = 62.0,
                governmentType = GovernmentType.MILITARY_GOVERNMENT
            ),
            Country(
                id = "veridia",
                name = "Veridia",
                continent = "Solara",
                colorHex = 0xFF22C55E,
                labelX = 0.26,
                labelY = 0.85,
                polygons = poly(
                    "p_veridia", "veridia",
                    0.12 to 0.81, 0.25 to 0.82, 0.28 to 0.73, 0.37 to 0.80, 0.34 to 0.90, 0.16 to 0.89
                ),
                neighborIds = listOf("zaphyra", "balthor"),
                coastal = true,
                ports = listOf(Port("port_veridia_1", "Canopy Port", 1, 145, 0.26, 0.89)),
                areaKm2 = 220_000.0,
                population = 20_100_000L,
                gdp = 1020.0,
                treasury = 11400.0,
                coinName = "Verids",
                inflationRate = 2.1,
                debt = 500.0,
                taxRate = 16.5,
                budget = BudgetAllocation(18, 18, 19, 18, 15, 12),
                resources = ResourceStock(230.0, 85.0, 95.0, 74.0),
                army = 138, navy = 72, airForce = 44, defence = 90,
                militaryTech = 3, trainingLevel = 3, techLevel = 3,
                infrastructure = 3, education = 4, healthcare = 4, agriculture = 5, industry = 3,
                stability = 80.0, happiness = 79.0, corruption = 13.0, approval = 77.0,
                governmentType = GovernmentType.REPUBLIC
            ),

            // =========================================================
            // CONTINENT 3: KAELTHAR (East & Northeast) — 7 Countries
            // =========================================================
            Country(
                id = "taloria",
                name = "Taloria",
                continent = "Kaelthar",
                colorHex = 0xFF3B82F6,
                labelX = 0.65,
                labelY = 0.34,
                polygons = poly(
                    "p_taloria", "taloria",
                    0.59 to 0.28, 0.70 to 0.27, 0.72 to 0.40, 0.62 to 0.42, 0.58 to 0.35
                ),
                neighborIds = listOf("arvand", "kharis", "kaelthar"),
                coastal = true,
                ports = listOf(Port("port_taloria_1", "Westchannel Pier", 2, 195, 0.595, 0.35)),
                areaKm2 = 192_000.0,
                population = 19_200_000L,
                gdp = 1180.0,
                treasury = 13600.0,
                coinName = "Talors",
                inflationRate = 2.0,
                debt = 550.0,
                taxRate = 17.5,
                budget = BudgetAllocation(20, 18, 17, 18, 15, 12),
                resources = ResourceStock(155.0, 115.0, 100.0, 42.0),
                army = 155, navy = 96, airForce = 56, defence = 100,
                militaryTech = 3, trainingLevel = 4, techLevel = 4,
                infrastructure = 4, education = 4, healthcare = 4, agriculture = 4, industry = 4,
                stability = 81.0, happiness = 77.0, corruption = 12.0, approval = 75.0,
                governmentType = GovernmentType.REPUBLIC
            ),
            Country(
                id = "arvand",
                name = "Arvand",
                continent = "Kaelthar",
                colorHex = 0xFFEF4444,
                labelX = 0.71,
                labelY = 0.21,
                polygons = poly(
                    "p_arvand", "arvand",
                    0.61 to 0.16, 0.79 to 0.15, 0.81 to 0.26, 0.70 to 0.27, 0.59 to 0.28
                ),
                neighborIds = listOf("taloria", "kharis", "voryn"),
                coastal = true,
                ports = listOf(Port("port_arvand_1", "Frostbay", 1, 130, 0.65, 0.165)),
                areaKm2 = 290_000.0,
                population = 21_500_000L,
                gdp = 1210.0,
                treasury = 12800.0,
                coinName = "Arvs",
                inflationRate = 2.9,
                debt = 1200.0,
                taxRate = 20.0,
                budget = BudgetAllocation(29, 13, 13, 16, 15, 14),
                resources = ResourceStock(120.0, 180.0, 210.0, 50.0),
                army = 235, navy = 55, airForce = 74, defence = 135,
                militaryTech = 3, trainingLevel = 4, techLevel = 3,
                infrastructure = 3, education = 3, healthcare = 3, agriculture = 3, industry = 4,
                stability = 72.0, happiness = 65.0, corruption = 21.0, approval = 64.0,
                governmentType = GovernmentType.MILITARY_GOVERNMENT
            ),
            Country(
                id = "kharis",
                name = "Kharis",
                continent = "Kaelthar",
                colorHex = 0xFFD97706,
                labelX = 0.77,
                labelY = 0.33,
                polygons = poly(
                    "p_kharis", "kharis",
                    0.70 to 0.27, 0.81 to 0.26, 0.85 to 0.36, 0.78 to 0.41, 0.72 to 0.40
                ),
                neighborIds = listOf("arvand", "taloria", "kaelthar", "zendar", "ryujin", "voryn"),
                coastal = false, // Landlocked eastern crossroads
                ports = emptyList(),
                areaKm2 = 210_000.0,
                population = 19_800_000L,
                gdp = 1040.0,
                treasury = 11500.0,
                coinName = "Khars",
                inflationRate = 2.5,
                debt = 700.0,
                taxRate = 18.0,
                budget = BudgetAllocation(24, 15, 15, 18, 14, 14),
                resources = ResourceStock(145.0, 160.0, 125.0, 54.0),
                army = 185, navy = 0, airForce = 56, defence = 115,
                militaryTech = 3, trainingLevel = 4, techLevel = 3,
                infrastructure = 3, education = 3, healthcare = 3, agriculture = 4, industry = 4,
                stability = 75.0, happiness = 70.0, corruption = 18.0, approval = 69.0,
                governmentType = GovernmentType.KINGDOM
            ),
            Country(
                id = "voryn",
                name = "Voryn",
                continent = "Kaelthar",
                colorHex = 0xFF7C3AED,
                labelX = 0.86,
                labelY = 0.22,
                polygons = poly(
                    "p_voryn", "voryn",
                    0.79 to 0.15, 0.91 to 0.17, 0.92 to 0.29, 0.81 to 0.26
                ),
                neighborIds = listOf("arvand", "kharis", "ryujin"),
                coastal = false, // Landlocked northeast mineral basin
                ports = emptyList(),
                areaKm2 = 176_000.0,
                population = 13_900_000L,
                gdp = 870.0,
                treasury = 9800.0,
                coinName = "Vors",
                inflationRate = 2.3,
                debt = 480.0,
                taxRate = 17.0,
                budget = BudgetAllocation(21, 17, 16, 17, 16, 13),
                resources = ResourceStock(105.0, 185.0, 115.0, 88.0),
                army = 148, navy = 0, airForce = 52, defence = 102,
                militaryTech = 3, trainingLevel = 3, techLevel = 4,
                infrastructure = 3, education = 4, healthcare = 3, agriculture = 3, industry = 4,
                stability = 77.0, happiness = 73.0, corruption = 15.0, approval = 72.0,
                governmentType = GovernmentType.REPUBLIC
            ),
            Country(
                id = "ryujin",
                name = "Ryujin",
                continent = "Kaelthar",
                colorHex = 0xFFF43F5E,
                labelX = 0.90,
                labelY = 0.35,
                polygons = poly(
                    "p_ryujin", "ryujin",
                    0.81 to 0.26, 0.92 to 0.29, 0.95 to 0.40, 0.87 to 0.43, 0.85 to 0.36
                ),
                neighborIds = listOf("voryn", "kharis", "zendar"),
                coastal = true,
                ports = listOf(Port("port_ryujin_1", "Sunrise Harbor", 3, 250, 0.935, 0.35)),
                areaKm2 = 165_000.0,
                population = 21_000_000L,
                gdp = 1560.0,
                treasury = 17400.0,
                coinName = "Ryus",
                inflationRate = 1.6,
                debt = 600.0,
                taxRate = 17.5,
                budget = BudgetAllocation(21, 19, 17, 16, 17, 10),
                resources = ResourceStock(130.0, 120.0, 105.0, 78.0),
                army = 165, navy = 110, airForce = 95, defence = 120,
                militaryTech = 5, trainingLevel = 4, techLevel = 5,
                infrastructure = 5, education = 5, healthcare = 5, agriculture = 3, industry = 5,
                stability = 85.0, happiness = 82.0, corruption = 9.0, approval = 81.0,
                governmentType = GovernmentType.DEMOCRACY
            ),
            Country(
                id = "kaelthar",
                name = "Kaelthar",
                continent = "Kaelthar",
                colorHex = 0xFFB45309,
                labelX = 0.70,
                labelY = 0.47,
                polygons = poly(
                    "p_kaelthar", "kaelthar",
                    0.62 to 0.42, 0.72 to 0.40, 0.78 to 0.41, 0.79 to 0.54, 0.65 to 0.53
                ),
                neighborIds = listOf("taloria", "kharis", "zendar"),
                coastal = true,
                ports = listOf(Port("port_kaelthar_1", "Grandhaven", 2, 210, 0.64, 0.49)),
                areaKm2 = 264_000.0,
                population = 32_500_000L,
                gdp = 1520.0,
                treasury = 16800.0,
                coinName = "Kaels",
                inflationRate = 2.5,
                debt = 950.0,
                taxRate = 19.0,
                budget = BudgetAllocation(25, 15, 14, 18, 14, 14),
                resources = ResourceStock(210.0, 165.0, 145.0, 52.0),
                army = 240, navy = 86, airForce = 76, defence = 130,
                militaryTech = 4, trainingLevel = 4, techLevel = 4,
                infrastructure = 4, education = 3, healthcare = 3, agriculture = 4, industry = 5,
                stability = 76.0, happiness = 71.0, corruption = 18.0, approval = 70.0,
                governmentType = GovernmentType.EMPIRE
            ),
            Country(
                id = "zendar",
                name = "Zendar",
                continent = "Kaelthar",
                colorHex = 0xFF84CC16,
                labelX = 0.85,
                labelY = 0.48,
                polygons = poly(
                    "p_zendar", "zendar",
                    0.78 to 0.41, 0.85 to 0.36, 0.87 to 0.43, 0.93 to 0.48, 0.86 to 0.56, 0.79 to 0.54
                ),
                neighborIds = listOf("kharis", "ryujin", "kaelthar"),
                coastal = true,
                ports = listOf(Port("port_zendar_1", "Zenith Port", 2, 175, 0.91, 0.50)),
                areaKm2 = 182_000.0,
                population = 17_600_000L,
                gdp = 1090.0,
                treasury = 12300.0,
                coinName = "Zens",
                inflationRate = 2.1,
                debt = 520.0,
                taxRate = 17.0,
                budget = BudgetAllocation(21, 17, 17, 18, 15, 12),
                resources = ResourceStock(165.0, 115.0, 110.0, 46.0),
                army = 152, navy = 84, airForce = 56, defence = 98,
                militaryTech = 3, trainingLevel = 3, techLevel = 4,
                infrastructure = 4, education = 4, healthcare = 4, agriculture = 4, industry = 4,
                stability = 79.0, happiness = 76.0, corruption = 14.0, approval = 75.0,
                governmentType = GovernmentType.KINGDOM
            ),

            // =========================================================
            // CONTINENT 4: NORDHEIM (Polar North) — 3 Countries
            // =========================================================
            Country(
                id = "nordheim",
                name = "Nordheim",
                continent = "Nordheim",
                colorHex = 0xFF38BDF8,
                labelX = 0.39,
                labelY = 0.08,
                polygons = poly(
                    "p_nordheim", "nordheim",
                    0.31 to 0.05, 0.44 to 0.04, 0.45 to 0.12, 0.34 to 0.12
                ),
                neighborIds = listOf("frostgard"),
                coastal = true,
                ports = listOf(Port("port_nord_1", "Icebreaker Bay", 2, 160, 0.35, 0.11)),
                areaKm2 = 178_000.0,
                population = 10_800_000L,
                gdp = 860.0,
                treasury = 10200.0,
                coinName = "Nords",
                inflationRate = 1.8,
                debt = 320.0,
                taxRate = 16.5,
                budget = BudgetAllocation(22, 18, 18, 16, 15, 11),
                resources = ResourceStock(100.0, 145.0, 160.0, 45.0),
                army = 128, navy = 92, airForce = 48, defence = 120,
                militaryTech = 3, trainingLevel = 4, techLevel = 4,
                infrastructure = 3, education = 4, healthcare = 4, agriculture = 2, industry = 4,
                stability = 83.0, happiness = 80.0, corruption = 10.0, approval = 79.0,
                governmentType = GovernmentType.KINGDOM
            ),
            Country(
                id = "frostgard",
                name = "Frostgard",
                continent = "Nordheim",
                colorHex = 0xFF818CF8,
                labelX = 0.51,
                labelY = 0.08,
                polygons = poly(
                    "p_frostgard", "frostgard",
                    0.44 to 0.04, 0.58 to 0.05, 0.57 to 0.12, 0.45 to 0.12
                ),
                neighborIds = listOf("nordheim", "skaldia"),
                coastal = true,
                ports = listOf(Port("port_frost_1", "Glacier Sound", 1, 135, 0.51, 0.115)),
                areaKm2 = 164_000.0,
                population = 9_600_000L,
                gdp = 790.0,
                treasury = 9400.0,
                coinName = "Frosts",
                inflationRate = 1.9,
                debt = 300.0,
                taxRate = 16.0,
                budget = BudgetAllocation(19, 19, 19, 16, 16, 11),
                resources = ResourceStock(95.0, 135.0, 145.0, 55.0),
                army = 115, navy = 82, airForce = 45, defence = 105,
                militaryTech = 3, trainingLevel = 4, techLevel = 4,
                infrastructure = 3, education = 4, healthcare = 4, agriculture = 2, industry = 3,
                stability = 84.0, happiness = 81.0, corruption = 10.0, approval = 80.0,
                governmentType = GovernmentType.REPUBLIC
            ),
            Country(
                id = "skaldia",
                name = "Skaldia",
                continent = "Nordheim",
                colorHex = 0xFF2DD4BF,
                labelX = 0.65,
                labelY = 0.08,
                polygons = poly(
                    "p_skaldia", "skaldia",
                    0.58 to 0.05, 0.72 to 0.06, 0.70 to 0.12, 0.57 to 0.12
                ),
                neighborIds = listOf("frostgard"),
                coastal = true,
                ports = listOf(Port("port_skaldia_1", "Aurora Anchorage", 2, 165, 0.67, 0.11)),
                areaKm2 = 172_000.0,
                population = 11_200_000L,
                gdp = 910.0,
                treasury = 10800.0,
                coinName = "Skals",
                inflationRate = 1.7,
                debt = 280.0,
                taxRate = 16.5,
                budget = BudgetAllocation(19, 19, 19, 16, 16, 11),
                resources = ResourceStock(105.0, 130.0, 185.0, 48.0),
                army = 120, navy = 94, airForce = 50, defence = 108,
                militaryTech = 4, trainingLevel = 4, techLevel = 4,
                infrastructure = 4, education = 4, healthcare = 4, agriculture = 2, industry = 4,
                stability = 85.0, happiness = 82.0, corruption = 9.0, approval = 81.0,
                governmentType = GovernmentType.DEMOCRACY
            ),

            // =========================================================
            // ARCHIPELAGO 1: ELDORA ISLES (Central Sea) — 3 Island Nations
            // =========================================================
            Country(
                id = "thalassia",
                name = "Thalassia",
                continent = "Eldora Isles",
                colorHex = 0xFF0284C7,
                labelX = 0.47,
                labelY = 0.25,
                polygons = poly(
                    "p_thalassia", "thalassia",
                    0.43 to 0.21, 0.51 to 0.20, 0.53 to 0.27, 0.45 to 0.29, 0.42 to 0.25
                ),
                neighborIds = emptyList(), // Island fortress
                coastal = true,
                ports = listOf(Port("port_thal_1", "Trident Citadel", 3, 240, 0.48, 0.28)),
                areaKm2 = 96_000.0,
                population = 9_400_000L,
                gdp = 890.0,
                treasury = 11500.0,
                coinName = "Thals",
                inflationRate = 1.8,
                debt = 250.0,
                taxRate = 17.0,
                budget = BudgetAllocation(25, 16, 16, 17, 15, 11),
                resources = ResourceStock(120.0, 95.0, 90.0, 36.0),
                army = 105, navy = 145, airForce = 58, defence = 118,
                militaryTech = 4, trainingLevel = 4, techLevel = 4,
                infrastructure = 4, education = 4, healthcare = 4, agriculture = 3, industry = 3,
                stability = 82.0, happiness = 78.0, corruption = 11.0, approval = 77.0,
                governmentType = GovernmentType.KINGDOM
            ),
            Country(
                id = "eldora",
                name = "Eldora",
                continent = "Eldora Isles",
                colorHex = 0xFFA855F7,
                labelX = 0.49,
                labelY = 0.42,
                polygons = poly(
                    "p_eldora", "eldora",
                    0.44 to 0.37, 0.54 to 0.38, 0.55 to 0.46, 0.46 to 0.47, 0.43 to 0.42
                ),
                neighborIds = emptyList(), // Central maritime trade hub
                coastal = true,
                ports = listOf(Port("port_eldora_1", "Golden Crossroads", 3, 280, 0.49, 0.46)),
                areaKm2 = 112_000.0,
                population = 12_900_000L,
                gdp = 1350.0,
                treasury = 18200.0,
                coinName = "Eldors",
                inflationRate = 1.5,
                debt = 200.0,
                taxRate = 16.0,
                budget = BudgetAllocation(18, 19, 18, 18, 17, 10),
                resources = ResourceStock(135.0, 85.0, 100.0, 66.0),
                army = 112, navy = 152, airForce = 68, defence = 110,
                militaryTech = 4, trainingLevel = 4, techLevel = 5,
                infrastructure = 5, education = 5, healthcare = 4, agriculture = 3, industry = 4,
                stability = 86.0, happiness = 84.0, corruption = 8.0, approval = 83.0,
                governmentType = GovernmentType.REPUBLIC
            ),
            Country(
                id = "coralia",
                name = "Coralia",
                continent = "Eldora Isles",
                colorHex = 0xFFFB7185,
                labelX = 0.49,
                labelY = 0.57,
                polygons = poly(
                    "p_coralia", "coralia",
                    0.45 to 0.53, 0.53 to 0.54, 0.54 to 0.61, 0.46 to 0.62
                ),
                neighborIds = emptyList(), // Island
                coastal = true,
                ports = listOf(Port("port_coralia_1", "Reef Haven", 2, 190, 0.495, 0.60)),
                areaKm2 = 88_000.0,
                population = 8_900_000L,
                gdp = 810.0,
                treasury = 9800.0,
                coinName = "Corals",
                inflationRate = 1.9,
                debt = 300.0,
                taxRate = 16.0,
                budget = BudgetAllocation(17, 20, 19, 17, 16, 11),
                resources = ResourceStock(145.0, 65.0, 85.0, 44.0),
                army = 92, navy = 118, airForce = 44, defence = 86,
                militaryTech = 3, trainingLevel = 3, techLevel = 4,
                infrastructure = 4, education = 4, healthcare = 4, agriculture = 4, industry = 3,
                stability = 84.0, happiness = 83.0, corruption = 10.0, approval = 81.0,
                governmentType = GovernmentType.DEMOCRACY
            ),

            // =========================================================
            // ARCHIPELAGO 2: VERIDIAN ATOLLS (Southeast Ocean) — 2 Island Nations
            // =========================================================
            Country(
                id = "azuria",
                name = "Azuria",
                continent = "Veridian Atolls",
                colorHex = 0xFF22D3EE,
                labelX = 0.68,
                labelY = 0.71,
                polygons = poly(
                    "p_azuria", "azuria",
                    0.62 to 0.66, 0.74 to 0.67, 0.75 to 0.76, 0.64 to 0.77
                ),
                neighborIds = emptyList(),
                coastal = true,
                ports = listOf(Port("port_azuria_1", "Azure Lagoon", 2, 210, 0.69, 0.75)),
                areaKm2 = 124_000.0,
                population = 12_400_000L,
                gdp = 1020.0,
                treasury = 12600.0,
                coinName = "Azurs",
                inflationRate = 1.8,
                debt = 380.0,
                taxRate = 16.5,
                budget = BudgetAllocation(19, 18, 18, 18, 16, 11),
                resources = ResourceStock(165.0, 80.0, 105.0, 82.0),
                army = 110, navy = 132, airForce = 55, defence = 95,
                militaryTech = 4, trainingLevel = 4, techLevel = 4,
                infrastructure = 4, education = 4, healthcare = 4, agriculture = 4, industry = 4,
                stability = 83.0, happiness = 81.0, corruption = 11.0, approval = 80.0,
                governmentType = GovernmentType.REPUBLIC
            ),
            Country(
                id = "nyxara",
                name = "Nyxara",
                continent = "Veridian Atolls",
                colorHex = 0xFFC026D3,
                labelX = 0.86,
                labelY = 0.76,
                polygons = poly(
                    "p_nyxara", "nyxara",
                    0.80 to 0.70, 0.92 to 0.71, 0.94 to 0.82, 0.82 to 0.84, 0.79 to 0.77
                ),
                neighborIds = emptyList(),
                coastal = true,
                ports = listOf(Port("port_nyxara_1", "Obsidian Harbor", 2, 200, 0.85, 0.82)),
                areaKm2 = 138_000.0,
                population = 14_700_000L,
                gdp = 1190.0,
                treasury = 13900.0,
                coinName = "Nyx",
                inflationRate = 2.2,
                debt = 540.0,
                taxRate = 18.5,
                budget = BudgetAllocation(25, 16, 15, 17, 16, 11),
                resources = ResourceStock(115.0, 140.0, 155.0, 96.0),
                army = 145, navy = 138, airForce = 72, defence = 115,
                militaryTech = 4, trainingLevel = 4, techLevel = 5,
                infrastructure = 4, education = 4, healthcare = 4, agriculture = 3, industry = 5,
                stability = 78.0, happiness = 73.0, corruption = 15.0, approval = 72.0,
                governmentType = GovernmentType.EMPIRE
            )
        ).map { c ->
            c.copy(playerControlled = c.id == playerCountryId)
        }

        val countryMap = countries.associateBy { it.id }

        // Seed diverse starting diplomatic relations (Allies, Friends, Rivals, Trade Pacts)
        val initialRelations = mutableMapOf<String, DiplomaticRelation>()
        fun addRel(a: String, b: String, score: Int, status: RelationStatus, alliance: Boolean = false, trade: Boolean = false, nap: Boolean = false) {
            val (cA, cB) = if (a <= b) a to b else b to a
            initialRelations["${cA}__${cB}"] = DiplomaticRelation(
                countryA = cA,
                countryB = cB,
                score = score,
                status = status,
                alliance = alliance,
                tradeAgreement = trade,
                nonAggressionPact = nap
            )
        }

        addRel("aurelia", "lyria", 72, RelationStatus.ALLY, alliance = true, trade = true, nap = true)
        addRel("aurelia", "eldora", 64, RelationStatus.FRIEND, trade = true, nap = true)
        addRel("aurelia", "drakonia", -42, RelationStatus.RIVAL)
        addRel("valenmark", "nordheim", 70, RelationStatus.ALLY, alliance = true, trade = true)
        addRel("solaria", "miranda", 58, RelationStatus.FRIEND, trade = true)
        addRel("solaria", "balthor", -38, RelationStatus.RIVAL)
        addRel("ryujin", "azuria", 75, RelationStatus.ALLY, alliance = true, trade = true, nap = true)
        addRel("kaelthar", "kharis", 66, RelationStatus.ALLY, alliance = true, trade = true)
        addRel("kaelthar", "taloria", -32, RelationStatus.RIVAL)
        addRel("thalassia", "coralia", 60, RelationStatus.FRIEND, trade = true)
        addRel("arvand", "voryn", 54, RelationStatus.FRIEND, nap = true)

        val alliances = listOf(
            Alliance("all_valoria", "Western Maritime League", listOf("aurelia", "lyria", "eldora"), "aurelia", 1),
            Alliance("all_north", "Northern Crown Pact", listOf("valenmark", "nordheim"), "valenmark", 1),
            Alliance("all_east", "Eastern Concordat", listOf("kaelthar", "kharis"), "kaelthar", 1),
            Alliance("all_pacific", "Azure Horizon Union", listOf("ryujin", "azuria"), "ryujin", 1)
        )

        val tradeRoutes = listOf(
            TradeRoute("tr_1", "aurelia", "eldora", "Manufactured Goods", 140.0, maritime = true),
            TradeRoute("tr_2", "aurelia", "lyria", "Food & Timber", 95.0, maritime = false),
            TradeRoute("tr_3", "valenmark", "nordheim", "Iron Ore", 110.0, maritime = true),
            TradeRoute("tr_4", "ryujin", "azuria", "Rare Minerals", 160.0, maritime = true),
            TradeRoute("tr_5", "kaelthar", "kharis", "Energy & Steel", 125.0, maritime = false),
            TradeRoute("tr_6", "solaria", "miranda", "Grain & Gold", 105.0, maritime = false)
        )

        val territories = TerritoryBuilder.buildTerritoriesForCountries(countryMap)

        val welcomeEvent = WorldEvent(
            id = "evt_dawn",
            day = 1,
            category = EventCategory.DIPLOMATIC_EVENT,
            targetCountryId = playerCountryId,
            titleEn = "Dawn of a New Sovereign Era",
            titleBn = "নতুন সার্বভৌম যুগের সূচনা",
            descriptionEn = "Your council awaits orders. Strengthen your economy, secure maritime ports, and forge alliances across Aethelgardia.",
            descriptionBn = "আপনার মন্ত্রিসভা নির্দেশের অপেক্ষায়। অর্থনীতি শক্তিশালী করুন, বন্দর গড়ে তুলুন এবং মিত্রতা স্থাপন করুন।",
            resolved = true
        )

        return WorldState(
            worldName = "Aethelgardia",
            tickDay = 1,
            speed = SimulationSpeed.PAUSED,
            playerCountryId = playerCountryId,
            campaignStarted = playerCountryId.isNotBlank() && countryMap.containsKey(playerCountryId),
            countries = countryMap,
            territories = territories,
            relations = initialRelations,
            alliances = alliances,
            tradeRoutes = tradeRoutes,
            wars = emptyList(),
            upgradeQueue = emptyList(),
            events = if (playerCountryId.isNotBlank()) listOf(welcomeEvent) else emptyList()
        )
    }
}
