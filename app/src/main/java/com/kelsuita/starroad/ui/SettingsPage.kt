package com.kelsuita.starroad.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.offset
import androidx.compose.ui.zIndex
import com.kelsuita.starroad.BuildConfig
import com.kelsuita.starroad.StarroadRoute
import com.kelsuita.starroad.data.FeatureSwitches
import com.kelsuita.starroad.data.tr
import com.kelsuita.starroad.domain.SettingsSearchEngine
import com.kelsuita.starroad.domain.SettingsSearchEntry
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SearchClearButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassSearchOverlay
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private val SEARCH_RESULT_TOP_PADDING = 8.dp

/**
 * Shared 5-card settings directory used by both single-pane [SettingsPage]
 * and wide-screen dual-pane [TabletSettingsScreen] so grouping & visibility never diverge.
 */
internal fun LazyListScope.settingsDirectoryItems(
    currentBookName: String,
    developerMode: Boolean,
    selectedRoot: StarroadRoute? = null,
    onSelectRoot: (StarroadRoute) -> Unit,
) {
    item(key = "card_book") {
        Card(Modifier.fillMaxWidth(), cornerRadius = AppCardRadius, insideMargin = PaddingValues(0.dp)) {
            SettingsEntryRow(
                title = tr("settings.book_data"),
                icon = { SettingsEntryIcon(SettingsAccents.Blue, iconBook) },
                endText = currentBookName,
                selected = selectedRoot == StarroadRoute.BookData,
                onClick = { onSelectRoot(StarroadRoute.BookData) },
            )
        }
    }
    item(key = "card_core") {
        Card(Modifier.fillMaxWidth(), cornerRadius = AppCardRadius, insideMargin = PaddingValues(0.dp)) {
            SettingsEntryRow(
                title = tr("settings.theme"),
                icon = { SettingsEntryIcon(SettingsAccents.Purple, iconTheme) },
                selected = selectedRoot == StarroadRoute.ThemeSettings,
                onClick = { onSelectRoot(StarroadRoute.ThemeSettings) },
            )
            SettingsEntryRow(
                title = tr("settings.accounting"),
                icon = { SettingsEntryIcon(SettingsAccents.Orange, iconAccounting) },
                selected = selectedRoot == StarroadRoute.AccountingSettings,
                onClick = { onSelectRoot(StarroadRoute.AccountingSettings) },
            )
            SettingsEntryRow(
                title = tr("settings.chart"),
                icon = { SettingsEntryIcon(SettingsAccents.Blue, iconChart) },
                selected = selectedRoot == StarroadRoute.ChartSettings,
                onClick = { onSelectRoot(StarroadRoute.ChartSettings) },
            )
            SettingsEntryRow(
                title = tr("settings.notifications"),
                icon = { SettingsEntryIcon(SettingsAccents.Red, iconNotifications) },
                selected = selectedRoot == StarroadRoute.Notifications,
                onClick = { onSelectRoot(StarroadRoute.Notifications) },
            )
        }
    }
    item(key = "card_security") {
        Card(Modifier.fillMaxWidth(), cornerRadius = AppCardRadius, insideMargin = PaddingValues(0.dp)) {
            SettingsEntryRow(
                title = tr("settings.security"),
                icon = { SettingsEntryIcon(SettingsAccents.Green, iconSecurity) },
                selected = selectedRoot == StarroadRoute.AppLock,
                onClick = { onSelectRoot(StarroadRoute.AppLock) },
            )
            SettingsEntryRow(
                title = tr("settings.extension"),
                icon = { SettingsEntryIcon(SettingsAccents.Teal, iconExtension) },
                selected = selectedRoot == StarroadRoute.Extension,
                onClick = { onSelectRoot(StarroadRoute.Extension) },
            )
        }
    }
    item(key = "card_data") {
        Card(Modifier.fillMaxWidth(), cornerRadius = AppCardRadius, insideMargin = PaddingValues(0.dp)) {
            SettingsEntryRow(
                title = tr("settings.backup"),
                icon = { SettingsEntryIcon(SettingsAccents.Blue, iconBackupData) },
                selected = selectedRoot == StarroadRoute.Backup,
                onClick = { onSelectRoot(StarroadRoute.Backup) },
            )
            SettingsEntryRow(
                title = tr("settings.recycle"),
                icon = { SettingsEntryIcon(SettingsAccents.Orange, iconDelete) },
                selected = selectedRoot == StarroadRoute.RecycleBin,
                onClick = { onSelectRoot(StarroadRoute.RecycleBin) },
            )
        }
    }
    item(key = "card_about") {
        Card(Modifier.fillMaxWidth(), cornerRadius = AppCardRadius, insideMargin = PaddingValues(0.dp)) {
            SettingsEntryRow(
                title = tr("settings.about"),
                summary = tr("settings.about_summary", BuildConfig.VERSION_NAME),
                icon = { SettingsEntryIcon(SettingsAccents.Gray, iconAbout) },
                selected = selectedRoot == StarroadRoute.About,
                onClick = { onSelectRoot(StarroadRoute.About) },
            )
            if (developerMode) {
                SettingsEntryRow(
                    title = tr("settings.developer_options"),
                    modifier = Modifier.preferenceFlashTarget("settings.developer"),
                    icon = { SettingsEntryIcon(SettingsAccents.Teal, iconExtension) },
                    selected = selectedRoot == StarroadRoute.DeveloperOptions,
                    onClick = { onSelectRoot(StarroadRoute.DeveloperOptions) },
                )
            }
        }
    }
}

