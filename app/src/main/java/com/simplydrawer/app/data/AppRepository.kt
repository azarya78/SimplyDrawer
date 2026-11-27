package com.simplydrawer.app.data

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

class AppRepository(private val context: Context) {

    private val iconCache = object : LruCache<String, ImageBitmap>(220) {}

    @Volatile
    private var memoryApps: List<InstalledApp> = emptyList()

    private val cacheJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    private val appsCacheFile: File
        get() = File(context.cacheDir, "apps_cache_v1.json")

    private val iconsCacheDir: File
        get() = File(context.cacheDir, "icons_cache_v1").apply { if (!exists()) mkdirs() }

    /**
     * Fast synchronous read from RAM or disk cache so Frame 1 renders immediately
     * without waiting for PackageManager.
     */
    fun loadCachedAppsSync(): List<InstalledApp> {
        if (memoryApps.isNotEmpty()) return memoryApps
        val diskApps = runCatching {
            val file = appsCacheFile
            if (!file.exists()) return@runCatching emptyList()
            cacheJson.decodeFromString<List<InstalledApp>>(file.readText(Charsets.UTF_8))
        }.getOrDefault(emptyList())
        if (diskApps.isNotEmpty()) {
            memoryApps = diskApps
        }
        return diskApps
    }

    /**
     * Synchronous RAM cache lookup so already-loaded icons render on Frame 1 with zero flicker.
     */
    fun getCachedIconSync(componentKey: String): ImageBitmap? = iconCache.get(componentKey)

    suspend fun loadInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val selfPackage = context.packageName
        val apps = resolved
            .mapNotNull { info ->
                val activityInfo = info.activityInfo ?: return@mapNotNull null
                val pkg = activityInfo.packageName ?: return@mapNotNull null
                val act = activityInfo.name ?: return@mapNotNull null
                if (pkg == selfPackage) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
                InstalledApp(
                    componentKey = "$pkg/$act",
                    packageName = pkg,
                    activityName = act,
                    label = label
                )
            }
            .distinctBy { it.componentKey }
            .sortedBy { it.label.lowercase() }

        memoryApps = apps
        runCatching {
            appsCacheFile.writeText(cacheJson.encodeToString(apps), Charsets.UTF_8)
        }
        apps
    }

    suspend fun loadAppIcon(app: InstalledApp): ImageBitmap? = withContext(Dispatchers.IO) {
        iconCache.get(app.componentKey)?.let { return@withContext it }

        // 1. Try fast disk cache first (~1-2ms vs slow PackageManager drawable decode)
        val iconFile = iconCacheFile(app.componentKey)
        if (iconFile.exists()) {
            val decoded = runCatching {
                BitmapFactory.decodeFile(iconFile.absolutePath)?.asImageBitmap()
            }.getOrNull()
            if (decoded != null) {
                iconCache.put(app.componentKey, decoded)
                return@withContext decoded
            }
        }

        // 2. Fallback to PackageManager and persist to disk cache
        runCatching {
            val component = ComponentName(app.packageName, app.activityName)
            val drawable = context.packageManager.getActivityIcon(component)
            val bitmap = drawableToBitmap(drawable, 128)
            saveBitmapToDisk(bitmap, iconFile)
            val imageBitmap = bitmap.asImageBitmap()
            iconCache.put(app.componentKey, imageBitmap)
            imageBitmap
        }.getOrNull()
    }

    /**
     * Pre-warms a batch of icons (e.g. active tab apps) in parallel on IO threads.
     */
    suspend fun prewarmIcons(apps: List<InstalledApp>) = withContext(Dispatchers.IO) {
        coroutineScope {
            apps.take(30).map { app ->
                async { loadAppIcon(app) }
            }.awaitAll()
        }
    }

    fun clearIconCache(clearDisk: Boolean = false) {
        iconCache.evictAll()
        if (clearDisk) {
            runCatching {
                iconsCacheDir.listFiles()?.forEach { it.delete() }
                if (appsCacheFile.exists()) appsCacheFile.delete()
            }
            memoryApps = emptyList()
        }
    }

    fun registerPackageReceiver(onPackagesChanged: () -> Unit): BroadcastReceiver {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                clearIconCache(clearDisk = true)
                onPackagesChanged()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        return receiver
    }

    private fun iconCacheFile(componentKey: String): File {
        val safeName = componentKey.hashCode().toUInt().toString(16)
        return File(iconsCacheDir, "$safeName.webp")
    }

    private fun saveBitmapToDisk(bitmap: Bitmap, file: File) {
        runCatching {
            FileOutputStream(file).use { out ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 90, out)
                } else {
                    @Suppress("DEPRECATION")
                    bitmap.compress(Bitmap.CompressFormat.WEBP, 90, out)
                }
            }
        }
    }

    private fun drawableToBitmap(drawable: Drawable, targetSizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, targetSizePx, targetSizePx, true)
        }
        val bitmap = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
