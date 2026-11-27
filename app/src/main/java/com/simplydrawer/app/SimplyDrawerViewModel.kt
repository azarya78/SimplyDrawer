package com.simplydrawer.app

import android.app.Application
import android.content.BroadcastReceiver
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.simplydrawer.app.data.AccentPreset
import com.simplydrawer.app.data.AppNameStyle
import com.simplydrawer.app.data.AppSortOrder
import com.simplydrawer.app.data.CategoryTab
import com.simplydrawer.app.data.DrawerLogic
import com.simplydrawer.app.data.DrawerMode
import com.simplydrawer.app.data.DrawerPersistedState
import com.simplydrawer.app.data.InstalledApp
import com.simplydrawer.app.data.LaunchBehavior
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SimplyDrawerUiState(
    val isLoading: Boolean = true,
    val persisted: DrawerPersistedState = DrawerPersistedState(),
    val allApps: List<InstalledApp> = emptyList(),
    val visibleApps: List<InstalledApp> = emptyList(),
    val displayedApps: List<InstalledApp> = emptyList(),
    val availableLetters: Set<Char> = emptySet(),
    val mode: DrawerMode = DrawerMode.Tab("banking"),
    val searchQuery: String = "",
    val showSettings: Boolean = false
)

class SimplyDrawerViewModel(application: Application) : AndroidViewModel(application) {

    private val appInstance = application as SimplyDrawerApp
    private val appRepository = appInstance.appRepository
    private val prefsRepository = appInstance.prefsRepository

    private val cachedInitialApps = appRepository.loadCachedAppsSync()
    private val allAppsFlow = MutableStateFlow(cachedInitialApps)
    private val isLoadingFlow = MutableStateFlow(cachedInitialApps.isEmpty())
    private val modeFlow = MutableStateFlow<DrawerMode>(DrawerMode.Tab("banking"))
    private val searchQueryFlow = MutableStateFlow("")
    private val showSettingsFlow = MutableStateFlow(false)

    private var packageReceiver: BroadcastReceiver? = null

