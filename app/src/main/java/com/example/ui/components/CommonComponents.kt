package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.model.*
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.WarningAmber
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

fun formatCoins(value: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.US)
    nf.maximumFractionDigits = 0
    return nf.format(value.toLong())
}

fun formatPopulation(pop: Long): String {
    return if (pop >= 1_000_000L) {
        String.format(Locale.US, "%.1fM", pop / 1_000_000.0)
    } else {
        String.format(Locale.US, "%.0fK", pop / 1_000.0)
    }
}

fun formatArea(area: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.US)
    nf.maximumFractionDigits = 0
    return "${nf.format(area.toLong())} km²"
}

@Composable
fun CountryFlagBadge(
    country: Country,
    modifier: Modifier = Modifier.size(width = 44.dp, height = 28.dp)
) {
    val base = Color(country.colorHex)
    val pattern = abs(country.id.hashCode()) % 4
    val accent = when (country.governmentType) {
        GovernmentType.EMPIRE -> Color(0xFFFBBF24)
        GovernmentType.KINGDOM -> Color(0xFFFDE047)
        GovernmentType.REPUBLIC -> Color(0xFFF8FAFC)
        GovernmentType.DEMOCRACY -> Color(0xFFE0F2FE)
        GovernmentType.MILITARY_GOVERNMENT -> Color(0xFF1E293B)
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(color = base)
            when (pattern) {
                0 -> {
                    // Horizontal tricolor band
                    drawRect(
                        color = accent.copy(alpha = 0.85f),
                        topLeft = Offset(0f, size.height * 0.34f),
                        size = Size(size.width, size.height * 0.32f)
                    )
                }
                1 -> {
                    // Nordic / heraldic cross
                    drawRect(
                        color = accent.copy(alpha = 0.9f),
                        topLeft = Offset(size.width * 0.28f, 0f),
                        size = Size(size.width * 0.16f, size.height)
                    )
                    drawRect(
                        color = accent.copy(alpha = 0.9f),
                        topLeft = Offset(0f, size.height * 0.40f),
                        size = Size(size.width, size.height * 0.20f)
                    )
                }
                2 -> {
                    // Diagonal banner + canton
                    val tri = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width * 0.55f, 0f)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(tri, color = accent.copy(alpha = 0.45f))
                }
                else -> {
                    // Vertical bicolour + central emblem
                    drawRect(
                        color = accent.copy(alpha = 0.78f),
                        topLeft = Offset(size.width * 0.65f, 0f),
                        size = Size(size.width * 0.35f, size.height)
                    )
                }
            }
            // Central diamond/crest emblem
            val cx = if (pattern == 1) size.width * 0.36f else size.width * 0.5f
            val cy = size.height * 0.5f
            val r = size.minDimension * 0.22f
            val crest = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r, cy)
                lineTo(cx, cy + r)
                lineTo(cx - r, cy)
                close()
            }
            drawPath(crest, color = if (pattern == 0) base else accent)
        }
    }
}

@Composable
fun TopCommandBar(
    world: WorldState,
    strings: AppStrings,
    onSetSpeed: (SimulationSpeed) -> Unit,
    onQuickSave: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenCountrySwitcher: () -> Unit = {}
) {
    val player = world.playerCountry
    val activeWarCount = world.wars.count {
        it.active && (it.attackerId == world.playerCountryId || it.defenderId == world.playerCountryId ||
            it.coalitionAttackerIds.contains(world.playerCountryId) || it.coalitionDefenderIds.contains(world.playerCountryId))
    }
    val pendingEvents = world.events.count { !it.resolved && it.targetCountryId == world.playerCountryId }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier.testTag("top_menu_button")
            ) {
                Icon(Icons.Filled.Home, contentDescription = strings.mainMenu)
            }

            if (player != null) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenCountrySwitcher)
                            .testTag("switch_country_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CountryFlagBadge(player, modifier = Modifier.size(width = 24.dp, height = 16.dp))
                            Text(
                                text = player.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Filled.ArrowDropDown,
                                contentDescription = strings.switchNation,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    HudChip(
                        icon = Icons.Filled.AccountBalanceWallet,
                        label = "${formatCoins(player.treasury)} (${if (player.lastNetIncome >= 0) "+" else ""}${player.lastNetIncome.toInt()})",
                        tint = if (player.lastNetIncome >= 0) PositiveGreen else DangerCrimson
                    )
                    HudChip(
                        icon = Icons.Filled.Map,
                        label = "${world.territoriesOf(player.id).size}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    HudChip(
                        icon = Icons.Filled.Groups,
                        label = formatPopulation(player.population),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    HudChip(
                        icon = Icons.Filled.Shield,
                        label = "${player.stability.toInt()}%",
                        tint = when {
                            player.stability >= 60 -> PositiveGreen
                            player.stability >= 35 -> WarningAmber
                            else -> DangerCrimson
                        }
                    )
                    if (activeWarCount > 0) {
                        HudChip(
                            icon = Icons.Filled.Gavel,
                            label = "$activeWarCount War",
                            tint = DangerCrimson
                        )
                    }
                    if (pendingEvents > 0) {
                        HudChip(
                            icon = Icons.Filled.NotificationsActive,
                            label = "$pendingEvents",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            } else {
                Spacer(Modifier.weight(1f))
            }

            // Day & Speed Controls
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${strings.dayLabel} ${world.tickDay}",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    SimulationSpeed.entries.forEach { spd ->
                        val active = world.speed == spd
                        FilterChip(
                            selected = active,
                            onClick = { onSetSpeed(spd) },
                            label = {
                                Text(
                                    text = spd.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .testTag("speed_${spd.name.lowercase()}")
                        )
                    }
                }
            }

            IconButton(
                onClick = onQuickSave,
                modifier = Modifier.testTag("quick_save_button")
            ) {
                Icon(Icons.Filled.CloudUpload, contentDescription = strings.saveNow)
            }
        }
    }
}

@Composable
private fun HudChip(icon: ImageVector, label: String, tint: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
            Text(text = label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenScaffoldHeader(
    title: String,
    strings: AppStrings,
    onBackToMap: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            IconButton(
                onClick = onBackToMap,
                modifier = Modifier.testTag("back_to_map_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backToMap)
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    )
}

@Composable
fun MetricStatCard(
    title: String,
    value: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor
                )
            }
        }
    }
}
