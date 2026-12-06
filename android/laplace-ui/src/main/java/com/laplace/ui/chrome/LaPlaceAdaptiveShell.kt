package com.laplace.ui.chrome

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.laplace.ui.components.LaPlaceDivider
import com.laplace.ui.components.LaPlaceToastHost
import com.laplace.ui.components.ToastController
import com.laplace.ui.theme.LaPlaceSpacing
import com.laplace.ui.theme.LocalLaPlaceTokens
import com.laplace.ui.theme.tabular

/**
 * Responsive breakpoint switching from Phone [NavigationBar] to Tablet [NavigationRail].
 */
val LAPLACE_TABLET_BREAKPOINT: Dp = 720.dp

/**
 * Top-level navigation destination for [LaPlaceAdaptiveShell].
 * Enforces paired filled (`Icons.Rounded`) and outlined (`Icons.Outlined`) icons for clear active state.
 */
@Immutable
data class LaPlaceNavDestination<T>(
    val id: T,
    val shortLabel: String,
    val fullLabel: String = shortLabel,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0
)

/**
 * Shared LDS 3.0 adaptive application shell for all LaPlace Android apps:
 * - Phone (`< 720dp`): Edge-to-edge bottom [NavigationBar] (max 5 clean tabs with tonal active pill).
 * - Tablet / Landscape (`>= 720dp`): Leading [NavigationRail] showing all [railDestinations].
 * - Optional [ModalNavigationDrawer] for collection-heavy apps (e.g. LaPlace List lists/tags/filters).
 * - Optional system BackHandler returning to [homeId] from non-home tabs.
 */
@Composable
fun <T> LaPlaceAdaptiveShell(
    destinations: List<LaPlaceNavDestination<T>>,
    selectedId: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    railDestinations: List<LaPlaceNavDestination<T>> = destinations,
    homeId: T? = null,
    hideBottomBar: Boolean = false,
    drawerState: DrawerState? = null,
    drawerGesturesEnabled: Boolean = true,
    drawerWidth: Dp = 304.dp,
    drawerContent: (@Composable ColumnScope.() -> Unit)? = null,
    railHeader: (@Composable ColumnScope.() -> Unit)? = null,
    railFooter: (@Composable ColumnScope.() -> Unit)? = null,
    floatingActionButton: (@Composable () -> Unit)? = null,
    toastController: ToastController? = null,
    content: @Composable (Modifier) -> Unit
) {
    val tokens = LocalLaPlaceTokens.current

    if (homeId != null) {
        BackHandler(enabled = selectedId != homeId) {
            onSelect(homeId)
        }
    }

    val shellBody: @Composable () -> Unit = {
        val navContainerColor = if (tokens.isEInk) {
            tokens.surfaceCanvas
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(tokens.surfaceCanvas)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= LAPLACE_TABLET_BREAKPOINT

                if (useNavigationRail) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            containerColor = navContainerColor,
                            contentColor = tokens.textPrimary,
                            header = railHeader,
                            modifier = Modifier
                                .fillMaxHeight()
                                .background(navContainerColor)
                                .statusBarsPadding()
                                .navigationBarsPadding()
                        ) {
                            Spacer(modifier = Modifier.height(LaPlaceSpacing.sm))
                            railDestinations.forEach { dest ->
                                val isSelected = dest.id == selectedId
                                NavigationRailItem(
                                    selected = isSelected,
                                    onClick = { onSelect(dest.id) },
                                    icon = {
                                        NavDestinationIcon(
                                            destination = dest,
                                            selected = isSelected
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.shortLabel,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = if (tokens.isEInk) tokens.onAccent else tokens.onAccentContainer,
                                        selectedTextColor = tokens.textPrimary,
                                        indicatorColor = if (tokens.isEInk) tokens.accent else tokens.accentContainer,
                                        unselectedIconColor = tokens.textSecondary,
                                        unselectedTextColor = tokens.textSecondary
                                    )
                                )
                            }
                            if (railFooter != null) {
                                Spacer(modifier = Modifier.weight(1f))
                                railFooter()
                                Spacer(modifier = Modifier.height(LaPlaceSpacing.sm))
                            }
                        }

                        if (tokens.isEInk) {
                            Box(
                                modifier = Modifier
                                    .width(1.25.dp)
                                    .fillMaxHeight()
                                    .background(tokens.hairline)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .navigationBarsPadding()
                        ) {
                            content(Modifier.fillMaxSize())

                            if (floatingActionButton != null) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(LaPlaceSpacing.lg)
                                ) {
                                    floatingActionButton()
                                }
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .then(if (hideBottomBar) Modifier.navigationBarsPadding() else Modifier)
                        ) {
                            content(Modifier.fillMaxSize())

                            if (floatingActionButton != null) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(LaPlaceSpacing.lg)
                                ) {
                                    floatingActionButton()
                                }
                            }
                        }

                        if (!hideBottomBar) {
                            if (tokens.isEInk) {
                                LaPlaceDivider()
                            }

                            NavigationBar(
                                containerColor = navContainerColor,
                                contentColor = tokens.textPrimary,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets(0, 0, 0, 0),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(navContainerColor)
                                    .navigationBarsPadding()
                            ) {
                                destinations.forEach { dest ->
                                    val isSelected = dest.id == selectedId
                                    NavigationBarItem(
                                        selected = isSelected,
                                        onClick = { onSelect(dest.id) },
                                        icon = {
                                            NavDestinationIcon(
                                                destination = dest,
                                                selected = isSelected
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = dest.shortLabel,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        alwaysShowLabel = true,
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = if (tokens.isEInk) tokens.onAccent else tokens.onAccentContainer,
                                            selectedTextColor = tokens.textPrimary,
                                            indicatorColor = if (tokens.isEInk) tokens.accent else tokens.accentContainer,
                                            unselectedIconColor = tokens.textSecondary,
                                            unselectedTextColor = tokens.textSecondary
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (toastController != null) {
                LaPlaceToastHost(
                    controller = toastController,
                    alignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = if (hideBottomBar) 12.dp else 84.dp)
                )
            }
        }
    }

    if (drawerContent != null) {
        val resolvedDrawerState = drawerState ?: rememberDrawerState(initialValue = DrawerValue.Closed)
        ModalNavigationDrawer(
            drawerState = resolvedDrawerState,
            gesturesEnabled = drawerGesturesEnabled,
            scrimColor = MaterialTheme.colorScheme.scrim,
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier.width(drawerWidth),
                    drawerContainerColor = if (tokens.isEInk) tokens.surfaceCanvas else tokens.surfaceCard,
                    drawerContentColor = tokens.textPrimary,
                    drawerTonalElevation = 0.dp,
                    content = drawerContent
                )
            },
            content = shellBody
        )
    } else {
        shellBody()
    }
}

@Composable
private fun <T> NavDestinationIcon(
    destination: LaPlaceNavDestination<T>,
    selected: Boolean
) {
    val tokens = LocalLaPlaceTokens.current
    val iconComposable: @Composable () -> Unit = {
        Icon(
            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
            contentDescription = destination.fullLabel,
            modifier = Modifier.size(24.dp)
        )
    }

    if (destination.badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = if (tokens.isEInk) tokens.textPrimary else tokens.danger,
                    contentColor = if (tokens.isEInk) tokens.surfaceCanvas else Color.White
                ) {
                    Text(
                        text = if (destination.badgeCount > 99) "99+" else destination.badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.tabular()
                    )
                }
            }
        ) {
            iconComposable()
        }
    } else {
        iconComposable()
    }
}

