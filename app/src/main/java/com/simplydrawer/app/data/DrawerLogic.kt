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
        searchQuery: String
    ): List<InstalledApp> {
        return when (mode) {
            is DrawerMode.Tab -> visibleApps
                .filter { assignments[it.componentKey] == mode.tabId }
                .sortedBy { it.label.lowercase() }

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
            hiddenComponents = state.hiddenComponents.filterTo(mutableSetOf()) { it in installedKeys },
            recentComponents = state.recentComponents.filter { it in installedKeys }
        )
    }
}
