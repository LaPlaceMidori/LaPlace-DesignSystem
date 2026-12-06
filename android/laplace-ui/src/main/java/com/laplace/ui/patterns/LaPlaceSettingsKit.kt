package com.laplace.ui.patterns

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.laplace.ui.chrome.LAPLACE_TABLET_BREAKPOINT
import com.laplace.ui.components.LaPlaceCircleIconBadge
import com.laplace.ui.components.LaPlaceColorSwatchRow
import com.laplace.ui.components.LaPlaceDivider
import com.laplace.ui.components.LaPlaceEmptyState
import com.laplace.ui.components.LaPlaceListRow
import com.laplace.ui.theme.LaPlacePalettes
import com.laplace.ui.theme.LaPlaceSpacing
import com.laplace.ui.theme.LocalLaPlaceTokens

/**
 * Descriptor for a single top-level category inside [LaPlaceSettingsScaffold].
 */
@Immutable
data class LaPlaceSettingsCategory<T>(
    val id: T,
    val title: String,
    val icon: ImageVector,
    val badgeColor: Color,
    val groupIndex: Int = 0,
    val subtitle: String? = null
)

/**
 * Searchable settings entry mapped to a [LaPlaceSettingsCategory].
 */
@Immutable
data class LaPlaceSettingsSearchEntry<T>(
    val title: String,
    val categoryId: T,
    val keywords: String = ""
)

/**
 * Pixel-style 40dp circular tonal category badge used on Settings Home rows.
 */
@Composable
fun LaPlaceSettingsCategoryBadge(
    icon: ImageVector,
    seedColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 22.dp
) {
    val tokens = LocalLaPlaceTokens.current
    val bg = if (tokens.isDark) {
        lerp(tokens.surfaceCanvas, seedColor, 0.26f)
    } else {
        lerp(tokens.surfaceCanvas, seedColor, 0.15f)
    }
    val fg = if (tokens.isDark) {
        lerp(seedColor, Color.White, 0.45f)
    } else {
        seedColor
    }
    LaPlaceCircleIconBadge(
        icon = icon,
        containerColor = bg,
        contentColor = fg,
        modifier = modifier,
        size = size,
        iconSize = iconSize
    )
}

/**
 * Reusable Pixel / Android 15 hierarchical drill-down Settings scaffold:
 * - Phone (`< 720dp`): Large-title home hub + 40dp circular tonal icon badges + optional inline search
 *   -> pushed independent sub-page with back arrow and system [BackHandler] support.
 * - Tablet / Landscape (`>= 720dp`): Clean dual-pane master-detail with centered max-width detail form.
 */