    val uiState: StateFlow<SimplyDrawerUiState> = combine(
        isLoadingFlow,
        prefsRepository.stateFlow,
        allAppsFlow,
        modeFlow,
        searchQueryFlow,
        showSettingsFlow
    ) { values ->
        val isLoading = values[0] as Boolean
        val persisted = values[1] as DrawerPersistedState
        @Suppress("UNCHECKED_CAST")
        val allApps = values[2] as List<InstalledApp>
        val rawMode = values[3] as DrawerMode
        val searchQuery = values[4] as String
        val showSettings = values[5] as Boolean

        val safeMode = when (rawMode) {
            is DrawerMode.Tab -> {
                val exists = persisted.tabs.any { it.id == rawMode.tabId }
                if (exists) rawMode else DrawerMode.Tab(persisted.tabs.firstOrNull()?.id ?: "")
            }
            else -> rawMode
        }

        val visible = DrawerLogic.visibleApps(allApps, persisted.hiddenComponents)
        val displayed = DrawerLogic.filterApps(
            visibleApps = visible,
            mode = safeMode,
            assignments = persisted.assignments,
            recentComponents = persisted.recentComponents,
            searchQuery = searchQuery,
            appSortOrder = persisted.settings.appSortOrder,
            manualOrders = persisted.manualOrders
        )
        val availableLetters = DrawerLogic.availableLetters(visible)

        SimplyDrawerUiState(
            isLoading = isLoading,
            persisted = persisted,
            allApps = allApps,
            visibleApps = visible,
            displayedApps = displayed,
            availableLetters = availableLetters,
            mode = safeMode,
            searchQuery = searchQuery,
            showSettings = showSettings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SimplyDrawerUiState(
            isLoading = cachedInitialApps.isEmpty(),
            allApps = cachedInitialApps,
            visibleApps = cachedInitialApps,
            availableLetters = DrawerLogic.availableLetters(cachedInitialApps)
        )
    )

    init {
        viewModelScope.launch {
            val persisted = prefsRepository.stateFlow.first()
            applyLaunchTab(persisted)

            // Pre-warm icons for the active tab immediately from disk cache
            if (cachedInitialApps.isNotEmpty()) {
                val activeTabId = (modeFlow.value as? DrawerMode.Tab)?.tabId
                val launchApps = if (activeTabId != null) {
                    cachedInitialApps.filter { persisted.assignments[it.componentKey] == activeTabId }
                } else {
                    cachedInitialApps.take(25)
                }
                launch { appRepository.prewarmIcons(launchApps) }
            }

            // Silently sync fresh app list from PackageManager in background
            refreshApps(clearIcons = false)
        }
        packageReceiver = appRepository.registerPackageReceiver {
            refreshApps(clearIcons = false)
        }
    }

    override fun onCleared() {
        packageReceiver?.let { receiver ->
            runCatching { getApplication<Application>().unregisterReceiver(receiver) }
        }
        super.onCleared()
    }

    fun onDrawerReopened() {
        viewModelScope.launch {
            val persisted = prefsRepository.stateFlow.first()
            applyLaunchTab(persisted)
            searchQueryFlow.value = ""
            showSettingsFlow.value = false
        }
    }

    private fun applyLaunchTab(persisted: DrawerPersistedState) {
        val targetTabId = when (persisted.settings.launchBehavior) {
            LaunchBehavior.FIRST_TAB -> persisted.tabs.firstOrNull()?.id
            LaunchBehavior.LAST_TAB -> persisted.tabs.firstOrNull { it.id == persisted.lastTabId }?.id
                ?: persisted.tabs.firstOrNull()?.id
        }
        if (targetTabId != null) {
            modeFlow.value = DrawerMode.Tab(targetTabId)
        }
    }

    fun refreshApps(clearIcons: Boolean = false) {
        viewModelScope.launch {
            if (clearIcons) appRepository.clearIconCache(clearDisk = true)
            val apps = appRepository.loadInstalledApps()
            allAppsFlow.value = apps
            isLoadingFlow.value = false

            val installedKeys = apps.mapTo(mutableSetOf()) { it.componentKey }
            prefsRepository.updateState { current ->
                DrawerLogic.cleanupUninstalled(current, installedKeys)
            }
        }
    }

    fun getCachedIconSync(componentKey: String): ImageBitmap? = appRepository.getCachedIconSync(componentKey)

    suspend fun loadIcon(app: InstalledApp): ImageBitmap? = appRepository.loadAppIcon(app)

    fun selectTab(tabId: String) {
        modeFlow.value = DrawerMode.Tab(tabId)
        searchQueryFlow.value = ""
        viewModelScope.launch {
            prefsRepository.updateState { it.copy(lastTabId = tabId) }
        }
    }

    fun swipeTab(delta: Int) {
        val currentMode = modeFlow.value as? DrawerMode.Tab ?: return
        val tabs = uiState.value.persisted.tabs
        val idx = tabs.indexOfFirst { it.id == currentMode.tabId }
        if (idx == -1) return
        val nextIdx = (idx + delta).coerceIn(0, tabs.lastIndex)
        if (nextIdx != idx) {
            selectTab(tabs[nextIdx].id)
        }
    }

    fun selectLetter(letter: Char) {
        modeFlow.value = DrawerMode.Letter(letter)
        searchQueryFlow.value = ""
    }

    fun selectRecent() {
        modeFlow.value = DrawerMode.Recent
        searchQueryFlow.value = ""
    }

    fun openSearch() {
        modeFlow.value = DrawerMode.Search
        searchQueryFlow.value = ""
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun openSettings() {
        showSettingsFlow.value = true
    }

    fun closeSettings() {
        showSettingsFlow.value = false
    }

    fun handleSmartBack(): Boolean {
        if (showSettingsFlow.value) {
            showSettingsFlow.value = false
            return true
        }
        if (modeFlow.value !is DrawerMode.Tab) {
            val persisted = uiState.value.persisted
            val fallbackId = persisted.tabs.firstOrNull { it.id == persisted.lastTabId }?.id
                ?: persisted.tabs.firstOrNull()?.id
            if (fallbackId != null) {
                modeFlow.value = DrawerMode.Tab(fallbackId)
                searchQueryFlow.value = ""
                return true
            }
        }
        return false
    }

    fun recordAppLaunched(componentKey: String) {
        viewModelScope.launch {
            prefsRepository.updateState { current ->
                current.copy(
                    recentComponents = DrawerLogic.recordRecent(current.recentComponents, componentKey)
                )
            }
        }
    }

    fun assignAppToTab(componentKey: String, tabId: String?) {
        viewModelScope.launch {
            prefsRepository.updateState { current ->
                current.copy(
                    assignments = DrawerLogic.assignAppToTab(current.assignments, componentKey, tabId),
                    manualOrders = DrawerLogic.updateManualOrderOnAssign(current.manualOrders, componentKey, tabId)
                )
            }
        }
    }

    fun reorderAppInTab(tabId: String, fromKey: String, toKey: String) {
        val currentDisplayedKeys = uiState.value.displayedApps.map { it.componentKey }
        viewModelScope.launch {
            prefsRepository.updateState { current ->
                current.copy(
                    manualOrders = DrawerLogic.reorderAppInTab(
                        currentManualOrders = current.manualOrders,
                        tabId = tabId,
                        currentDisplayedKeys = currentDisplayedKeys,
                        fromKey = fromKey,
                        toKey = toKey
                    )
                )
            }
        }
    }

    fun hideApp(componentKey: String) {
        viewModelScope.launch {
            prefsRepository.updateState { current ->
                current.copy(hiddenComponents = current.hiddenComponents + componentKey)
            }
        }
    }

    fun unhideApp(componentKey: String) {
        viewModelScope.launch {
            prefsRepository.updateState { current ->
                current.copy(hiddenComponents = current.hiddenComponents - componentKey)
            }
        }
    }

    fun clearRecents() {
        viewModelScope.launch {
            prefsRepository.updateState { it.copy(recentComponents = emptyList()) }
        }
    }

    fun addTab(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val newTab = CategoryTab(id = "tab_${System.currentTimeMillis()}", name = trimmed)
        viewModelScope.launch {
            prefsRepository.updateState { current ->
                current.copy(tabs = current.tabs + newTab)
            }
        }
    }

    fun renameTab(tabId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            prefsRepository.updateState { current ->
                current.copy(
                    tabs = current.tabs.map { if (it.id == tabId) it.copy(name = trimmed) else it }
                )
            }
        }
    }

    fun deleteTab(tabId: String) {
        viewModelScope.launch {
            prefsRepository.updateState { current ->
                if (current.tabs.size <= 1) return@updateState current
                val remaining = current.tabs.filterNot { it.id == tabId }
                val cleanedAssignments = current.assignments.filterValues { it != tabId }
                val cleanedManualOrders = current.manualOrders - tabId
                val nextLast = if (current.lastTabId == tabId) remaining.first().id else current.lastTabId
                current.copy(
                    tabs = remaining,
                    assignments = cleanedAssignments,
                    manualOrders = cleanedManualOrders,
                    lastTabId = nextLast
                )
            }
        }
    }

    fun moveTab(index: Int, delta: Int) {
        viewModelScope.launch {
            prefsRepository.updateState { current ->
                val target = index + delta
                if (index !in current.tabs.indices || target !in current.tabs.indices) return@updateState current
                val mutable = current.tabs.toMutableList()
                val item = mutable.removeAt(index)
                mutable.add(target, item)
                current.copy(tabs = mutable)
            }
        }
    }

    fun updateAccent(preset: AccentPreset) {
        viewModelScope.launch {
            prefsRepository.updateState { it.copy(settings = it.settings.copy(accentPreset = preset)) }
        }
    }

    fun updatePanelAlpha(alpha: Float) {
        viewModelScope.launch {
            prefsRepository.updateState {
                it.copy(settings = it.settings.copy(panelAlpha = alpha.coerceIn(0.50f, 0.96f)))
            }
        }
    }

    fun updateGridColumns(columns: Int) {
        viewModelScope.launch {
            prefsRepository.updateState {
                it.copy(settings = it.settings.copy(gridColumns = columns.coerceIn(4, 6)))
            }
        }
    }

    fun updateNameStyle(style: AppNameStyle) {
        viewModelScope.launch {
            prefsRepository.updateState { it.copy(settings = it.settings.copy(appNameStyle = style)) }
        }
    }

    fun updateLaunchBehavior(behavior: LaunchBehavior) {
        viewModelScope.launch {
            prefsRepository.updateState { it.copy(settings = it.settings.copy(launchBehavior = behavior)) }
        }
    }

    fun updateAppSortOrder(order: AppSortOrder) {
        viewModelScope.launch {
            prefsRepository.updateState { it.copy(settings = it.settings.copy(appSortOrder = order)) }
        }
    }

    fun updateAutoClose(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.updateState { it.copy(settings = it.settings.copy(autoCloseAfterLaunch = enabled)) }
        }
    }

    fun updateHaptic(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.updateState { it.copy(settings = it.settings.copy(hapticFeedback = enabled)) }
        }
    }

    fun exportBackupJson(): String = prefsRepository.exportToJson(uiState.value.persisted)

    fun importBackupJson(rawJson: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val parsed = prefsRepository.parseFromJson(rawJson)
            if (parsed.isSuccess) {
                val restored = parsed.getOrThrow()
                prefsRepository.updateState { restored }
                applyLaunchTab(restored)
                onResult(Result.success(Unit))
            } else {
                onResult(Result.failure(parsed.exceptionOrNull() ?: IllegalArgumentException("JSON tidak valid")))
            }
        }
    }
}
