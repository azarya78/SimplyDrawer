package com.simplydrawer.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.simplydrawer.app.SimplyDrawerUiState
import com.simplydrawer.app.data.AppNameStyle
import com.simplydrawer.app.data.AppSortOrder
import com.simplydrawer.app.data.CategoryTab
import com.simplydrawer.app.data.DrawerMode
import com.simplydrawer.app.data.InstalledApp

private val KB_ROW_1 = listOf('#', 'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h', 'i')
private val KB_ROW_2 = listOf('j', 'k', 'l', 'm', 'n', 'o', 'p', 'q', 'r', 's')
private val KB_ROW_3_LETTERS = listOf('t', 'u', 'v', 'w', 'x', 'y', 'z')

@Composable
fun DrawerScreen(
    uiState: SimplyDrawerUiState,
    getCachedIconSync: (String) -> ImageBitmap?,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onSelectTab: (String) -> Unit,
    onSwipeTab: (Int) -> Unit,
    onSelectLetter: (Char) -> Unit,
    onSelectRecent: () -> Unit,
    onOpenSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCloseSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onAssignAppToTab: (String, String?) -> Unit,
    onReorderApp: (String, String, String) -> Unit,
    onHideApp: (String) -> Unit,
    onOpenAppInfo: (InstalledApp) -> Unit,
    onOpenPlayStore: (InstalledApp) -> Unit,
    onUninstallApp: (InstalledApp) -> Unit
) {
    val settings = uiState.persisted.settings
    val accent = Color(settings.accentPreset.colorHex)
    val haptic = LocalHapticFeedback.current
    val screenHeightDp = LocalConfiguration.current.screenHeightDp.dp

    val isManualTabMode = uiState.mode is DrawerMode.Tab && settings.appSortOrder == AppSortOrder.MANUAL
    val gridState = rememberLazyGridState()
    val latestDisplayedApps by rememberUpdatedState(uiState.displayedApps)
    val latestMode by rememberUpdatedState(uiState.mode)

    var draggedKey by remember { mutableStateOf<String?>(null) }
    var contextMenuApp by remember { mutableStateOf<InstalledApp?>(null) }
    var assignDialogApp by remember { mutableStateOf<InstalledApp?>(null) }

    fun pulse() {
        if (settings.hapticFeedback) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Transparent top area: tap wallpaper to dismiss SimplyDrawer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        // Bottom-Anchored Dynamic-Height Frosted Dark Glass Panel
        val panelShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .heightIn(max = screenHeightDp * 0.85f)
                .clip(panelShape)
                .background(Color(0xFF0E1116).copy(alpha = settings.panelAlpha))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.18f),
                            Color.White.copy(alpha = 0.04f),
                            Color.Transparent
                        )
                    ),
                    shape = panelShape
                )
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.16f),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, 0f),
                            radius = size.width * 0.55f
                        )
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top accent specular highlight bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    accent.copy(alpha = 0.75f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }

            // ZONE 1: Dynamic App Grid with Horizontal Tab Swipe + Drag-and-Drop Reorder in Manual Mode
            var dragAccumulated by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(min = 120.dp, max = screenHeightDp * 0.52f)
                    .pointerInput(uiState.mode, draggedKey) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragAccumulated = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                if (draggedKey == null) dragAccumulated += dragAmount
                            },
                            onDragEnd = {
                                if (draggedKey == null && uiState.mode is DrawerMode.Tab) {
                                    if (dragAccumulated < -110f) {
                                        pulse()
                                        onSwipeTab(1)
                                    } else if (dragAccumulated > 110f) {
                                        pulse()
                                        onSwipeTab(-1)
                                    }
                                }
                                dragAccumulated = 0f
                            }
                        )
                    }
            ) {
                if (uiState.displayedApps.isEmpty() && !uiState.isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (uiState.mode) {
                                is DrawerMode.Tab -> "Tab ini masih kosong.\nTekan tahan ikon aplikasi lain untuk memasukkannya ke sini."
                                DrawerMode.Recent -> "Belum ada riwayat aplikasi terbaru."
                                else -> "Tidak ada aplikasi yang cocok."
                            },
                            color = Color(0xFF9CA3AF),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                } else {
                    val gridDragModifier = if (isManualTabMode) {
                        Modifier.pointerInput(isManualTabMode) {
                            var startPos = Offset.Zero
                            var totalDelta = Offset.Zero
                            var movedBeyondSlop = false

                            detectDragGesturesAfterLongPress(
                                onDragStart = { offset ->
                                    startPos = offset
                                    totalDelta = Offset.Zero
                                    movedBeyondSlop = false
                                    val hit = gridState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
                                        offset.x.toInt() in item.offset.x..(item.offset.x + item.size.width) &&
                                            offset.y.toInt() in item.offset.y..(item.offset.y + item.size.height)
                                    }
                                    val key = hit?.key as? String
                                    if (key != null) {
                                        draggedKey = key
                                        if (settings.hapticFeedback) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    val activeKey = draggedKey ?: return@detectDragGesturesAfterLongPress
                                    change.consume()
                                    totalDelta += dragAmount
                                    if (totalDelta.getDistance() > 22f) {
                                        movedBeyondSlop = true
                                    }
                                    if (!movedBeyondSlop) return@detectDragGesturesAfterLongPress

                                    val pointer = startPos + totalDelta
                                    val target = gridState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
                                        pointer.x.toInt() in item.offset.x..(item.offset.x + item.size.width) &&
                                            pointer.y.toInt() in item.offset.y..(item.offset.y + item.size.height)
                                    }
                                    val targetKey = target?.key as? String
                                    val tabId = (latestMode as? DrawerMode.Tab)?.tabId
                                    if (tabId != null && targetKey != null && targetKey != activeKey) {
                                        pulse()
                                        onReorderApp(tabId, activeKey, targetKey)
                                    }
                                },
                                onDragEnd = {
                                    val activeKey = draggedKey
                                    if (activeKey != null && !movedBeyondSlop) {
                                        contextMenuApp = latestDisplayedApps.firstOrNull { it.componentKey == activeKey }
                                    }
                                    draggedKey = null
                                },
                                onDragCancel = {
                                    draggedKey = null
                                }
                            )
                        }
                    } else {
                        Modifier
                    }

                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(settings.gridColumns),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(gridDragModifier)
                    ) {
                        items(
                            items = uiState.displayedApps,
                            key = { it.componentKey }
                        ) { app ->
                            val isDragging = draggedKey == app.componentKey
                            AppGridItem(
                                app = app,
                                nameStyle = settings.appNameStyle,
                                isDragging = isDragging,
                                accent = accent,
                                handleLongClickLocally = !isManualTabMode,
                                initialIcon = getCachedIconSync(app.componentKey),
                                loadIcon = loadIcon,
                                onClick = {
                                    pulse()
                                    onLaunchApp(app)
                                },
                                onLongClick = {
                                    if (settings.hapticFeedback) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    contextMenuApp = app
                                }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 14.dp),
                thickness = 0.5.dp,
                color = Color.White.copy(alpha = 0.10f)
            )

            // ZONE 2: Horizontal Scrollable Category Tabs (Right Above Keyboard)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(uiState.persisted.tabs, key = { it.id }) { tab ->
                    val isSelected = (uiState.mode as? DrawerMode.Tab)?.tabId == tab.id
                    CategoryTabPill(
                        tab = tab,
                        selected = isSelected,
                        accent = accent,
                        onClick = {
                            pulse()
                            onSelectTab(tab.id)
                        }
                    )
                }
            }

            // ZONE 3: Alphabetical Keyboard OR Bottom Search Bar
            if (uiState.mode == DrawerMode.Search) {
                SearchInputBar(
                    query = uiState.searchQuery,
                    accent = accent,
                    onQueryChange = onSearchQueryChange,
                    onSubmitTopResult = {
                        uiState.displayedApps.firstOrNull()?.let { topApp ->
                            pulse()
                            onLaunchApp(topApp)
                        }
                    },
                    onClose = {
                        pulse()
                        onCloseSearch()
                    }
                )
            } else {
                AlphabetKeyboard(
                    activeLetter = (uiState.mode as? DrawerMode.Letter)?.char,
                    isRecentActive = uiState.mode == DrawerMode.Recent,
                    availableLetters = uiState.availableLetters,
                    accent = accent,
                    onLetterClick = { ch ->
                        pulse()
                        onSelectLetter(ch)
                    },
                    onSettingsClick = {
                        pulse()
                        onOpenSettings()
                    },
                    onRecentClick = {
                        pulse()
                        onSelectRecent()
                    },
                    onSearchClick = {
                        pulse()
                        onOpenSearch()
                    }
                )
            }
        }
    }

    // Long-Press Dark Glass Context Menu
    contextMenuApp?.let { app ->
        val currentTabName = uiState.persisted.assignments[app.componentKey]
            ?.let { tabId -> uiState.persisted.tabs.firstOrNull { it.id == tabId }?.name }
        AppContextDialog(
            app = app,
            currentTabName = currentTabName,
            onDismiss = { contextMenuApp = null },
            onMoveToTab = {
                contextMenuApp = null
                assignDialogApp = app
            },
            onHide = {
                contextMenuApp = null
                onHideApp(app.componentKey)
            },
            onAppInfo = {
                contextMenuApp = null
                onOpenAppInfo(app)
            },
            onPlayStore = {
                contextMenuApp = null
                onOpenPlayStore(app)
            },
            onUninstall = {
                contextMenuApp = null
                onUninstallApp(app)
            }
        )
    }

    // Single-Select Move/Assign to Tab Dialog (1 App = 1 Tab)
    assignDialogApp?.let { app ->
        AssignTabDialog(
            app = app,
            tabs = uiState.persisted.tabs,
            currentTabId = uiState.persisted.assignments[app.componentKey],
            accent = accent,
            onDismiss = { assignDialogApp = null },
            onSelectTab = { tabId ->
                assignDialogApp = null
                onAssignAppToTab(app.componentKey, tabId)
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppGridItem(
    app: InstalledApp,
    nameStyle: AppNameStyle,
    isDragging: Boolean,
    accent: Color,
    handleLongClickLocally: Boolean,
    initialIcon: ImageBitmap?,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val iconBitmap by produceState<ImageBitmap?>(initialValue = initialIcon, key1 = app.componentKey) {
        if (value == null) value = loadIcon(app)
    }

    val interactionModifier = if (handleLongClickLocally) {
        Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    } else {
        Modifier.clickable(onClick = onClick)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                if (isDragging) {
                    scaleX = 1.08f
                    scaleY = 1.08f
                    alpha = 0.92f
                }
            }
            .clip(RoundedCornerShape(12.dp))
            .background(if (isDragging) accent.copy(alpha = 0.16f) else Color.Transparent)
            .border(
                width = if (isDragging) 1.dp else 0.dp,
                color = if (isDragging) accent.copy(alpha = 0.7f) else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .then(interactionModifier)
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap!!,
                contentDescription = app.label,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.45f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        if (nameStyle != AppNameStyle.HIDDEN) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = app.label,
                color = Color(0xFFE5E7EB),
                fontSize = 11.sp,
                lineHeight = 13.sp,
                textAlign = TextAlign.Center,
                maxLines = if (nameStyle == AppNameStyle.TWO_LINES) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CategoryTabPill(
    tab: CategoryTab,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(
                if (selected) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f)
            )
            .border(
                width = 1.dp,
                color = if (selected) accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.10f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = tab.name,
            color = if (selected) Color.White else Color(0xFFB3B8C2),
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun AlphabetKeyboard(
    activeLetter: Char?,
    isRecentActive: Boolean,
    availableLetters: Set<Char>,
    accent: Color,
    onLetterClick: (Char) -> Unit,
    onSettingsClick: () -> Unit,
    onRecentClick: () -> Unit,
    onSearchClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            KB_ROW_1.forEach { ch ->
                AlphaKeyButton(
                    char = ch,
                    enabled = ch in availableLetters,
                    selected = activeLetter == ch,
                    accent = accent,
                    modifier = Modifier.weight(1f),
                    onClick = { onLetterClick(ch) }
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            KB_ROW_2.forEach { ch ->
                AlphaKeyButton(
                    char = ch,
                    enabled = ch in availableLetters,
                    selected = activeLetter == ch,
                    accent = accent,
                    modifier = Modifier.weight(1f),
                    onClick = { onLetterClick(ch) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KeyboardActionButton(
                icon = Icons.Rounded.Settings,
                contentDescription = "Settings",
                selected = false,
                accent = accent,
                modifier = Modifier.weight(1f),
                onClick = onSettingsClick
            )
            KB_ROW_3_LETTERS.forEach { ch ->
                AlphaKeyButton(
                    char = ch,
                    enabled = ch in availableLetters,
                    selected = activeLetter == ch,
                    accent = accent,
                    modifier = Modifier.weight(1f),
                    onClick = { onLetterClick(ch) }
                )
            }
            KeyboardActionButton(
                icon = Icons.Rounded.History,
                contentDescription = "Recent",
                selected = isRecentActive,
                accent = accent,
                modifier = Modifier.weight(1f),
                onClick = onRecentClick
            )
            KeyboardActionButton(
                icon = Icons.Rounded.Search,
                contentDescription = "Search",
                selected = false,
                accent = accent,
                modifier = Modifier.weight(1f),
                onClick = onSearchClick
            )
        }
    }
}

@Composable
private fun AlphaKeyButton(
    char: Char,
    enabled: Boolean,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .padding(2.dp)
            .clip(CircleShape)
            .background(if (selected) accent.copy(alpha = 0.22f) else Color.Transparent)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) accent.copy(alpha = 0.65f) else Color.Transparent,
                shape = CircleShape
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = char.toString(),
            fontSize = 16.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = when {
                selected -> Color.White
                enabled -> Color.White.copy(alpha = 0.90f)
                else -> Color.White.copy(alpha = 0.22f)
            }
        )
    }
}

@Composable
private fun KeyboardActionButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .padding(2.dp)
            .clip(CircleShape)
            .background(if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
            .border(
                width = 1.dp,
                color = if (selected) accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) Color.White else Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SearchInputBar(
    query: String,
    accent: Color,
    onQueryChange: (String) -> Unit,
    onSubmitTopResult: () -> Unit,
    onClose: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = "Cari aplikasi... (Enter untuk buka)",
                    color = Color(0xFF9CA3AF),
                    fontSize = 13.sp
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onSubmitTopResult() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        }
        IconButton(
            onClick = {
                if (query.isNotEmpty()) onQueryChange("") else onClose()
            },
            modifier = Modifier.size(24.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Tutup pencarian",
                tint = Color(0xFF9CA3AF),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun AppContextDialog(
    app: InstalledApp,
    currentTabName: String?,
    onDismiss: () -> Unit,
    onMoveToTab: () -> Unit,
    onHide: () -> Unit,
    onAppInfo: () -> Unit,
    onPlayStore: () -> Unit,
    onUninstall: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xEE141820),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = app.label,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = currentTabName?.let { "Tab saat ini: $it" } ?: "Belum masuk tab",
                    color = Color(0xFF9CA3AF),
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                Spacer(modifier = Modifier.height(6.dp))

                ContextRow(
                    icon = Icons.Rounded.FolderOpen,
                    label = if (currentTabName != null) "Pindahkan ke Tab..." else "Masukkan ke Tab...",
                    onClick = onMoveToTab
                )
                ContextRow(icon = Icons.Rounded.VisibilityOff, label = "Sembunyikan (Hide)", onClick = onHide)
                ContextRow(icon = Icons.Rounded.Info, label = "App Info", onClick = onAppInfo)
                ContextRow(icon = Icons.Rounded.Shop, label = "View on Play Store", onClick = onPlayStore)
                ContextRow(
                    icon = Icons.Rounded.DeleteOutline,
                    label = "Uninstall",
                    tint = Color(0xFFFB7185),
                    onClick = onUninstall
                )
            }
        }
    }
}

@Composable
private fun ContextRow(
    icon: ImageVector,
    label: String,
    tint: Color = Color(0xFFE5E7EB),
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = label, color = tint, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun AssignTabDialog(
    app: InstalledApp,
    tabs: List<CategoryTab>,
    currentTabId: String?,
    accent: Color,
    onDismiss: () -> Unit,
    onSelectTab: (String?) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xEE141820),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Pilih Tab untuk ${app.label}",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Text(
                    text = "1 aplikasi hanya masuk ke 1 tab.",
                    color = Color(0xFF9CA3AF),
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(12.dp))

                tabs.forEach { tab ->
                    val selected = tab.id == currentTabId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f))
                            .border(
                                width = 1.dp,
                                color = if (selected) accent.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectTab(tab.id) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = tab.name,
                            color = if (selected) Color.White else Color(0xFFD1D5DB),
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, if (selected) accent else Color(0xFF6B7280), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                            }
                        }
                    }
                }

                if (currentTabId != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x26FB7185))
                            .clickable { onSelectTab(null) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Keluarkan dari Tab",
                            color = Color(0xFFFDA4AF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