@Composable
fun <T> LaPlaceSettingsScaffold(
    categories: List<LaPlaceSettingsCategory<T>>,
    selectedCategoryId: T,
    onSelectCategory: (T) -> Unit,
    phoneActiveCategoryId: T?,
    onPhoneActiveCategoryChange: (T?) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "设置",
    searchEntries: List<LaPlaceSettingsSearchEntry<T>> = emptyList(),
    searchPlaceholder: String = "搜索设置",
    tabletMasterWidth: Dp = 300.dp,
    detailMaxWidth: Dp = 720.dp,
    homeHeaderContent: (@Composable () -> Unit)? = null,
    detailActions: (@Composable RowScope.(T) -> Unit)? = null,
    detailContent: @Composable ColumnScope.(T) -> Unit
) {
    val tokens = LocalLaPlaceTokens.current
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.surfaceCanvas)
    ) {
        val isWideLayout = maxWidth >= LAPLACE_TABLET_BREAKPOINT

        if (isWideLayout) {
            val activeId = phoneActiveCategoryId ?: selectedCategoryId
            val activeCategory = categoryMap[activeId] ?: categories.firstOrNull()

            Row(modifier = Modifier.fillMaxSize()) {
                // Left master rail
                Column(
                    modifier = Modifier
                        .width(tabletMasterWidth)
                        .fillMaxHeight()
                        .background(tokens.surfaceCanvas)
                        .statusBarsPadding()
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = tokens.textPrimary,
                        modifier = Modifier.padding(start = 24.dp, end = 16.dp, top = 20.dp, bottom = 12.dp)
                    )

                    if (homeHeaderContent != null) {
                        homeHeaderContent()
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        categories.forEachIndexed { idx, cat ->
                            if (idx > 0 && categories[idx - 1].groupIndex != cat.groupIndex) {
                                item(key = "tablet_gap_${cat.groupIndex}_$idx") {
                                    Spacer(modifier = Modifier.height(10.dp))
                                }
                            }
                            item(key = "tablet_${cat.id}") {
                                val isSelected = cat.id == activeId
                                val rowBg = when {
                                    isSelected && tokens.isEInk -> tokens.surfaceInset
                                    isSelected -> tokens.accentContainer
                                    else -> Color.Transparent
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(28.dp))
                                        .background(rowBg)
                                        .clickable {
                                            onSelectCategory(cat.id)
                                            onPhoneActiveCategoryChange(cat.id)
                                        }
                                ) {
                                    LaPlaceListRow(
                                        title = cat.title,
                                        subtitle = cat.subtitle,
                                        leading = {
                                            LaPlaceSettingsCategoryBadge(
                                                icon = cat.icon,
                                                seedColor = cat.badgeColor
                                            )
                                        },
                                        onClick = null
                                    )
                                }
                            }
                        }
                    }
                }

                // Hairline divider
                Box(
                    modifier = Modifier
                        .width(if (tokens.isEInk) 1.25.dp else 0.75.dp)
                        .fillMaxHeight()
                        .background(tokens.hairline)
                )

                // Right detail pane
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(tokens.surfaceCanvas)
                        .statusBarsPadding()
                ) {
                    if (activeCategory != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .padding(horizontal = 24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeCategory.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (detailActions != null) {
                                detailActions(activeCategory.id)
                            }
                        }

                        val scrollState = rememberScrollState()
                        LaunchedEffect(activeCategory.id) {
                            scrollState.scrollTo(0)
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = detailMaxWidth)
                                    .fillMaxWidth()
                                    .verticalScroll(scrollState)
                                    .padding(bottom = 28.dp)
                            ) {
                                detailContent(activeCategory.id)
                            }
                        }
                    }
                }
            }
        } else {
            PhoneSettingsDrillDown(
                title = title,
                categories = categories,
                categoryMap = categoryMap,
                activeCategoryId = phoneActiveCategoryId,
                searchEntries = searchEntries,
                searchPlaceholder = searchPlaceholder,
                homeHeaderContent = homeHeaderContent,
                detailActions = detailActions,
                onOpenCategory = { id ->
                    onSelectCategory(id)
                    onPhoneActiveCategoryChange(id)
                },
                onBackToHub = { onPhoneActiveCategoryChange(null) },
                detailContent = detailContent
            )
        }
    }
}

/**
 * Convenience self-managed overload of [LaPlaceSettingsScaffold] for apps that do not need to hoist
 * phone/tablet selection state externally.
 */
@Composable
fun <T> LaPlaceSettingsScaffold(
    categories: List<LaPlaceSettingsCategory<T>>,
    initialCategoryId: T,
    modifier: Modifier = Modifier,
    startInDetailOnPhone: Boolean = false,
    title: String = "设置",
    searchEntries: List<LaPlaceSettingsSearchEntry<T>> = emptyList(),
    searchPlaceholder: String = "搜索设置",
    homeHeaderContent: (@Composable () -> Unit)? = null,
    detailActions: (@Composable RowScope.(T) -> Unit)? = null,
    detailContent: @Composable ColumnScope.(T) -> Unit
) {
    var selectedCategoryId by remember { mutableStateOf(initialCategoryId) }
    var phoneActiveCategoryId by remember {
        mutableStateOf(if (startInDetailOnPhone) initialCategoryId else null)
    }

    LaPlaceSettingsScaffold(
        categories = categories,
        selectedCategoryId = selectedCategoryId,
        onSelectCategory = { selectedCategoryId = it },
        phoneActiveCategoryId = phoneActiveCategoryId,
        onPhoneActiveCategoryChange = { phoneActiveCategoryId = it },
        modifier = modifier,
        title = title,
        searchEntries = searchEntries,
        searchPlaceholder = searchPlaceholder,
        homeHeaderContent = homeHeaderContent,
        detailActions = detailActions,
        detailContent = detailContent
    )
}

