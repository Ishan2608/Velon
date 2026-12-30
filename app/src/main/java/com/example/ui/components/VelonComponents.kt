package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.ui.theme.VelonTokens

enum class VelonTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    Routine("routine", "Home", Icons.Outlined.Home, Icons.Outlined.Home, "nav_routine"),
    Builder("builder", "Builder", Icons.Outlined.FitnessCenter, Icons.Outlined.FitnessCenter, "nav_builder"),
    Focus("focus", "Focus", Icons.Outlined.Timer, Icons.Outlined.Timer, "nav_focus"),
    Progress("progress", "Progress", Icons.Outlined.Insights, Icons.Outlined.Insights, "nav_progress"),
}

/**
 * Full-width equal-segment control styled from `VelonTokens.components.segmented`.
 */
@Composable
fun <T> VelonSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String? = null,
    trackColor: Color? = null,
) {
    val c = VelonTokens.colors
    val style = VelonTokens.components.segmented
    val motion = VelonTokens.motion
    val track = trackColor ?: c.surfaceContainerHigh
    val shape = style.shape

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .velonOptionalBorder(style.borderWidth, c.outlineVariant, shape),
        shape = shape,
        color = track,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(style.trackPadding),
            horizontalArrangement = Arrangement.spacedBy(style.trackPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) c.surfaceContainer else Color.Transparent,
                    animationSpec = tween(motion.normalMs),
                    label = "segBg",
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) c.primary else c.onSurfaceVariant,
                    animationSpec = tween(motion.normalMs),
                    label = "segText",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = style.itemMinHeight)
                        .then(
                            if (isSelected) {
                                Modifier.velonElevation(shape = shape, elevation = style.activeElevation)
                            } else {
                                Modifier
                            },
                        )
                        .clip(shape)
                        .background(bgColor)
                        .clickable { onSelect(value) }
                        .let { mod ->
                            if (testTagPrefix != null) {
                                mod.testTag("${testTagPrefix}_${label.lowercase().replace(" ", "_")}")
                            } else {
                                mod
                            }
                        }
                        .padding(horizontal = VelonTokens.spacing.xs, vertical = VelonTokens.spacing.xs),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun VelonBrandHeader(
    streakDays: Int,
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    val space = VelonTokens.spacing
    val radii = VelonTokens.radii

    Row(
        modifier = modifier
            .fillMaxWidth()
            .velonTopInset()
            .padding(horizontal = space.screenHorizontal, vertical = space.topBarVertical),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space.rowGap),
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_velon_logo),
                contentDescription = "Velon logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(34.dp)
                    .clip(radii.logoShape),
            )
            Text(
                text = "Velon",
                style = MaterialTheme.typography.headlineMedium,
                color = c.onSurface,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space.controlGap),
        ) {
            Surface(
                shape = radii.pillShape,
                color = c.surfaceContainerHigh,
                border = VelonTokens.borders.strokeOrNull(VelonTokens.borders.pillWidth, c.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = space.md, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space.xxs),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = "Current streak",
                        tint = c.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "$streakDays d",
                        style = VelonTokens.mono.sm,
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
    containerColor: Color? = null,
    tint: Color? = null,
) {
    val c = VelonTokens.colors
    val style = VelonTokens.components.iconButton
    val bg = containerColor ?: c.surfaceContainer
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(style.visualSize)
            .velonElevation(shape = style.shape, elevation = style.elevation)
            .clip(style.shape)
            .velonOptionalBorder(style.borderWidth, c.outlineVariant, style.shape)
            .background(bg)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint ?: c.onSurface,
            modifier = Modifier.size(style.iconSize),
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
    val navStyle = VelonTokens.components.navBar
    val motion = VelonTokens.motion
    val navShape = RoundedCornerShape(topStart = navStyle.topCornerRadius, topEnd = navStyle.topCornerRadius)
    val itemShape = RoundedCornerShape(navStyle.itemCornerRadius)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .velonElevation(shape = navShape, elevation = navStyle.elevation),
        shape = navShape,
        color = c.surfaceContainer,
        border = VelonTokens.borders.strokeOrNull(navStyle.borderWidth, c.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = navStyle.horizontalPadding, vertical = navStyle.verticalPadding),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VelonTab.entries.forEach { tab ->
                val isSelected = currentRoute == tab.route
                val itemColor by animateColorAsState(
                    targetValue = if (isSelected) c.primary else c.onSurfaceVariant,
                    animationSpec = tween(motion.normalMs),
                    label = "navTint",
                )
                val itemBg = if (isSelected && navStyle.indicatorStyle == "pill") {
                    c.surfaceContainerHigh
                } else {
                    Color.Transparent
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(itemShape)
                        .background(itemBg)
                        .clickable { onNavigate(tab) }
                        .padding(vertical = 6.dp, horizontal = 2.dp)
                        .testTag(tab.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(VelonTokens.spacing.xxs),
                ) {
                    Icon(
                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = itemColor,
                        modifier = Modifier.size(navStyle.iconSize),
                    )
                    Text(
                        text = tab.label,
                        style = VelonTokens.textRoles.navLabel.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = itemColor,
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
    val cardStyle = VelonTokens.components.card
    val shape = RoundedCornerShape(cardStyle.cornerRadius)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .velonElevation(shape = shape, elevation = cardStyle.elevation),
        shape = shape,
        color = containerColor ?: c.surfaceContainer,
        border = VelonTokens.borders.strokeOrNull(cardStyle.borderWidth, c.outlineVariant),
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