/**
 * Inline search trigger capsule aligned with Starswish's `SettingsSearchTriggerBar`.
 */
@Composable
internal fun SettingsSearchTriggerBar(
    visible: Boolean,
    onClick: () -> Unit,
    onWindowTopChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (visible) 1f else 0f }
            .clickable(
                interactionSource = null,
                indication = null,
                enabled = visible,
                onClick = onClick,
            ),
    ) {
        InputField(
            query = "",
            onQueryChange = {},
            label = tr("settings.search_hint"),
            leadingIcon = {
                Icon(
                    imageVector = iconSearch,
                    contentDescription = tr("settings.search_hint"),
                    modifier = Modifier
                        .size(44.dp)
                        .padding(start = 16.dp, end = 8.dp),
                    tint = MiuixTheme.colorScheme.onSurfaceContainerHigh,
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { onWindowTopChanged(it.positionInWindow().y) },
            color = MiuixTheme.colorScheme.surfaceContainerHigh,
            onSearch = {},
            enabled = false,
            expanded = false,
            onExpandedChange = {},
        )
    }
}

/**
 * Full-screen settings search aligned with Starswish:
 * - Blur ON: Miuix [GlassSearchOverlay] with `scrollMaterialThreshold`.
 * - Blur OFF: [ClassicSettingsSearchPager] with animated slide-in from [triggerOffsetY] and trailing Cancel.
 */
@Composable
internal fun SettingsSearchOverlay(
    expanded: Boolean,
    onDismiss: () -> Unit,
    entries: List<SettingsSearchEntry<StarroadRoute>>,
    quickEntries: List<SettingsSearchEntry<StarroadRoute>> = emptyList(),
    blurActive: Boolean,
    wideLayout: Boolean = false,
    pageBackground: Color = MiuixTheme.colorScheme.surface,
    triggerOffsetY: Dp = 0.dp,
    onSelect: (SettingsSearchEntry<StarroadRoute>) -> Unit,
) {
    if (blurActive) {
        GlassSettingsSearchOverlay(
            expanded = expanded,
            onDismissRequest = onDismiss,
            entries = entries,
            wideLayout = wideLayout,
            pageBackground = pageBackground,
            onSelect = onSelect,
        )
    } else {
        ClassicSettingsSearchPager(
            expanded = expanded,
            onDismissRequest = onDismiss,
            entries = entries,
            wideLayout = wideLayout,
            pageBackground = pageBackground,
            triggerOffsetY = triggerOffsetY,
            onSelect = onSelect,
        )
    }
}

@Composable
private fun GlassSettingsSearchOverlay(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    entries: List<SettingsSearchEntry<StarroadRoute>>,
    wideLayout: Boolean,
    pageBackground: Color,
    onSelect: (SettingsSearchEntry<StarroadRoute>) -> Unit,
) {
    val resultListState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    AppBackHandler(enabled = expanded) {
        focusManager.clearFocus()
        keyboard?.hide()
        onDismissRequest()
    }
    LaunchedEffect(expanded) {
        if (expanded) resultListState.scrollToItem(0)
    }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val layoutDirection = LocalLayoutDirection.current
    val cutout = WindowInsets.displayCutout.asPaddingValues()
    val baseSide = if (wideLayout) 32.dp else 12.dp
    val sideStart = maxOf(baseSide, cutout.calculateStartPadding(layoutDirection))
    val sideEnd = maxOf(baseSide, cutout.calculateEndPadding(layoutDirection))
    val headerReserve = statusTop +
        GlassSearchOverlayDefaults.BarHeight +
        GlassSearchOverlayDefaults.VerticalPadding * 2 +
        SEARCH_RESULT_TOP_PADDING

    val cutoutHorizontalInsets = WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
    val horizontalInsetsModifier = remember(wideLayout, cutoutHorizontalInsets) {
        Modifier
            .windowInsetsPadding(cutoutHorizontalInsets)
            .then(
                if (wideLayout) {
                    Modifier.layout { measurable, constraints ->
                        val maxBarWidth = (880.dp + GlassSearchOverlayDefaults.HorizontalPadding * 2)
                            .roundToPx()
                            .coerceAtMost(constraints.maxWidth)
                        val placeable = measurable.measure(
                            constraints.copy(minWidth = maxBarWidth, maxWidth = maxBarWidth),
                        )
                        val x = ((constraints.maxWidth - placeable.width) / 2).coerceAtLeast(0)
                        layout(constraints.maxWidth, placeable.height) {
                            placeable.placeRelative(x, 0)
                        }
                    }
                } else {
                    Modifier
                },
            )
    }

    val overlayContent: @Composable () -> Unit = {
        GlassSearchOverlay(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = Modifier.fillMaxSize(),
            horizontalInsetsModifier = horizontalInsetsModifier,
            scrollMaterialThreshold = GlassSearchOverlayDefaults.VerticalPadding + SEARCH_RESULT_TOP_PADDING,
            label = tr("settings.search_hint"),
            scrollOffset = {
                when {
                    resultListState.layoutInfo.totalItemsCount == 0 -> 0f
                    resultListState.firstVisibleItemIndex > 0 -> Float.MAX_VALUE
                    else -> resultListState.firstVisibleItemScrollOffset.toFloat()
                }
            },
            blurEnabled = true,
            searchIcon = iconSearch,
            closeIcon = iconClose,
        ) { query ->
            LaunchedEffect(query) {
                if (resultListState.firstVisibleItemIndex != 0 || resultListState.firstVisibleItemScrollOffset != 0) {
                    resultListState.scrollToItem(0)
                }
            }
            SettingsSearchResultsList(
                query = query,
                entries = entries,
                listState = resultListState,
                wideLayout = wideLayout,
                contentPadding = PaddingValues(
                    start = sideStart,
                    end = sideEnd,
                    top = headerReserve,
                    bottom = navBottom + 16.dp,
                ),
                onSelect = onSelect,
            )
        }
    }

    val colorScheme = MiuixTheme.colorScheme
    if (pageBackground != colorScheme.surface) {
        MiuixTheme(colors = colorScheme.copy(surface = pageBackground)) {
            overlayContent()
        }
    } else {
        overlayContent()
    }
}

private enum class ClassicSearchPhase { COLLAPSED, EXPANDING, EXPANDED, COLLAPSING }

@Composable
private fun ClassicSettingsSearchPager(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    entries: List<SettingsSearchEntry<StarroadRoute>>,
    wideLayout: Boolean,
    pageBackground: Color,
    triggerOffsetY: Dp,
    onSelect: (SettingsSearchEntry<StarroadRoute>) -> Unit,
) {
    var phase by remember { mutableStateOf(ClassicSearchPhase.COLLAPSED) }
    var query by remember { mutableStateOf("") }
    val animProgress = remember { Animatable(0f) }
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val layoutDirection = LocalLayoutDirection.current
    val listState = rememberLazyListState()

    LaunchedEffect(expanded) {
        if (expanded) {
            query = ""
            listState.scrollToItem(0)
            animProgress.snapTo(0f)
            phase = ClassicSearchPhase.COLLAPSED
            withFrameNanos { }
            phase = ClassicSearchPhase.EXPANDING
        } else if (phase != ClassicSearchPhase.COLLAPSED) {
            query = ""
            focusManager.clearFocus()
            keyboardController?.hide()
            animProgress.snapTo(0f)
            phase = ClassicSearchPhase.COLLAPSED
        }
    }

    LaunchedEffect(phase) {
        when (phase) {
            ClassicSearchPhase.EXPANDING -> {
                animProgress.animateTo(1f, tween(300, easing = LinearOutSlowInEasing))
                if (expanded) phase = ClassicSearchPhase.EXPANDED
            }
            ClassicSearchPhase.COLLAPSING -> {
                animProgress.animateTo(0f, tween(300, easing = LinearOutSlowInEasing))
                query = ""
                phase = ClassicSearchPhase.COLLAPSED
                currentOnDismiss()
            }
            else -> Unit
        }
    }

    if (!expanded && phase == ClassicSearchPhase.COLLAPSED) return

    val shouldExpand = phase == ClassicSearchPhase.EXPANDING || phase == ClassicSearchPhase.EXPANDED
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val cutout = WindowInsets.displayCutout.asPaddingValues()
    val baseSide = if (wideLayout) 32.dp else 12.dp
    val sideStart = maxOf(baseSide, cutout.calculateStartPadding(layoutDirection))
    val sideEnd = maxOf(baseSide, cutout.calculateEndPadding(layoutDirection))

    val startTop = max(triggerOffsetY, statusTop + 12.dp)
    val endTop = statusTop + 12.dp
    val surfaceAlpha by animateFloatAsState(
        targetValue = if (shouldExpand) 1f else 0f,
        animationSpec = tween(200, easing = FastOutSlowInEasing),
        label = "ClassicSearchSurfaceAlpha",
    )

    val beginCollapse: () -> Unit = remember {
        {
            if (phase == ClassicSearchPhase.EXPANDING || phase == ClassicSearchPhase.EXPANDED) {
                focusManager.clearFocus()
                keyboardController?.hide()
                query = ""
                phase = ClassicSearchPhase.COLLAPSING
            }
        }
    }

    LaunchedEffect(shouldExpand) {
        if (shouldExpand) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    AppBackHandler(enabled = expanded && phase != ClassicSearchPhase.COLLAPSING) {
        beginCollapse()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(5f)
            .drawBehind { drawRect(pageBackground.copy(alpha = surfaceAlpha)) }
            .imePadding()
            .onPreviewKeyEvent {
                if (it.key == Key.Escape && it.type == KeyEventType.KeyUp) {
                    beginCollapse()
                    true
                } else {
                    false
                }
            }
            .semantics { onClick { false } }
            .pointerInput(Unit) {},
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .topInset { lerp(startTop, endTop, animProgress.value) }
                .drawBehind { drawRect(pageBackground.copy(alpha = surfaceAlpha)) }
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
            contentAlignment = Alignment.TopCenter,
        ) {
            Row(
                modifier = Modifier
                    .then(if (wideLayout) Modifier.widthIn(max = 880.dp + 24.dp) else Modifier)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    InputField(
                        query = query,
                        onQueryChange = { query = it },
                        label = tr("settings.search_hint"),
                        leadingIcon = {
                            Icon(
                                imageVector = iconSearch,
                                contentDescription = tr("settings.search_hint"),
                                modifier = Modifier
                                    .size(44.dp)
                                    .padding(start = 16.dp, end = 8.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceContainerHigh,
                            )
                        },
                        trailingIcon = {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = query.isNotEmpty(),
                                enter = fadeIn() + scaleIn(),
                                exit = fadeOut() + scaleOut(),
                            ) {
                                SearchClearButton(
                                    onClick = { query = "" },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .padding(start = 8.dp, end = 16.dp),
                                    contentDescription = tr("common.clear"),
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 6.dp)
                            .focusRequester(focusRequester),
                        color = MiuixTheme.colorScheme.surfaceContainerHigh,
                        onSearch = { keyboardController?.hide() },
                        expanded = shouldExpand,
                        onExpandedChange = { isExp ->
                            if (!isExp) beginCollapse()
                        },
                    )
                }
                AnimatedVisibility(
                    visible = shouldExpand,
                    enter = expandHorizontally() + slideInHorizontally(initialOffsetX = { it }),
                    exit = shrinkHorizontally() + slideOutHorizontally(targetOffsetX = { it }),
                ) {
                    Text(
                        text = tr("common.cancel"),
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(start = 4.dp, end = 16.dp, bottom = 6.dp)
                            .clickable(
                                interactionSource = null,
                                enabled = phase == ClassicSearchPhase.EXPANDED,
                                indication = null,
                                onClick = beginCollapse,
                            ),
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = phase == ClassicSearchPhase.EXPANDED,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(1f),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            LaunchedEffect(query) {
                if (listState.firstVisibleItemIndex != 0 || listState.firstVisibleItemScrollOffset != 0) {
                    listState.scrollToItem(0)
                }
            }
            SettingsSearchResultsList(
                query = query,
                entries = entries,
                listState = listState,
                wideLayout = wideLayout,
                contentPadding = PaddingValues(
                    start = sideStart,
                    end = sideEnd,
                    top = 6.dp,
                    bottom = navBottom + 16.dp,
                ),
                onSelect = onSelect,
            )
        }
    }
}

@Composable
private fun SettingsSearchResultsList(
    query: String,
    entries: List<SettingsSearchEntry<StarroadRoute>>,
    listState: LazyListState,
    wideLayout: Boolean,
    contentPadding: PaddingValues,
    onSelect: (SettingsSearchEntry<StarroadRoute>) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val trimmed = query.trim()
    val grouped = remember(trimmed, entries) {
        val matches = SettingsSearchEngine.filter(entries, trimmed)
        val byGroup = LinkedHashMap<StarroadRoute, MutableList<SettingsSearchEntry<StarroadRoute>>>()
        for (m in matches) {
            val root = settingsEffectiveRoot(m.route) ?: StarroadRoute.BookData
            byGroup.getOrPut(root) { mutableListOf() }.add(m)
        }
        byGroup.entries.map { it.key to it.value.toList() }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .scrollEndHaptic(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (trimmed.isNotEmpty() && grouped.isEmpty()) {
            item(key = "settings_search_empty") {
                SearchResultWidthSlot(wideLayout = wideLayout) {
                    Card(Modifier.fillMaxWidth(), cornerRadius = AppCardRadius) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ColoredSymbolBadge(
                                icon = iconSearch,
                                color = MiuixTheme.colorScheme.tertiaryContainer,
                                tint = MiuixTheme.colorScheme.onTertiaryContainer,
                                sizeDp = 44,
                                iconSizeDp = 22,
                                cornerDp = 15,
                            )
                            Text(
                                text = tr("settings.search_no_results"),
                                style = MiuixTheme.textStyles.title4,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = tr("settings.search_empty_hint"),
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
            }
        }
        grouped.forEach { (root, groupEntries) ->
            item(key = "search_${root::class.simpleName}") {
                SearchResultWidthSlot(wideLayout = wideLayout) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = AppCardRadius,
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            groupEntries.forEachIndexed { idx, entry ->
                                SettingsSearchResultRow(
                                    root = root,
                                    entry = entry,
                                    query = trimmed,
                                    showIcon = idx == 0,
                                    onClick = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        onSelect(entry)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.topInset(inset: () -> Dp): Modifier = layout { measurable, constraints ->
    val insetPx = inset().roundToPx()
    val placeable = measurable.measure(constraints.offset(vertical = -insetPx))
    layout(placeable.width, placeable.height + insetPx) {
        placeable.placeRelative(0, insetPx)
    }
}

@Composable
private fun SearchResultWidthSlot(
    wideLayout: Boolean,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier
                .then(if (wideLayout) Modifier.widthIn(max = 880.dp) else Modifier)
                .fillMaxWidth(),
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsSearchResultRow(
    root: StarroadRoute,
    entry: SettingsSearchEntry<StarroadRoute>,
    query: String,
    showIcon: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showIcon) {
            SettingsSearchGroupIcon(root)
            Spacer(Modifier.width(14.dp))
        } else {
            Spacer(Modifier.width(42.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = highlightedMatch(entry.title, query),
                style = MiuixTheme.textStyles.headline1,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (entry.subtitle.isNotBlank()) {
                Text(
                    text = entry.subtitle,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SettingsSearchGroupIcon(root: StarroadRoute) {
    when (root) {
        StarroadRoute.BookData -> SettingsEntryIcon(SettingsAccents.Blue, iconBook)
        StarroadRoute.ThemeSettings -> SettingsEntryIcon(SettingsAccents.Purple, iconTheme)
        StarroadRoute.AccountingSettings -> SettingsEntryIcon(SettingsAccents.Orange, iconAccounting)
        StarroadRoute.ChartSettings -> SettingsEntryIcon(SettingsAccents.Blue, iconChart)
        StarroadRoute.Notifications -> SettingsEntryIcon(SettingsAccents.Red, iconNotifications)
        StarroadRoute.AppLock -> SettingsEntryIcon(SettingsAccents.Green, iconSecurity)
        StarroadRoute.Extension -> SettingsEntryIcon(SettingsAccents.Teal, iconExtension)
        StarroadRoute.Backup -> SettingsEntryIcon(SettingsAccents.Blue, iconBackupData)
        StarroadRoute.RecycleBin -> SettingsEntryIcon(SettingsAccents.Orange, iconDelete)
        StarroadRoute.About -> SettingsEntryIcon(SettingsAccents.Gray, iconAbout)
        StarroadRoute.DeveloperOptions -> SettingsEntryIcon(SettingsAccents.Teal, iconExtension)
        else -> SettingsEntryIcon(SettingsAccents.Blue, iconSettings)
    }
}

@Composable
private fun highlightedMatch(title: String, query: String): AnnotatedString {
    val q = query.trim()
    val accent = MiuixTheme.colorScheme.primary
    return remember(title, q, accent) {
        if (q.isEmpty()) {
            AnnotatedString(title)
        } else {
            buildAnnotatedString {
                var cursor = 0
                while (true) {
                    val idx = title.indexOf(q, startIndex = cursor, ignoreCase = true)
                    if (idx < 0) {
                        append(title.substring(cursor))
                        break
                    }
                    append(title.substring(cursor, idx))
                    withStyle(SpanStyle(color = accent)) {
                        append(title.substring(idx, idx + q.length))
                    }
                    cursor = idx + q.length
                }
            }
        }
    }
}

/**
 * Single-pane Settings root directory aligned with Starswish's inline search trigger + 5-card directory.
 */
@Composable
internal fun SettingsPage(
    currentBookName: String,
    developerMode: Boolean,
    features: FeatureSwitches,
    searchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onOpenRoute: (StarroadRoute) -> Unit,
    onSelectSearchEntry: (SettingsSearchEntry<StarroadRoute>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pageBackground = MiuixTheme.colorScheme.surface
    val blurActive = LocalBlurActive.current
    val pageBackdrop = rememberLayerBackdrop(backgroundColor = pageBackground)
    val listState = rememberLazyListState()
    val scrollBehavior = MiuixScrollBehavior()
    val isScrolled = listState.canScrollBackward
    val density = LocalDensity.current
    var triggerTopPx by remember { mutableFloatStateOf(0f) }

    val searchEntries = remember(developerMode, features, com.kelsuita.starroad.data.Languages.current) {
        buildSettingsSearchIndex(developerMode, features)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = pageBackground,
            topBar = {
                StarroadTopAppBar(
                    title = tr("settings.title"),
                    expandable = true,
                    glass = blurActive,
                    pageBackground = pageBackground,
                    backdrop = pageBackdrop,
                    isContentScrolled = isScrolled,
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        TopBarIconButton(
                            onClick = onBack,
                            icon = iconBack,
                            contentDescription = tr("common.back"),
                        )
                    },
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (blurActive) Modifier.layerBackdrop(pageBackdrop) else Modifier),
            ) {
                CenteredContentBox {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .scrollEndHaptic()
                            .overScrollVertical(onOffsetChanged = rememberOverscrollOffsetHandler(scrollBehavior))
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = innerPadding.calculateTopPadding() + 8.dp,
                            bottom = 24.dp + navBarBottomPadding(),
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "settings_search_trigger") {
                            SettingsSearchTriggerBar(
                                visible = !searchExpanded,
                                onClick = { onSearchExpandedChange(true) },
                                onWindowTopChanged = { triggerTopPx = it },
                            )
                        }
                        settingsDirectoryItems(
                            currentBookName = currentBookName,
                            developerMode = developerMode,
                            selectedRoot = null,
                            onSelectRoot = onOpenRoute,
                        )
                    }
                }
            }
        }

        SettingsSearchOverlay(
            expanded = searchExpanded,
            onDismiss = { onSearchExpandedChange(false) },
            entries = searchEntries,
            blurActive = blurActive,
            wideLayout = false,
            pageBackground = pageBackground,
            triggerOffsetY = with(density) { triggerTopPx.toDp() },
            onSelect = { entry ->
                onSearchExpandedChange(false)
                onSelectSearchEntry(entry)
            },
        )
    }
}
