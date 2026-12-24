package com.example.data

import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.RawAppEntry
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

class AppRegistryRepository(private val context: Context) {
    private val packageManager: PackageManager = context.packageManager
    private val selfPackage: String = context.packageName

    suspend fun loadInstalledApps(): List<RawAppEntry> = withContext(Dispatchers.IO) {
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                mainIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(mainIntent, 0)
        }

        val seenKeys = HashSet<String>(resolved.size)
        val result = ArrayList<RawAppEntry>(resolved.size)

        for (info in resolved) {
            val activityInfo = info.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            if (pkg == selfPackage) continue

            val cls = activityInfo.name ?: continue
            val key = "$pkg/$cls"
            if (!seenKeys.add(key)) continue

            val label = info.loadLabel(packageManager)?.toString()?.trim().orEmpty()
                .ifEmpty { pkg.substringAfterLast('.') }

            val androidCategory = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                activityInfo.applicationInfo?.category ?: android.content.pm.ApplicationInfo.CATEGORY_UNDEFINED
            } else {
                android.content.pm.ApplicationInfo.CATEGORY_UNDEFINED
            }
            val category = classifyApp(pkg, label, androidCategory)

            result.add(
                RawAppEntry(
                    packageName = pkg,
                    activityName = cls,
                    originalLabel = label,
                    category = category,
                )
            )
        }

        result.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.originalLabel })
        result
    }

    fun observePackageChanges(): Flow<Unit> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(Unit)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED,
        )
        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    fun launchApp(app: AppEntry): Boolean = runCatching {
        val component = ComponentName(app.packageName, app.activityName)
        val explicitIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setComponent(component)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        try {
            context.startActivity(explicitIntent)
        } catch (_: Exception) {
            val fallback = packageManager.getLaunchIntentForPackage(app.packageName)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ?: return false
            context.startActivity(fallback)
        }
        true
    }.getOrDefault(false)

    fun openAppInfo(packageName: String): Boolean = runCatching {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun openDialer(): Boolean = startSafe(
        Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )

    fun openCamera(): Boolean = startSafe(
        Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    ) || startSafe(
        Intent(MediaStore.ACTION_IMAGE_CAPTURE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )

    fun openClock(): Boolean = startSafe(
        Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    ) || startSafe(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )

    fun openCalendar(): Boolean {
        val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
        return startSafe(
            Intent(Intent.ACTION_VIEW, builder.build()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ) || startSafe(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun isDefaultLauncher(): Boolean {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.resolveActivity(
                homeIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolved?.activityInfo?.packageName == selfPackage
    }

    fun createDefaultLauncherIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun pickEssentialSeedKeys(rawApps: List<RawAppEntry>): List<String> {
        val preferredMatchers = listOf(
            listOf("phone", "dialer", "telecom"),
            listOf("message", "sms", "mms"),
            listOf("camera"),
            listOf("chrome", "browser", "firefox", "brave", "duckduckgo"),
            listOf("calendar"),
            listOf("clock", "deskclock"),
            listOf("settings"),
        )
        val chosen = mutableListOf<String>()
        for (keywords in preferredMatchers) {
            val match = rawApps.firstOrNull { app ->
                val lowerLabel = app.originalLabel.lowercase(Locale.ROOT)
                val lowerPkg = app.packageName.lowercase(Locale.ROOT)
                app.stableKey !in chosen && keywords.any { kw ->
                    lowerLabel == kw || lowerLabel.contains(kw) || lowerPkg.contains(".$kw")
                }
            }
            if (match != null) chosen.add(match.stableKey)
            if (chosen.size >= 6) break
        }
        if (chosen.isEmpty()) {
            chosen.addAll(rawApps.take(5).map { it.stableKey })
        }
        return chosen
    }

    private fun classifyApp(pkg: String, label: String, androidCategory: Int): AppCategory {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (androidCategory) {
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_IMAGE,
                -> return AppCategory.MEDIA
                ApplicationInfo.CATEGORY_PRODUCTIVITY,
                ApplicationInfo.CATEGORY_NEWS,
                -> return AppCategory.PRODUCTIVITY
                ApplicationInfo.CATEGORY_MAPS,
                ApplicationInfo.CATEGORY_ACCESSIBILITY,
                -> return AppCategory.TOOLS
            }
        }

        val p = pkg.lowercase(Locale.ROOT)
        val l = label.lowercase(Locale.ROOT)
        return when {
            listOf("phone", "dial", "message", "mms", "sms", "whatsapp", "telegram", "signal", "mail", "gmail", "outlook", "contact", "slack", "teams", "discord", "meet", "zoom", "chat").any { p.contains(it) || l.contains(it) } -> AppCategory.COMMUNICATION
            listOf("instagram", "tiktok", "facebook", "twitter", "reddit", "snapchat", "threads", "pinterest", "linkedin", "mastodon", "bluesky").any { p.contains(it) || l.contains(it) } -> AppCategory.SOCIAL
            listOf("youtube", "spotify", "music", "video", "netflix", "twitch", "camera", "gallery", "photo", "podcast", "audio", "vlc", "plex", "media", "sound").any { p.contains(it) || l.contains(it) } -> AppCategory.MEDIA
            listOf("calendar", "note", "docs", "sheets", "drive", "notion", "todo", "task", "keep", "office", "pdf", "reader", "kindle", "word", "excel", "slack", "focus", "habit", "journal").any { p.contains(it) || l.contains(it) } -> AppCategory.PRODUCTIVITY
            listOf("settings", "calc", "clock", "alarm", "files", "file", "browser", "chrome", "firefox", "brave", "map", "weather", "store", "play", "wallet", "bank", "health", "fit", "compass", "flash", "record", "translate").any { p.contains(it) || l.contains(it) } -> AppCategory.TOOLS
            listOf("game", "chess", "sudoku", "puzzle", "minecraft", "roblox", "pubg", "clash").any { p.contains(it) || l.contains(it) } -> AppCategory.GAMES
            else -> AppCategory.OTHER
        }
    }

    private fun startSafe(intent: Intent): Boolean = runCatching {
        if (intent.resolveActivity(packageManager) != null) {
            context.startActivity(intent)
            true
        } else {
            false
        }
    }.getOrDefault(false)
}