/**
 * Clean edge-to-edge LDS 3.0 top bar for primary and secondary screens.
 * Supports standard (`64dp`) and Pixel-style large title modes, optional leading navigation icon,
 * optional live status dot, and concise trailing icon actions (`>= 48dp` targets).
 */
@Composable
fun LaPlaceTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    largeTitle: Boolean = false,
    applyStatusBarPadding: Boolean = true,
    statusDotColor: Color? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    titleContent: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    containerColor: Color = LocalLaPlaceTokens.current.surfaceCanvas,
    showDivider: Boolean = false
) {
    val tokens = LocalLaPlaceTokens.current
    val topBarModifier = modifier
        .fillMaxWidth()
        .background(containerColor)
        .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier)

    Column(modifier = topBarModifier) {
        if (largeTitle && navigationIcon == null && titleContent == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 8.dp, top = 20.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(LaPlaceSpacing.sm)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (statusDotColor != null) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (tokens.isEInk) tokens.textPrimary else statusDotColor)
                            )
                        }
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(
                        start = if (navigationIcon != null) 4.dp else 20.dp,
                        end = 8.dp,
                        top = 4.dp,
                        bottom = 4.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (navigationIcon != null) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        navigationIcon()
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = if (navigationIcon != null) 4.dp else 0.dp, end = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (titleContent != null) {
                        titleContent()
                    } else {
                        Column(verticalArrangement = Arrangement.Center) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(LaPlaceSpacing.sm)
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (statusDotColor != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (tokens.isEInk) tokens.textPrimary else statusDotColor)
                                    )
                                }
                            }
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions
                )
            }
        }

        if (showDivider || tokens.isEInk) {
            LaPlaceDivider()
        }
    }
}
