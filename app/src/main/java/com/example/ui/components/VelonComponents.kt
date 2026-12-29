package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.VelonMono
import com.example.ui.theme.VelonTokens
import com.example.ui.theme.isSeasonalTheme

enum class VelonTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    Routine("routine", "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_routine"),
    Builder("builder", "Builder", Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter, "nav_builder"),
    Focus("focus", "Focus", Icons.Filled.Timer, Icons.Outlined.Timer, "nav_focus"),
    Progress("progress", "Progress", Icons.Filled.Insights, Icons.Outlined.Insights, "nav_progress"),
}

/**
 * Consistent camera-cutout / status-bar safe top padding across every screen.
 */
@Composable
fun Modifier.velonTopInset(): Modifier = this
    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
    .padding(top = 16.dp)

@Composable
fun VelonBrandHeader(
    streakDays: Int,
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .velonTopInset()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_velon_logo),
                contentDescription = "Velon logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Text(
                text = "VELON",
                style = MaterialTheme.typography.headlineMedium,
                color = c.onSurface,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = c.surfaceContainerHigh,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = "Current streak",
                        tint = c.volt,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "${streakDays}d",
                        style = VelonMono.md,
                        color = c.primary,
                    )
                }
            }
            if (onOpenSettings != null) {
                VelonCircleIconButton(
                    icon = Icons.Outlined.Settings,
                    contentDescription = "Open Settings",
                    onClick = onOpenSettings,
                    testTag = "home_settings_btn",
                )
            }
        }
    }
}

@Composable
fun VelonCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .clip(CircleShape)
            .background(c.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = c.onSurface,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
fun VelonBottomNavBar(
    currentRoute: String,
    onNavigate: (VelonTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(c.surfaceContainerLowest)
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VelonTab.entries.forEach { tab ->
                val isSelected = currentRoute == tab.route
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onNavigate(tab) }
                        .padding(vertical = 6.dp, horizontal = 2.dp)
                        .testTag(tab.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(28.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) c.secondaryContainer else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = if (isSelected) c.onSecondaryContainer else c.onSurfaceVariant,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        ),
                        color = if (isSelected) c.primary else c.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun VelonCard(
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val c = VelonTokens.colors
    val d = VelonTokens.design
    val seasonal = isSeasonalTheme(c.id)
    val baseColor = containerColor ?: c.surfaceContainer
    val resolvedColor = if (seasonal) {
        baseColor.copy(alpha = if (c.isDark) 0.78f else 0.84f)
    } else {
        baseColor
    }
    val resolvedBorder = if (seasonal) {
        BorderStroke(
            width = 1.dp,
            color = when (c.id) {
                "winter" -> c.onSurface.copy(alpha = if (c.isDark) 0.16f else 0.28f)
                else -> c.primary.copy(alpha = if (c.isDark) 0.22f else 0.26f)
            },
        )
    } else {
        null
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(d.cardCornerDp),
        color = resolvedColor,
        border = resolvedBorder,
    ) {
        content()
    }
}

fun formatTimeMmSs(seconds: Int): String {
    val clamped = seconds.coerceAtLeast(0)
    val mm = clamped / 60
    val ss = clamped % 60
    return "%02d:%02d".format(mm, ss)
}

fun formatTime12Hour(hhmm: String): String {
    val parts = hhmm.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: 7
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 30
    val suffix = if (h >= 12) "PM" else "AM"
    val displayH = when {
        h == 0 -> 12
        h > 12 -> h - 12
        else -> h
    }
    return "%02d:%02d %s".format(displayH, m, suffix)
}
