package space.bitos.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.bitos.app.ui.components.BrandLogo
import space.bitos.app.ui.components.BrandWordmark
import space.bitos.app.ui.components.HexShape
import space.bitos.app.ui.designsystem.AdaptiveLayoutDefaults
import space.bitos.app.ui.theme.AppIcons
import space.bitos.app.ui.theme.BitOSColors

/**
 * Left vertical Navigation Rail (76 dp) for `BitOSLayoutClass.MEDIUM`
 * (foldables unfolded, flip/phone landscape, small tablets, split-screen).
 */
@Composable
internal fun BitOSNavigationRail(
    activeDestination: TopLevelDestination,
    overlayActive: Boolean,
    activityBadgeCount: Int,
    onSelectDestination: (TopLevelDestination) -> Unit,
    onLongPressRefresh: () -> Unit,
    onOpenCreate: () -> Unit,
    onOpenMore: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val railDestinations = listOf(
        TopLevelDestination.HOME,
        TopLevelDestination.BITZ,
        TopLevelDestination.ACTIVITY,
        TopLevelDestination.YOU,
    )

    Row(
        modifier = modifier
            .fillMaxHeight()
            .background(BitOSColors.surface)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
            ),
    ) {
        Column(
            modifier = Modifier
                .width(AdaptiveLayoutDefaults.NavRailWidth)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // BitOS hex brand mark
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(HexShape())
                    .background(BitOSColors.primary.copy(alpha = 0.14f))
                    .border(1.dp, BitOSColors.primary.copy(alpha = 0.4f), HexShape())
                    .clickable(onClickLabel = "Home") { onSelectDestination(TopLevelDestination.HOME) },
                contentAlignment = Alignment.Center,
            ) {
                BrandLogo(height = 22.dp)
            }

            Spacer(Modifier.height(4.dp))

            // Signature hex ＋ Create CTA button
            HexCreateButton(onClick = onOpenCreate)

            Spacer(Modifier.height(4.dp))

            railDestinations.forEach { item ->
                val selected = !overlayActive && activeDestination == item
                val badge = if (item == TopLevelDestination.ACTIVITY && activityBadgeCount > 0) {
                    if (activityBadgeCount > 9) "9+" else activityBadgeCount.toString()
                } else {
                    null
                }
                RailDestinationItem(
                    label = item.label,
                    icon = item.icon,
                    selected = selected,
                    badge = badge,
                    onClick = { onSelectDestination(item) },
                    onLongPress = if (item == TopLevelDestination.HOME || item == TopLevelDestination.BITZ) {
                        onLongPressRefresh
                    } else {
                        null
                    },
                )
            }

            Spacer(Modifier.weight(1f, fill = true))
            Spacer(Modifier.height(8.dp))

            HorizontalDivider(
                thickness = 0.5.dp,
                color = BitOSColors.divider,
                modifier = Modifier.padding(horizontal = 10.dp),
            )

            Spacer(Modifier.height(4.dp))

            RailDestinationItem(
                label = "More",
                icon = AppIcons.AppsGrid,
                selected = false,
                badge = null,
                onClick = onOpenMore,
            )
            RailDestinationItem(
                label = "Settings",
                icon = AppIcons.Settings,
                selected = false,
                badge = null,
                onClick = onOpenSettings,
            )
        }

        // Hairline right divider separating rail from content stage
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(0.5.dp)
                .background(BitOSColors.divider),
        )
    }
}

/**
 * Left Navigation Sidebar (220 dp) for `BitOSLayoutClass.EXPANDED`
 * (tablets, S-Note, large unfolded foldables, desktop/DeX).
 */
