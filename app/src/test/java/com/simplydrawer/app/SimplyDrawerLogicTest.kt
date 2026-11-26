package com.simplydrawer.app

import com.simplydrawer.app.data.AppSortOrder
import com.simplydrawer.app.data.DrawerLogic
import com.simplydrawer.app.data.DrawerMode
import com.simplydrawer.app.data.DrawerPersistedState
import com.simplydrawer.app.data.InstalledApp
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SimplyDrawerLogicTest {

    private val sampleApps = listOf(
        InstalledApp("com.bca/Main", "com.bca", "Main", "BCA mobile"),
        InstalledApp("com.brimo/Main", "com.brimo", "Main", "BRImo"),
        InstalledApp("com.jago/Main", "com.jago", "Main", "Jago"),
        InstalledApp("com.chatgpt/Main", "com.chatgpt", "Main", "ChatGPT"),
        InstalledApp("com.claude/Main", "com.claude", "Main", "Claude"),
        InstalledApp("com.onepass/Main", "com.onepass", "Main", "1Password")
    )

    @Test
    fun letterBuckets_groupNumbersUnderHashAndLettersLowercase() {
        val letters = DrawerLogic.availableLetters(sampleApps)
        assertTrue('#' in letters)
        assertTrue('b' in letters)
        assertTrue('c' in letters)
        assertFalse('q' in letters)
    }

    @Test
    fun oneAppOneTab_movesAppCleanlyWithoutDuplication() {
        val initial = DrawerLogic.assignAppToTab(emptyMap(), "com.bca/Main", "banking")
        assertEquals("banking", initial["com.bca/Main"])

        val moved = DrawerLogic.assignAppToTab(initial, "com.bca/Main", "work")
        assertEquals("work", moved["com.bca/Main"])
        assertEquals(1, moved.size)
    }

    @Test
    fun filterApps_supportsAlphabeticalAndManualOrdering() {
        val assignments = mapOf(
            "com.brimo/Main" to "banking",
            "com.bca/Main" to "banking",
            "com.jago/Main" to "banking"
        )

        val alphaApps = DrawerLogic.filterApps(
            visibleApps = sampleApps,
            mode = DrawerMode.Tab("banking"),
            assignments = assignments,
            recentComponents = emptyList(),
            searchQuery = "",
            appSortOrder = AppSortOrder.ALPHABETICAL
        )
        assertEquals(listOf("BCA mobile", "BRImo", "Jago"), alphaApps.map { it.label })

        val reordered = DrawerLogic.reorderAppInTab(
            currentManualOrders = emptyMap(),
            tabId = "banking",
            currentDisplayedKeys = listOf("com.bca/Main", "com.brimo/Main", "com.jago/Main"),
            fromKey = "com.jago/Main",
            toKey = "com.bca/Main"
        )
        val manualApps = DrawerLogic.filterApps(
            visibleApps = sampleApps,
            mode = DrawerMode.Tab("banking"),
            assignments = assignments,
            recentComponents = emptyList(),
            searchQuery = "",
            appSortOrder = AppSortOrder.MANUAL,
            manualOrders = reordered
        )
        assertEquals(listOf("Jago", "BCA mobile", "BRImo"), manualApps.map { it.label })
    }

    @Test
    fun backupJsonRoundTrip_preservesManualOrdersAndAssignments() {
        val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }
        val original = DrawerPersistedState(
            assignments = mapOf("com.bca/Main" to "banking", "com.jago/Main" to "banking"),
            manualOrders = mapOf("banking" to listOf("com.jago/Main", "com.bca/Main")),
            hiddenComponents = setOf("com.onepass/Main")
        )
        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<DrawerPersistedState>(encoded)
        assertEquals(original, decoded)
    }
}
