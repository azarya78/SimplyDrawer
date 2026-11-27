package com.simplydrawer.app.data

import kotlinx.serialization.Serializable

@Serializable
data class CategoryTab(
    val id: String,
    val name: String
)

@Serializable
enum class AccentPreset(val label: String, val colorHex: Long) {
    EMERALD("Emerald", 0xFF34D399),
    AMBER("Warm Amber", 0xFFFBBF24),
    ICE_CYAN("Ice Cyan", 0xFF38BDF8),
    SILVER("Pure Silver", 0xFFE4E4E7)
}

@Serializable
enum class AppNameStyle(val label: String) {
    ONE_LINE("1 Baris"),
    TWO_LINES("2 Baris"),
    HIDDEN("Sembunyi")
}

@Serializable
enum class LaunchBehavior(val label: String) {
    FIRST_TAB("Tab Pertama"),
    LAST_TAB("Tab Terakhir")
}

@Serializable
enum class AppSortOrder(val label: String) {
    ALPHABETICAL("Abjad (A–Z)"),
    MANUAL("Manual Arrange")
}

@Serializable
data class DrawerSettings(
    val accentPreset: AccentPreset = AccentPreset.EMERALD,
    val panelAlpha: Float = 0.78f,
    val gridColumns: Int = 5,
    val appNameStyle: AppNameStyle = AppNameStyle.ONE_LINE,
    val launchBehavior: LaunchBehavior = LaunchBehavior.FIRST_TAB,
    val appSortOrder: AppSortOrder = AppSortOrder.ALPHABETICAL,
    val autoCloseAfterLaunch: Boolean = true,
    val hapticFeedback: Boolean = true
)

@Serializable
data class DrawerPersistedState(
    val version: Int = 2,
    val tabs: List<CategoryTab> = defaultTabs(),
    /** Map of componentKey ("package/activity") -> tabId (strictly 1 app = 1 tab) */
    val assignments: Map<String, String> = emptyMap(),
    /** Map of tabId -> ordered list of componentKeys when AppSortOrder.MANUAL is active */
    val manualOrders: Map<String, List<String>> = emptyMap(),
    val hiddenComponents: Set<String> = emptySet(),
    val recentComponents: List<String> = emptyList(),
    val lastTabId: String = "banking",
    val settings: DrawerSettings = DrawerSettings()
) {
    companion object {
        fun defaultTabs(): List<CategoryTab> = listOf(
            CategoryTab("banking", "Banking"),
            CategoryTab("work", "Work"),
            CategoryTab("social", "Social"),
            CategoryTab("shopping", "Shopping"),
            CategoryTab("tools", "Tools"),
            CategoryTab("media", "Media")
        )
    }
}

@Serializable
data class InstalledApp(
    val componentKey: String,
    val packageName: String,
    val activityName: String,
    val label: String
) {
    val letterBucket: Char
        get() {
            val ch = label.trim().firstOrNull()?.lowercaseChar() ?: '#'
            return if (ch in 'a'..'z') ch else '#'
        }
}

sealed interface DrawerMode {
    data class Tab(val tabId: String) : DrawerMode
    data class Letter(val char: Char) : DrawerMode
    data object Recent : DrawerMode
    data object Search : DrawerMode
}
