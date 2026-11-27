package com.simplydrawer.app

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simplydrawer.app.data.InstalledApp
import com.simplydrawer.app.ui.screens.DrawerScreen
import com.simplydrawer.app.ui.screens.SettingsScreen
import com.simplydrawer.app.ui.theme.SimplyDrawerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: SimplyDrawerViewModel by viewModels()

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            val payload = viewModel.exportBackupJson()
            contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(payload.toByteArray(Charsets.UTF_8))
            }
        }.onSuccess {
            toast("Backup JSON berhasil disimpan")
        }.onFailure {
            toast("Gagal menyimpan backup: ${it.message}")
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: error("File tidak dapat dibaca")
        }.onSuccess { rawJson ->
            viewModel.importBackupJson(rawJson) { res ->
                res.onSuccess { toast("Konfigurasi berhasil di-restore") }
                    .onFailure { toast("Format JSON tidak valid: ${it.message}") }
            }
        }.onFailure {
            toast("Gagal membuka file backup")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        disableWindowTransition()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BackHandler {
                val handled = viewModel.handleSmartBack()
                if (!handled) {
                    dismissDrawer()
                }
            }

            SimplyDrawerTheme(accentPreset = uiState.persisted.settings.accentPreset) {
                if (uiState.showSettings) {
                    SettingsScreen(
                        uiState = uiState,
                        onClose = { viewModel.closeSettings() },
                        onUpdateAccent = viewModel::updateAccent,
                        onUpdatePanelAlpha = viewModel::updatePanelAlpha,
                        onUpdateColumns = viewModel::updateGridColumns,
                        onUpdateNameStyle = viewModel::updateNameStyle,
                        onUpdateLaunchBehavior = viewModel::updateLaunchBehavior,
                        onUpdateAppSortOrder = viewModel::updateAppSortOrder,
                        onUpdateAutoClose = viewModel::updateAutoClose,
                        onUpdateHaptic = viewModel::updateHaptic,
                        onAddTab = viewModel::addTab,
                        onRenameTab = viewModel::renameTab,
                        onDeleteTab = viewModel::deleteTab,
                        onMoveTab = viewModel::moveTab,
                        onAssignAppToTab = viewModel::assignAppToTab,
                        onUnhideApp = viewModel::unhideApp,
                        onClearRecents = {
                            viewModel.clearRecents()
                            toast("Riwayat Recent dibersihkan")
                        },
                        onRefreshApps = {
                            viewModel.refreshApps(clearIcons = true)
                            toast("Daftar aplikasi & cache ikon disegarkan")
                        },
                        onExportJsonClick = {
                            exportBackupLauncher.launch("simplydrawer-backup.json")
                        },
                        onImportJsonClick = {
                            importBackupLauncher.launch(arrayOf("application/json", "text/plain"))
                        }
                    )
                } else {
                    DrawerScreen(
                        uiState = uiState,
                        getCachedIconSync = viewModel::getCachedIconSync,
                        loadIcon = viewModel::loadIcon,
                        onDismiss = ::dismissDrawer,
                        onLaunchApp = { app -> launchInstalledApp(app, uiState.persisted.settings.autoCloseAfterLaunch) },
                        onSelectTab = viewModel::selectTab,
                        onSwipeTab = viewModel::swipeTab,
                        onSelectLetter = viewModel::selectLetter,
                        onSelectRecent = viewModel::selectRecent,
                        onOpenSearch = viewModel::openSearch,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onCloseSearch = { viewModel.handleSmartBack() },
                        onOpenSettings = viewModel::openSettings,
                        onAssignAppToTab = viewModel::assignAppToTab,
                        onReorderApp = viewModel::reorderAppInTab,
                        onHideApp = { key ->
                            viewModel.hideApp(key)
                            toast("Aplikasi disembunyikan")
                        },
                        onOpenAppInfo = ::openAppInfo,
                        onOpenPlayStore = ::openPlayStore,
                        onUninstallApp = ::uninstallApp
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        disableWindowTransition()
        viewModel.onDrawerReopened()
    }

    private fun dismissDrawer() {
        // Keep Activity & Compose tree hot in RAM instead of destroying via finish()
        moveTaskToBack(true)
        disableWindowTransition()
    }

    private fun disableWindowTransition() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    private fun launchInstalledApp(app: InstalledApp, autoClose: Boolean) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(app.packageName, app.activityName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        runCatching {
            startActivity(intent)
            viewModel.recordAppLaunched(app.componentKey)
            if (autoClose) dismissDrawer()
        }.onFailure {
            toast("Tidak dapat membuka ${app.label}")
        }
    }

    private fun openAppInfo(app: InstalledApp) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", app.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(intent) }
    }

    private fun openPlayStore(app: InstalledApp) {
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${app.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(marketIntent)
        } catch (_: ActivityNotFoundException) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=${app.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { startActivity(webIntent) }
        }
    }

    private fun uninstallApp(app: InstalledApp) {
        val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(intent) }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
