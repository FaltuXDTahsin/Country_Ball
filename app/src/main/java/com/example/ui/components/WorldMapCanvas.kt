package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.OceanDark
import com.example.ui.theme.OceanGridDark
import com.example.ui.theme.OceanGridLight
import com.example.ui.theme.OceanLight
import kotlin.math.hypot

@Composable
fun WorldMapCanvas(
    world: WorldState,
    selectedCountryId: String?,
    mapMode: MapMode,
    themeMode: ThemeMode,
    onSelectCountry: (String?) -> Unit,
    modifier: Modifier = Modifier,
    selectedTerritoryId: String? = null,
    onSelectRegion: ((countryId: String?, territoryId: String?) -> Unit)? = null,
    editorMode: Boolean = false,
    onEditorCanvasTap: ((Double, Double) -> Unit)? = null
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val oceanColor = if (isDark) OceanDark else OceanLight
    val gridColor = if (isDark) OceanGridDark else OceanGridLight
    val labelTextColor = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val labelBgColor = if (isDark) Color(0xAA0B111A) else Color(0xC0FFFFFF)

    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    val textMeasurer = rememberTextMeasurer()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(oceanColor)
    ) {
        val canvasWidth = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val canvasHeight = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        val mapAspect = 1.6f
        val baseWidth: Float
        val baseHeight: Float
        if (canvasWidth / canvasHeight > mapAspect) {
            baseHeight = canvasHeight * 0.94f
            baseWidth = baseHeight * mapAspect
        } else {
            baseWidth = canvasWidth * 0.96f
            baseHeight = baseWidth / mapAspect
        }
        val originX = (canvasWidth - baseWidth) / 2f
        val originY = (canvasHeight - baseHeight) / 2f

        val currentWorld by rememberUpdatedState(world)
        val currentZoom by rememberUpdatedState(zoom)
        val currentPan by rememberUpdatedState(pan)
        val currentEditorMode by rememberUpdatedState(editorMode)
        val currentOnSelectCountry by rememberUpdatedState(onSelectCountry)
        val currentOnSelectRegion by rememberUpdatedState(onSelectRegion)
        val currentOnEditorTap by rememberUpdatedState(onEditorCanvasTap)
        val currentCanvasW by rememberUpdatedState(canvasWidth)
        val currentCanvasH by rememberUpdatedState(canvasHeight)
        val currentBaseW by rememberUpdatedState(baseWidth)
        val currentBaseH by rememberUpdatedState(baseHeight)
        val currentOriginX by rememberUpdatedState(originX)
        val currentOriginY by rememberUpdatedState(originY)

        fun toScreen(nx: Double, ny: Double): Offset {
            val wx = originX + (nx.toFloat() * baseWidth)
            val wy = originY + (ny.toFloat() * baseHeight)
            val cx = canvasWidth / 2f
            val cy = canvasHeight / 2f
            return Offset(
                x = (wx - cx) * zoom + cx + pan.x,
                y = (wy - cy) * zoom + cy + pan.y
            )
        }

        fun toNormalized(screen: Offset): Pair<Double, Double> {
            val cx = currentCanvasW / 2f
            val cy = currentCanvasH / 2f
            val wx = (screen.x - currentPan.x - cx) / currentZoom + cx
            val wy = (screen.y - currentPan.y - cy) / currentZoom + cy
            val nx = ((wx - currentOriginX) / currentBaseW).toDouble().coerceIn(0.0, 1.0)
            val ny = ((wy - currentOriginY) / currentBaseH).toDouble().coerceIn(0.0, 1.0)
            return nx to ny
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("world_map_canvas")
                .pointerInput(Unit) {
                    detectTransformGestures { _, panChange, zoomChange, _ ->
                        val nextZoom = (currentZoom * zoomChange).coerceIn(0.85f, 4.5f)
                        zoom = nextZoom
                        val maxPanX = currentCanvasW * 0.7f * nextZoom
                        val maxPanY = currentCanvasH * 0.7f * nextZoom
                        pan = Offset(
                            x = (currentPan.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                            y = (currentPan.y + panChange.y).coerceIn(-maxPanY, maxPanY)
                        )
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { tapOffset ->
                        val (nx, ny) = toNormalized(tapOffset)
                        val hitTerritory = findTerritoryAtPoint(currentWorld, nx, ny)
                        val hitCountry = if (hitTerritory != null) {
                            currentWorld.countries[hitTerritory.ownerCountryId]
                        } else {
                            findCountryAtPoint(currentWorld, nx, ny)
                        }
                        val edTap = currentOnEditorTap
                        if (currentEditorMode && edTap != null && hitCountry == null) {
                            edTap(nx, ny)
                        } else {
                            val regCb = currentOnSelectRegion
                            if (regCb != null) {
                                regCb(hitCountry?.id, hitTerritory?.id)
                            } else {
                                currentOnSelectCountry(hitCountry?.id)
                            }
                        }
                    }
                }
        ) {
            // 1. Graticule Latitude / Longitude Lines
            val step = 0.1
            var g = step
            while (g < 1.0) {
                val pTop = toScreen(g, 0.0)
                val pBot = toScreen(g, 1.0)
                drawLine(gridColor, pTop, pBot, strokeWidth = 1.dp.toPx())
                val pLeft = toScreen(0.0, g)
                val pRight = toScreen(1.0, g)
                drawLine(gridColor, pLeft, pRight, strokeWidth = 1.dp.toPx())
                g += step
            }

            // 2. Trade & Maritime Sea Lanes
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            for (route in world.tradeRoutes) {
                val fromC = world.countries[route.fromCountryId] ?: continue
                val toC = world.countries[route.toCountryId] ?: continue
                val p1 = toScreen(fromC.labelX, fromC.labelY)
                val p2 = toScreen(toC.labelX, toC.labelY)
                val laneColor = if (route.maritime) {
                    if (mapMode == MapMode.MARITIME) Color(0xFF0284C7) else Color(0x550284C7)
                } else {
                    Color(0x44D97706)
                }
                drawLine(
                    color = laneColor,
                    start = p1,
                    end = p2,
                    strokeWidth = if (mapMode == MapMode.MARITIME) 2.5.dp.toPx() else 1.3.dp.toPx(),
                    pathEffect = dashEffect
                )
            }

            val atWarIds = world.wars.filter { it.active }.flatMap {
                listOf(it.attackerId, it.defenderId) + it.coalitionAttackerIds + it.coalitionDefenderIds
            }.toSet()
            val maxGdp = (world.countries.values.maxOfOrNull { it.gdp } ?: 1500.0).coerceAtLeast(100.0)
            val maxMil = (world.countries.values.maxOfOrNull { it.militaryPower } ?: 800.0).coerceAtLeast(100.0)

            // 3. Draw Territories (live ownership colors!) or fallback Country Polygons
            if (world.territories.isNotEmpty()) {
                for (territory in world.territories.values) {
                    if (territory.points.size < 3) continue
                    val owner = world.countries[territory.ownerCountryId] ?: continue
                    val baseFill = resolveCountryFillColor(
                        country = owner,
                        world = world,
                        mapMode = mapMode,
                        maxGdp = maxGdp,
                        maxMil = maxMil
                    )
                    val isCountrySelected = owner.id == selectedCountryId
                    val isTerritorySelected = territory.id == selectedTerritoryId
                    val isConquered = territory.ownerCountryId != territory.originalCountryId
                    val shadeOffset = if (isConquered) 0.08f else 0f

                    val path = Path().apply {
                        val first = toScreen(territory.points[0].x, territory.points[0].y)
                        moveTo(first.x, first.y)
                        for (i in 1 until territory.points.size) {
                            val pt = toScreen(territory.points[i].x, territory.points[i].y)
                            lineTo(pt.x, pt.y)
                        }
                        close()
                    }
                    drawPath(
                        path = path,
                        color = baseFill.copy(
                            alpha = when {
                                isTerritorySelected -> 0.99f
                                isCountrySelected -> 0.94f
                                else -> (0.83f + shadeOffset).coerceAtMost(0.95f)
                            }
                        )
                    )

                    // Subtle internal provincial divider
                    drawPath(
                        path = path,
                        color = if (isDark) Color(0x660F172A) else Color(0x55334155),
                        style = Stroke(width = 1.0.dp.toPx())
                    )
                }

                // Draw national outer borders on country polygons & selected country/territory highlights
                for (country in world.countries.values) {
                    val isSelected = country.id == selectedCountryId
                    val isPlayer = country.id == world.playerCountryId
                    val isAtWar = atWarIds.contains(country.id)
                    val borderColor = when {
                        isSelected -> Color(0xFFFBBF24)
                        isAtWar -> Color(0xFFEF4444)
                        isPlayer -> Color(0xFFFFFFFF)
                        else -> if (isDark) Color(0xFF0F172A) else Color(0xFF334155)
                    }
                    val borderWidth = when {
                        isSelected -> 2.8.dp.toPx()
                        isPlayer || isAtWar -> 2.1.dp.toPx()
                        else -> 1.3.dp.toPx()
                    }
                    // Highlight each owned territory outer edge cleanly when selected or at war
                    val ownedTerrs = world.territoriesOf(country.id)
                    for (t in ownedTerrs) {
                        if (t.points.size < 3) continue
                        val path = Path().apply {
                            val first = toScreen(t.points[0].x, t.points[0].y)
                            moveTo(first.x, first.y)
                            for (i in 1 until t.points.size) {
                                val pt = toScreen(t.points[i].x, t.points[i].y)
                                lineTo(pt.x, pt.y)
                            }
                            close()
                        }
                        if (t.id == selectedTerritoryId) {
                            drawPath(
                                path = path,
                                color = Color(0xFF38BDF8),
                                style = Stroke(width = 3.2.dp.toPx())
                            )
                        } else if (isSelected || isPlayer || isAtWar) {
                            drawPath(
                                path = path,
                                color = borderColor.copy(alpha = if (isSelected) 0.9f else 0.72f),
                                style = Stroke(width = borderWidth * 0.85f)
                            )
                        }
                    }
                }
            } else {
                // Fallback polygon renderer
                for (country in world.countries.values) {
                    val fillColor = resolveCountryFillColor(country, world, mapMode, maxGdp, maxMil)
                    val isSelected = country.id == selectedCountryId
                    val isPlayer = country.id == world.playerCountryId
                    val isAtWar = atWarIds.contains(country.id)

                    for (poly in country.polygons) {
                        if (poly.points.size < 3) continue
                        val path = Path().apply {
                            val first = toScreen(poly.points[0].x, poly.points[0].y)
                            moveTo(first.x, first.y)
                            for (i in 1 until poly.points.size) {
                                val pt = toScreen(poly.points[i].x, poly.points[i].y)
                                lineTo(pt.x, pt.y)
                            }
                            close()
                        }
                        drawPath(path = path, color = fillColor.copy(alpha = if (isSelected) 0.96f else 0.84f))
                        val borderColor = when {
                            isSelected -> Color(0xFFFBBF24)
                            isAtWar -> Color(0xFFEF4444)
                            isPlayer -> Color(0xFFFFFFFF)
                            else -> if (isDark) Color(0xFF0F172A) else Color(0xFF334155)
                        }
                        drawPath(
                            path = path,
                            color = borderColor,
                            style = Stroke(width = if (isSelected) 3.0.dp.toPx() else 1.4.dp.toPx())
                        )
                    }
                }
            }

            if (editorMode && selectedCountryId != null) {
                world.countries[selectedCountryId]?.polygons?.forEach { poly ->
                    poly.points.forEach { v ->
                        val vp = toScreen(v.x, v.y)
                        drawCircle(Color(0xFFFBBF24), radius = 5.dp.toPx(), center = vp)
                        drawCircle(Color(0xFF0F172A), radius = 5.dp.toPx(), center = vp, style = Stroke(1.5.dp.toPx()))
                    }
                }
            }

            // 4. Ports & Anchors
            for (country in world.countries.values) {
                for (port in country.ports) {
                    val pos = toScreen(port.x, port.y)
                    drawCircle(color = Color(0xFF0EA5E9), radius = (3.6f * zoom.coerceIn(0.8f, 1.5f)).dp.toPx(), center = pos)
                    drawCircle(color = Color.White, radius = (3.6f * zoom.coerceIn(0.8f, 1.5f)).dp.toPx(), center = pos, style = Stroke(1.2.dp.toPx()))
                }
            }

            // 5. Territory labels when zoomed in or selected
            if (zoom >= 1.75f || selectedTerritoryId != null) {
                for (t in world.territories.values) {
                    if (zoom < 1.75f && t.id != selectedTerritoryId) continue
                    val center = toScreen(t.centerX, t.centerY)
                    val style = TextStyle(
                        color = if (t.id == selectedTerritoryId) Color(0xFF38BDF8) else labelTextColor.copy(alpha = 0.85f),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Medium
                    )
                    val measured = textMeasurer.measure(t.name, style = style)
                    drawText(
                        measured,
                        topLeft = Offset(center.x - measured.size.width / 2f, center.y + 8.dp.toPx())
                    )
                }
            }

            // 6. Country Labels
            for (country in world.countries.values) {
                val center = toScreen(country.labelX, country.labelY)
                val fontSize = (9.5f * zoom.coerceIn(0.85f, 1.35f)).sp
                val style = TextStyle(
                    color = labelTextColor,
                    fontSize = fontSize,
                    fontWeight = if (country.id == world.playerCountryId || country.id == selectedCountryId) FontWeight.Bold else FontWeight.SemiBold
                )
                val measured = textMeasurer.measure(country.name, style = style)
                val topLeft = Offset(
                    x = center.x - measured.size.width / 2f,
                    y = center.y - measured.size.height / 2f
                )
                drawRoundRect(
                    color = labelBgColor,
                    topLeft = Offset(topLeft.x - 4.dp.toPx(), topLeft.y - 1.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(
                        measured.size.width + 8.dp.toPx(),
                        measured.size.height + 2.dp.toPx()
                    ),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawText(measured, topLeft = topLeft)
            }
        }

        // Zoom & Reset Controls (minimum 48dp touch targets)
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp),
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 4.dp,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = { zoom = (zoom * 1.25f).coerceAtMost(4.5f) },
                    modifier = Modifier.testTag("map_zoom_in")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Zoom in", modifier = Modifier.size(22.dp))
                }
                HorizontalDivider(modifier = Modifier.width(32.dp))
                IconButton(
                    onClick = { zoom = (zoom / 1.25f).coerceAtLeast(0.85f) },
                    modifier = Modifier.testTag("map_zoom_out")
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "Zoom out", modifier = Modifier.size(22.dp))
                }
                HorizontalDivider(modifier = Modifier.width(32.dp))
                IconButton(
                    onClick = {
                        zoom = 1f
                        pan = Offset.Zero
                    },
                    modifier = Modifier.testTag("map_reset_view")
                ) {
                    Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Reset map view", modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

private fun resolveCountryFillColor(
    country: Country,
    world: WorldState,
    mapMode: MapMode,
    maxGdp: Double,
    maxMil: Double
): Color {
    return when (mapMode) {
        MapMode.POLITICAL -> Color(country.colorHex)
        MapMode.DIPLOMATIC -> {
            if (world.playerCountryId.isBlank()) Color(country.colorHex)
            else if (country.id == world.playerCountryId) Color(0xFF2563EB)
            else {
                val rel = world.getRelation(world.playerCountryId, country.id)
                when (rel.status) {
                    RelationStatus.ALLY -> Color(0xFF16A34A)
                    RelationStatus.FRIEND -> Color(0xFF14B8A6)
                    RelationStatus.NEUTRAL -> Color(0xFF64748B)
                    RelationStatus.RIVAL -> Color(0xFFF59E0B)
                    RelationStatus.ENEMY, RelationStatus.AT_WAR -> Color(0xFFDC2626)
                }
            }
        }
        MapMode.MILITARY -> {
            val ratio = (country.militaryPower / maxMil).toFloat().coerceIn(0.1f, 1f)
            Color(
                red = 0.25f + 0.70f * ratio,
                green = 0.35f * (1f - ratio * 0.7f),
                blue = 0.45f * (1f - ratio * 0.8f)
            )
        }
        MapMode.ECONOMIC -> {
            val ratio = (country.gdp / maxGdp).toFloat().coerceIn(0.1f, 1f)
            Color(
                red = 0.15f + 0.20f * ratio,
                green = 0.32f + 0.55f * ratio,
                blue = 0.40f * (1f - ratio * 0.4f)
            )
        }
        MapMode.MARITIME -> {
            when {
                country.hasOperationalPort -> Color(0xFF0284C7)
                country.coastal -> Color(0xFF38BDF8)
                else -> Color(0xFFD97706)
            }
        }
    }
}

private fun findTerritoryAtPoint(world: WorldState, nx: Double, ny: Double): Territory? {
    for (t in world.territories.values) {
        if (isPointInPolygon(nx, ny, t.points)) {
            return t
        }
    }
    return null
}

private fun findCountryAtPoint(world: WorldState, nx: Double, ny: Double): Country? {
    for (country in world.countries.values) {
        for (poly in country.polygons) {
            if (isPointInPolygon(nx, ny, poly.points)) {
                return country
            }
        }
    }
    return world.countries.values.minByOrNull { hypot(it.labelX - nx, it.labelY - ny) }
        ?.takeIf { hypot(it.labelX - nx, it.labelY - ny) < 0.06 }
}

private fun isPointInPolygon(x: Double, y: Double, pts: List<MapPoint>): Boolean {
    if (pts.size < 3) return false
    var inside = false
    var j = pts.size - 1
    for (i in pts.indices) {
        val xi = pts[i].x
        val yi = pts[i].y
        val xj = pts[j].x
        val yj = pts[j].y
        val intersect = ((yi > y) != (yj > y)) &&
            (x < (xj - xi) * (y - yi) / ((yj - yi).takeIf { kotlin.math.abs(it) > 1e-9 } ?: 1e-9) + xi)
        if (intersect) inside = !inside
        j = i
    }
    return inside
}
