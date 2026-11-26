package com.simplydrawer.app.data

object DrawerLogic {

    fun visibleApps(
        allApps: List<InstalledApp>,
        hiddenComponents: Set<String>
    ): List<InstalledApp> {
        return allApps.filterNot { it.componentKey in hiddenComponents }
    }

    fun availableLetters(visibleApps: List<InstalledApp>): Set<Char> {
        return visibleApps.mapTo(mutableSetOf()) { it.letterBucket }
    }

    fun filterApps(
        visibleApps: List<InstalledApp>,
        mode: DrawerMode,
        assignments: Map<String, String>,
        recentComponents: List<String>,
        searchQuery: String,
        appSortOrder: AppSortOrder = AppSortOrder.ALPHABETICAL,
        manualOrders: Map<String, List<String>> = emptyMap()
    ): List<InstalledApp> {
        return when (mode) {
            is DrawerMode.Tab -> {
                val tabApps = visibleApps.filter { assignments[it.componentKey] == mode.tabId }
                if (appSortOrder == AppSortOrder.MANUAL) {
                    val orderList = manualOrders[mode.tabId].orEmpty()
                    val orderIndex = orderList.withIndex().associate { it.value to it.index }
                    tabApps.sortedWith(
                        compareBy<InstalledApp> { orderIndex[it.componentKey] ?: Int.MAX_VALUE }
                            .thenBy { it.label.lowercase() }
                    )
                } else {
                    tabApps.sortedBy { it.label.lowercase() }
                }
            }

            is DrawerMode.Letter -> visibleApps
                .filter { it.letterBucket == mode.char }
                .sortedBy { it.label.lowercase() }

            DrawerMode.Recent -> {
                val byKey = visibleApps.associateBy { it.componentKey }
                recentComponents.mapNotNull { byKey[it] }
            }

            DrawerMode.Search -> {
                val q = searchQuery.trim().lowercase()
                if (q.isEmpty()) {
                    visibleApps.sortedBy { it.label.lowercase() }
                } else {
                    visibleApps
                        .filter {
                            it.label.lowercase().contains(q) ||
                                it.packageName.lowercase().contains(q)
                        }
                        .sortedBy { it.label.lowercase() }
                }
            }
        }
    }

    fun assignAppToTab(
        currentAssignments: Map<String, String>,
        componentKey: String,
        tabId: String?
    ): Map<String, String> {
        val next = currentAssignments.toMutableMap()
        if (tabId == null) {
            next.remove(componentKey)
        } else {
            next[componentKey] = tabId
        }
        return next
    }

    fun updateManualOrderOnAssign(
        currentManualOrders: Map<String, List<String>>,
        componentKey: String,
        newTabId: String?
    ): Map<String, List<String>> {
        val next = currentManualOrders.mapValues { (_, list) ->
            list.filterNot { it == componentKey }
        }.toMutableMap()
        if (newTabId != null) {
            val existing = next[newTabId].orEmpty()
            next[newTabId] = existing + componentKey
        }
        return next
    }

    fun reorderAppInTab(
        currentManualOrders: Map<String, List<String>>,
        tabId: String,
        currentDisplayedKeys: List<String>,
        fromKey: String,
        toKey: String
    ): Map<String, List<String>> {
        if (fromKey == toKey) return currentManualOrders
        val mutable = currentDisplayedKeys.toMutableList()
        val fromIdx = mutable.indexOf(fromKey)
        val toIdx = mutable.indexOf(toKey)
        if (fromIdx == -1 || toIdx == -1) return currentManualOrders
        val moved = mutable.removeAt(fromIdx)
        mutable.add(toIdx, moved)
        return currentManualOrders + (tabId to mutable)
    }

    fun recordRecent(
        currentRecents: List<String>,
        componentKey: String,
        maxItems: Int = 15
    ): List<String> {
        return (listOf(componentKey) + currentRecents.filterNot { it == componentKey })
            .take(maxItems)
    }

    fun cleanupUninstalled(
        state: DrawerPersistedState,
        installedKeys: Set<String>
    ): DrawerPersistedState {
        return state.copy(
            assignments = state.assignments.filterKeys { it in installedKeys },
            manualOrders = state.manualOrders.mapValues { (_, list) ->
                list.filter { it in installedKeys }
            },
            hiddenComponents = state.hiddenComponents.filterTo(mutableSetOf()) { it in installedKeys },
            recentComponents = state.recentComponents.filter { it in installedKeys }
        )
    }
}