@Composable
private fun <T> PhoneSettingsDrillDown(
    title: String,
    categories: List<LaPlaceSettingsCategory<T>>,
    categoryMap: Map<T, LaPlaceSettingsCategory<T>>,
    activeCategoryId: T?,
    searchEntries: List<LaPlaceSettingsSearchEntry<T>>,
    searchPlaceholder: String,
    homeHeaderContent: (@Composable () -> Unit)?,
    detailActions: (@Composable RowScope.(T) -> Unit)?,
    onOpenCategory: (T) -> Unit,
    onBackToHub: () -> Unit,
    detailContent: @Composable ColumnScope.(T) -> Unit
) {
    val tokens = LocalLaPlaceTokens.current

    BackHandler(enabled = activeCategoryId != null) {
        onBackToHub()
    }

    AnimatedContent(
        targetState = activeCategoryId,
        transitionSpec = {
            val enteringDeeper = targetState != null && initialState == null
            if (tokens.reduceMotion) {
                fadeIn(snap()) togetherWith fadeOut(snap())
            } else if (enteringDeeper) {
                (slideInHorizontally(tween(220)) { it / 3 } + fadeIn(tween(180))) togetherWith
                    (slideOutHorizontally(tween(220)) { -it / 6 } + fadeOut(tween(150)))
            } else {
                (slideInHorizontally(tween(220)) { -it / 3 } + fadeIn(tween(180))) togetherWith
                    (slideOutHorizontally(tween(220)) { it / 3 } + fadeOut(tween(150)))
            }
        },
        label = "laPlaceSettingsDrillDown"
    ) { activeId ->
        val activeCategory = activeId?.let { categoryMap[it] }
        if (activeCategory == null) {
            SettingsHomeHub(
                title = title,
                categories = categories,
                categoryMap = categoryMap,
                searchEntries = searchEntries,
                searchPlaceholder = searchPlaceholder,
                homeHeaderContent = homeHeaderContent,
                onSelectCategory = onOpenCategory
            )
        } else {
            val scrollState = rememberScrollState()
            LaunchedEffect(activeCategory.id) {
                scrollState.scrollTo(0)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.surfaceCanvas)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackToHub) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = tokens.textPrimary
                        )
                    }
                    Text(
                        text = activeCategory.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 4.dp)
                    )
                    if (detailActions != null) {
                        detailActions(activeCategory.id)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(bottom = 28.dp)
                ) {
                    detailContent(activeCategory.id)
                }
            }
        }
    }
}

