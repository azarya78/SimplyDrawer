package com.simplydrawer.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simplydrawer.app.SimplyDrawerUiState
import com.simplydrawer.app.data.AccentPreset
import com.simplydrawer.app.data.AppNameStyle
import com.simplydrawer.app.data.AppSortOrder
import com.simplydrawer.app.data.CategoryTab
import com.simplydrawer.app.data.LaunchBehavior

@Composable
fun SettingsScreen(
    uiState: SimplyDrawerUiState,
    onClose: () -> Unit,
    onUpdateAccent: (AccentPreset) -> Unit,
    onUpdatePanelAlpha: (Float) -> Unit,
    onUpdateColumns: (Int) -> Unit,
    onUpdateNameStyle: (AppNameStyle) -> Unit,
    onUpdateLaunchBehavior: (LaunchBehavior) -> Unit,
    onUpdateAppSortOrder: (AppSortOrder) -> Unit,
    onUpdateAutoClose: (Boolean) -> Unit,
    onUpdateHaptic: (Boolean) -> Unit,
    onAddTab: (String) -> Unit,
    onRenameTab: (String, String) -> Unit,
    onDeleteTab: (String) -> Unit,
    onMoveTab: (Int, Int) -> Unit,
    onAssignAppToTab: (String, String?) -> Unit,
    onUnhideApp: (String) -> Unit,
    onClearRecents: () -> Unit,
    onRefreshApps: () -> Unit,
    onExportJsonClick: () -> Unit,
    onImportJsonClick: () -> Unit
) {
    val settings = uiState.persisted.settings
    val accent = Color(settings.accentPreset.colorHex)

    var selectedSection by remember { mutableIntStateOf(0) }
    var bulkAssignTabId by remember { mutableStateOf<String?>(null) }
    var bulkSearchQuery by remember { mutableStateOf("") }
    var onlyUncategorized by remember { mutableStateOf(false) }
    var newTabName by remember { mutableStateOf("") }
    var renamingTab by remember { mutableStateOf<CategoryTab?>(null) }
    var renameText by remember { mutableStateOf("") }

    // Dedicated Sub-Menu Screen: Bulk Assign for a specific Tab
    val activeBulkTab = bulkAssignTabId?.let { id ->
        uiState.persisted.tabs.firstOrNull { it.id == id }
    }
    if (activeBulkTab != null) {
        val uncategorizedCount = uiState.visibleApps.count { it.componentKey !in uiState.persisted.assignments }
        val q = bulkSearchQuery.trim().lowercase()
        val bulkApps = uiState.visibleApps
            .filter { (!onlyUncategorized || it.componentKey !in uiState.persisted.assignments) }
            .filter { q.isEmpty() || it.label.lowercase().contains(q) }
            .sortedBy { it.label.lowercase() }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF50B0E14))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                IconButton(onClick = {
                    bulkAssignTabId = null
                    bulkSearchQuery = ""
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali ke Manage Tabs",
                        tint = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bulk Assign: ${activeBulkTab.name}",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val assignedCount = uiState.persisted.assignments.values.count { it == activeBulkTab.id }
                    Text(
                        text = "$assignedCount aplikasi di tab ini • 1 aplikasi = 1 tab",
                        color = Color(0xFF9CA3AF),
                        fontSize = 11.sp
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                OutlinedTextField(
                    value = bulkSearchQuery,
                    onValueChange = { bulkSearchQuery = it },
                    placeholder = { Text("Cari aplikasi...", fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = Color(0xFF9CA3AF),
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OptionChip(
                    label = "Belum Masuk ($uncategorizedCount)",
                    selected = onlyUncategorized,
                    accent = accent,
                    onClick = { onlyUncategorized = !onlyUncategorized }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }
                items(bulkApps, key = { it.componentKey }) { app ->
                    val assignedTabId = uiState.persisted.assignments[app.componentKey]
                    val inThisTab = assignedTabId == activeBulkTab.id
                    val otherTabName = if (assignedTabId != null && !inThisTab) {
                        uiState.persisted.tabs.firstOrNull { it.id == assignedTabId }?.name
                    } else null

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (inThisTab) accent.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.04f))
                            .border(
                                1.dp,
                                if (inThisTab) accent.copy(alpha = 0.45f) else Color.Transparent,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                onAssignAppToTab(
                                    app.componentKey,
                                    if (inThisTab) null else activeBulkTab.id
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 11.dp)
                    ) {
                        Text(
                            text = app.label,
                            color = Color(0xFFE5E7EB),
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (otherTabName != null) {
                            Text(
                                text = otherTabName,
                                color = Color(0xFF9CA3AF),
                                fontSize = 10.sp,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (inThisTab) accent else Color.Transparent)
                                .border(
                                    1.5.dp,
                                    if (inThisTab) accent else Color(0xFF6B7280),
                                    RoundedCornerShape(6.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (inThisTab) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color(0xFF0A0D12),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF50B0E14))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = Color.White
                )
            }
            Text(
                text = "SimplyDrawer Settings",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "v1.1",
                color = Color(0xFF9CA3AF),
                fontSize = 11.sp,
                modifier = Modifier.padding(end = 8.dp)
            )
        }

        // Sub-navigation Pills
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            listOf("Tampilan & Umum", "Manage Tabs", "Backup & Hidden").forEachIndexed { idx, title ->
                val active = selectedSection == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f))
                        .border(
                            1.dp,
                            if (active) accent.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.08f),
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { selectedSection = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = if (active) Color.White else Color(0xFF9CA3AF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

        when (selectedSection) {
            0 -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { Spacer(modifier = Modifier.height(4.dp)) }

                    item {
                        SettingsCard(title = "Aksen Lighting") {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AccentPreset.entries.forEach { preset ->
                                    val sel = preset == settings.accentPreset
                                    val c = Color(preset.colorHex)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (sel) c.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f))
                                            .border(
                                                1.dp,
                                                if (sel) c.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.08f),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable { onUpdateAccent(preset) }
                                            .padding(vertical = 10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(c)
                                        )
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Text(
                                            text = preset.label.substringBefore(" "),
                                            color = if (sel) Color.White else Color(0xFF9CA3AF),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SettingsCard(title = "Transparansi Panel (${(settings.panelAlpha * 100).toInt()}%)") {
                            Slider(
                                value = settings.panelAlpha,
                                onValueChange = onUpdatePanelAlpha,
                                valueRange = 0.52f..0.95f,
                                colors = SliderDefaults.colors(
                                    thumbColor = accent,
                                    activeTrackColor = accent
                                )
                            )
                        }
                    }

                    item {
                        SettingsCard(title = "Kolom Grid & Nama Aplikasi") {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                listOf(4, 5, 6).forEach { cols ->
                                    OptionChip(
                                        label = "$cols Kolom",
                                        selected = settings.gridColumns == cols,
                                        accent = accent,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onUpdateColumns(cols) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AppNameStyle.entries.forEach { style ->
                                    OptionChip(
                                        label = style.label,
                                        selected = settings.appNameStyle == style,
                                        accent = accent,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onUpdateNameStyle(style) }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        SettingsCard(title = "Show on Launch") {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                LaunchBehavior.entries.forEach { behavior ->
                                    OptionChip(
                                        label = behavior.label,
                                        selected = settings.launchBehavior == behavior,
                                        accent = accent,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onUpdateLaunchBehavior(behavior) }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        SettingsCard(title = "Perilaku") {
                            ToggleRow(
                                title = "Auto-Close after Launch",
                                subtitle = "Tutup SimplyDrawer otomatis setelah membuka aplikasi",
                                checked = settings.autoCloseAfterLaunch,
                                accent = accent,
                                onCheckedChange = onUpdateAutoClose
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = Color.White.copy(alpha = 0.08f)
                            )
                            ToggleRow(
                                title = "Haptic Feedback",
                                subtitle = "Getaran halus saat mengetuk huruf abjad & tab",
                                checked = settings.hapticFeedback,
                                accent = accent,
                                onCheckedChange = onUpdateHaptic
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { Spacer(modifier = Modifier.height(2.dp)) }

                    // Global App Sort Order (Abjad A-Z vs Manual Arrange)
                    item {
                        SettingsCard(title = "Urutan Aplikasi di Semua Tab") {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AppSortOrder.entries.forEach { order ->
                                    OptionChip(
                                        label = order.label,
                                        selected = settings.appSortOrder == order,
                                        accent = accent,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onUpdateAppSortOrder(order) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (settings.appSortOrder == AppSortOrder.MANUAL) {
                                    "Mode Manual aktif: tekan tahan & geser (drag & drop) ikon aplikasi langsung di grid utama untuk mengubah posisinya."
                                } else {
                                    "Mode Abjad aktif: aplikasi di setiap tab otomatis tersusun rapi dari A hingga Z."
                                },
                                color = Color(0xFF9CA3AF),
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    // Add new tab
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = newTabName,
                                onValueChange = { newTabName = it },
                                placeholder = { Text("Nama tab baru...", fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (newTabName.isNotBlank()) {
                                        onAddTab(newTabName)
                                        newTabName = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF0A0D12))
                            ) {
                                Text("Tambah", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Ketuk salah satu tab untuk membuka sub-menu Bulk Assign:",
                            color = Color(0xFF9CA3AF),
                            fontSize = 11.sp
                        )
                    }

                    // Clean Tab List (each item opens dedicated Bulk Assign sub-menu)
                    items(uiState.persisted.tabs.size) { index ->
                        val tab = uiState.persisted.tabs[index]
                        val count = uiState.persisted.assignments.values.count { it == tab.id }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.045f))
                                .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(14.dp))
                                .clickable { bulkAssignTabId = tab.id }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tab.name,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "$count aplikasi • Bulk Assign",
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 11.sp
                                )
                            }
                            IconButton(
                                onClick = {
                                    renamingTab = tab
                                    renameText = tab.name
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = Color(0xFFD1D5DB), modifier = Modifier.size(16.dp))
                            }
                            if (index > 0) {
                                IconButton(
                                    onClick = { onMoveTab(index, -1) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Naik", tint = Color(0xFFD1D5DB), modifier = Modifier.size(16.dp))
                                }
                            }
                            if (uiState.persisted.tabs.size > 1) {
                                IconButton(
                                    onClick = { onDeleteTab(tab.id) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", tint = Color(0xFFFB7185), modifier = Modifier.size(16.dp))
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Buka Bulk Assign",
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }

            2 -> {
                val hiddenApps = uiState.allApps.filter { it.componentKey in uiState.persisted.hiddenComponents }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { Spacer(modifier = Modifier.height(4.dp)) }
                    item {
                        SettingsCard(title = "Backup & Restore JSON") {
                            Text(
                                text = "Simpan atau pulihkan seluruh konfigurasi tab, daftar & urutan manual aplikasi per tab, hidden apps, dan tampilan dalam file JSON.",
                                color = Color(0xFF9CA3AF),
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = onExportJsonClick,
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF0A0D12)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Export JSON", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = onImportJsonClick,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White.copy(alpha = 0.12f),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Import JSON", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }

                    item {
                        SettingsCard(title = "Riwayat & Cache") {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OptionChip(
                                    label = "Clear Recent",
                                    selected = false,
                                    accent = accent,
                                    modifier = Modifier.weight(1f),
                                    onClick = onClearRecents
                                )
                                OptionChip(
                                    label = "Refresh Apps & Icons",
                                    selected = false,
                                    accent = accent,
                                    modifier = Modifier.weight(1f),
                                    onClick = onRefreshApps
                                )
                            }
                        }
                    }

                    item {
                        SettingsCard(title = "Hidden Apps (${hiddenApps.size})") {
                            if (hiddenApps.isEmpty()) {
                                Text(
                                    text = "Belum ada aplikasi yang disembunyikan.",
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 12.sp
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    hiddenApps.forEach { app ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = app.label,
                                                color = Color(0xFFE5E7EB),
                                                fontSize = 13.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(onClick = { onUnhideApp(app.componentKey) }) {
                                                Text("Tampilkan", color = accent, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }

    renamingTab?.let { target ->
        AlertDialog(
            onDismissRequest = { renamingTab = null },
            containerColor = Color(0xFF141820),
            title = { Text("Rename Tab", color = Color.White, fontSize = 16.sp) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameTab(target.id, renameText)
                    renamingTab = null
                }) {
                    Text("Simpan", color = accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingTab = null }) {
                    Text("Batal", color = Color(0xFF9CA3AF))
                }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f))
            .border(
                1.dp,
                if (selected) accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.10f),
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else Color(0xFFD1D5DB),
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = Color(0xFF9CA3AF), fontSize = 11.sp)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF0A0D12),
                checkedTrackColor = accent
            )
        )
    }
}