@Composable
internal fun BitOSNavigationSidebar(
    activeDestination: TopLevelDestination,
    overlayActive: Boolean,
    activityBadgeCount: Int,
    onSelectDestination: (TopLevelDestination) -> Unit,
    onLongPressRefresh: () -> Unit,
    onOpenCreate: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenZaps: () -> Unit,
    onOpenMore: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryDestinations = listOf(
        TopLevelDestination.HOME,
        TopLevelDestination.BITZ,
        TopLevelDestination.ACTIVITY,
        TopLevelDestination.YOU,
        TopLevelDestination.DISCOVER,
    )

    Row(
        modifier = modifier
            .fillMaxHeight()
            .background(BitOSColors.surface)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
            ),
    ) {
        Column(
            modifier = Modifier
                .width(AdaptiveLayoutDefaults.NavSidebarWidth)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // Brand header: hex mark + official theme-aware wordmark
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(HexShape())
                        .background(BitOSColors.primary.copy(alpha = 0.14f))
                        .border(1.dp, BitOSColors.primary.copy(alpha = 0.4f), HexShape()),
                    contentAlignment = Alignment.Center,
                ) {
                    BrandLogo(height = 18.dp)
                }
                BrandWordmark(height = 18.dp)
            }

            Spacer(Modifier.height(10.dp))

            // Prominent Hex Create CTA
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(BitOSColors.primary.copy(alpha = 0.14f))
                    .border(1.dp, BitOSColors.primary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .clickable(onClickLabel = "Create", onClick = onOpenCreate)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(HexShape())
                        .background(BitOSColors.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        AppIcons.Add,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    "Create",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.W700,
                    color = BitOSColors.primary,
                )
            }

            Spacer(Modifier.height(8.dp))

            primaryDestinations.forEach { item ->
                val selected = !overlayActive && activeDestination == item
                val badge = if (item == TopLevelDestination.ACTIVITY && activityBadgeCount > 0) {
                    if (activityBadgeCount > 9) "9+" else activityBadgeCount.toString()
                } else {
                    null
                }
                SidebarNavRow(
                    label = item.label,
                    icon = item.icon,
                    selected = selected,
                    badge = badge,
                    onClick = { onSelectDestination(item) },
                    onLongPress = if (item == TopLevelDestination.HOME || item == TopLevelDestination.BITZ) {
                        onLongPressRefresh
                    } else {
                        null
                    },
                )
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(thickness = 0.5.dp, color = BitOSColors.divider)
            Spacer(Modifier.height(8.dp))

            Text(
                "SHORTCUTS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.W700,
                letterSpacing = 0.6.sp,
                color = BitOSColors.textTertiary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
            )

            SidebarNavRow(
                label = "Saved",
                icon = AppIcons.Bookmark,
                selected = false,
                badge = null,
                onClick = onOpenSaved,
            )
            SidebarNavRow(
                label = "Zaps",
                icon = AppIcons.Zap,
                selected = false,
                badge = null,
                onClick = onOpenZaps,
            )
            SidebarNavRow(
                label = "More",
                icon = AppIcons.AppsGrid,
                selected = false,
                badge = null,
                onClick = onOpenMore,
            )
            SidebarNavRow(
                label = "Settings",
                icon = AppIcons.Settings,
                selected = false,
                badge = null,
                onClick = onOpenSettings,
            )
        }

        // Hairline right divider separating sidebar from content stage
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(0.5.dp)
                .background(BitOSColors.divider),
        )
    }
}

@Composable
private fun HexCreateButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(HexShape())
            .background(BitOSColors.primary)
            .clickable(onClickLabel = "Create", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp)
                .clip(HexShape())
                .background(BitOSColors.surface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                AppIcons.Add,
                contentDescription = "Create",
                tint = BitOSColors.primary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun RailDestinationItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badge: String?,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)? = null,
) {
    val tint = if (selected) BitOSColors.primary else BitOSColors.textSecondary
    val bg = if (selected) BitOSColors.primary.copy(alpha = 0.14f) else Color.Transparent

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .then(
                if (onLongPress != null) {
                    Modifier.pointerInput(label) {
                        detectTapGestures(
                            onTap = { onClick() },
                            onLongPress = { onLongPress() },
                        )
                    }
                } else {
                    Modifier.clickable(onClick = onClick)
                },
            )
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        BadgedBox(
            badge = {
                if (badge != null) {
                    Badge {
                        Text(badge, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        }
        Text(
            label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.W700 else FontWeight.W500,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SidebarNavRow(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badge: String?,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)? = null,
) {
    val tint = if (selected) BitOSColors.primary else BitOSColors.textSecondary
    val textColor = if (selected) BitOSColors.primary else BitOSColors.textPrimary
    val bg = if (selected) BitOSColors.primary.copy(alpha = 0.12f) else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .then(
                if (onLongPress != null) {
                    Modifier.pointerInput(label) {
                        detectTapGestures(
                            onTap = { onClick() },
                            onLongPress = { onLongPress() },
                        )
                    }
                } else {
                    Modifier.clickable(onClick = onClick)
                },
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.W700 else FontWeight.W500,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (badge != null) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(BitOSColors.primary)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    badge,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.W700,
                    color = Color.Black,
                )
            }
        }
    }
}