@Composable
private fun <T> SettingsHomeHub(
    title: String,
    categories: List<LaPlaceSettingsCategory<T>>,
    categoryMap: Map<T, LaPlaceSettingsCategory<T>>,
    searchEntries: List<LaPlaceSettingsSearchEntry<T>>,
    searchPlaceholder: String,
    homeHeaderContent: (@Composable () -> Unit)?,
    onSelectCategory: (T) -> Unit
) {
    val tokens = LocalLaPlaceTokens.current
    val supportsSearch = searchEntries.isNotEmpty()

    var isSearching by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }

    BackHandler(enabled = isSearching) {
        isSearching = false
        searchQuery = ""
    }

    LaunchedEffect(isSearching) {
        if (isSearching) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val searchMatches = remember(searchQuery, searchEntries, categoryMap) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            emptyList()
        } else {
            searchEntries.filter { entry ->
                val catTitle = categoryMap[entry.categoryId]?.title.orEmpty()
                entry.title.lowercase().contains(q) ||
                    catTitle.lowercase().contains(q) ||
                    entry.keywords.lowercase().contains(q)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.surfaceCanvas)
            .statusBarsPadding()
    ) {
        if (isSearching && supportsSearch) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        isSearching = false
                        searchQuery = ""
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "关闭搜索",
                        tint = tokens.textPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = searchPlaceholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = tokens.textTertiary
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = tokens.textPrimary),
                        cursorBrush = SolidColor(tokens.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(searchFocusRequester)
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "清除",
                            tint = tokens.textSecondary
                        )
                    }
                }
            }
            LaPlaceDivider()

            if (searchQuery.isBlank()) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(categories, key = { it.id.toString() }) { cat ->
                        LaPlaceListRow(
                            title = cat.title,
                            subtitle = cat.subtitle,
                            leading = {
                                LaPlaceSettingsCategoryBadge(
                                    icon = cat.icon,
                                    seedColor = cat.badgeColor
                                )
                            },
                            onClick = {
                                isSearching = false
                                searchQuery = ""
                                onSelectCategory(cat.id)
                            }
                        )
                    }
                }
            } else if (searchMatches.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    LaPlaceEmptyState(
                        icon = Icons.Rounded.Search,
                        title = "无匹配项"
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(searchMatches, key = { "${it.categoryId}_${it.title}" }) { match ->
                        val cat = categoryMap[match.categoryId]
                        if (cat != null) {
                            LaPlaceListRow(
                                title = match.title,
                                subtitle = cat.title,
                                leading = {
                                    LaPlaceSettingsCategoryBadge(
                                        icon = cat.icon,
                                        seedColor = cat.badgeColor
                                    )
                                },
                                onClick = {
                                    isSearching = false
                                    searchQuery = ""
                                    onSelectCategory(cat.id)
                                }
                            )
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 8.dp, top = 20.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = tokens.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (supportsSearch) {
                    IconButton(onClick = { isSearching = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "搜索",
                            tint = tokens.textPrimary
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                if (homeHeaderContent != null) {
                    item(key = "settings_home_header") {
                        homeHeaderContent()
                    }
                }
                categories.forEachIndexed { idx, cat ->
                    if (idx > 0 && categories[idx - 1].groupIndex != cat.groupIndex) {
                        item(key = "gap_${cat.groupIndex}_$idx") {
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                    item(key = cat.id.toString()) {
                        LaPlaceListRow(
                            title = cat.title,
                            subtitle = cat.subtitle,
                            leading = {
                                LaPlaceSettingsCategoryBadge(
                                    icon = cat.icon,
                                    seedColor = cat.badgeColor
                                )
                            },
                            onClick = { onSelectCategory(cat.id) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Standalone pushed settings sub-page wrapper with standard 64dp back-arrow top bar.
 */
@Composable
fun LaPlaceSettingsSubPage(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalLaPlaceTokens.current
    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.surfaceCanvas)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = tokens.textPrimary
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp)
            )
            actions()
        }
        content()
    }
}

/**
 * Shared LDS 3.0 accent color picker section displaying the 8 unified suite swatches.
 */
@Composable
fun LaPlaceSettingsAccentPicker(
    selectedAccent: String?,
    defaultAccentHex: String = LaPlacePalettes.DEFAULT_ACCENT_HEX,
    onSelectHex: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "强调色"
) {
    val tokens = LocalLaPlaceTokens.current
    val resolvedHex = remember(selectedAccent, defaultAccentHex) {
        LaPlacePalettes.resolveAccentKeyOrHex(selectedAccent, defaultHex = defaultAccentHex)
    }
    val matchedPreset = remember(resolvedHex) {
        LaPlacePalettes.accentPresets.firstOrNull { it.hex.equals(resolvedHex, ignoreCase = true) }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = LaPlaceSpacing.lg, vertical = LaPlaceSpacing.md),
        verticalArrangement = Arrangement.spacedBy(LaPlaceSpacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.textPrimary
            )
            Text(
                text = matchedPreset?.name ?: "自定义",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary
            )
        }
        LaPlaceColorSwatchRow(
            selectedHex = resolvedHex,
            onSelect = { raw ->
                onSelectHex(LaPlacePalettes.resolveAccentKeyOrHex(raw, defaultHex = defaultAccentHex))
            }
        )
    }
}
