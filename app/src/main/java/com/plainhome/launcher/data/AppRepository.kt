package com.plainhome.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Discovers launchable apps in the current user profile on a background thread
 * and listens for install/uninstall changes via Android's LauncherApps API.
 */
class AppRepository(
    context: Context,
    private val onAppsUpdated: (List<AppEntry>) -> Unit
) {

    private val appContext = context.applicationContext
    private val packageManager: PackageManager = appContext.packageManager
    private val launcherApps: LauncherApps? = appContext.getSystemService(LauncherApps::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()

    @Volatile
    private var isStarted = false

    private val coalescedRefreshRunnable = Runnable { refresh() }

    private val launcherCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = scheduleRefresh()
        override fun onPackageAdded(packageName: String, user: UserHandle) = scheduleRefresh()
        override fun onPackageChanged(packageName: String, user: UserHandle) = scheduleRefresh()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = scheduleRefresh()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = scheduleRefresh()
    }

    fun start() {
        if (!isStarted) {
            isStarted = true
            launcherApps?.registerCallback(launcherCallback, mainHandler)
        }
        refresh()
    }

    fun stop() {
        if (isStarted) {
            isStarted = false
            mainHandler.removeCallbacks(coalescedRefreshRunnable)
            launcherApps?.unregisterCallback(launcherCallback)
        }
        executor.shutdownNow()
    }

    private fun scheduleRefresh() {
        if (!isStarted) return
        mainHandler.removeCallbacks(coalescedRefreshRunnable)
        mainHandler.postDelayed(coalescedRefreshRunnable, REFRESH_DEBOUNCE_MS)
    }

    fun refresh() {
        if (executor.isShutdown) return
        executor.execute {
            val apps = queryLaunchableApps()
            mainHandler.post {
                if (isStarted) {
                    onAppsUpdated(apps)
                }
            }
        }
    }

    fun launchApp(context: Context, componentName: ComponentName, userHandle: UserHandle): Boolean =
        AppLauncher.launch(context, componentName, userHandle)

    private fun queryLaunchableApps(): List<AppEntry> {
        val selfPackage = appContext.packageName
        val currentUser = Process.myUserHandle()

        val rawEntries = if (launcherApps != null) {
            launcherApps.getActivityList(null, currentUser).mapNotNull { info ->
                val pkg = info.applicationInfo.packageName
                if (pkg == selfPackage) return@mapNotNull null
                val label = info.label?.toString()?.trim().orEmpty().ifEmpty { pkg }
                AppEntry(
                    label = label,
                    packageName = pkg,
                    componentName = info.componentName,
                    userHandle = info.user
                )
            }
        } else {
            val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(mainIntent, 0).mapNotNull { resolveInfo ->
                val activityInfo = resolveInfo.activityInfo ?: return@mapNotNull null
                val pkg = activityInfo.packageName
                if (pkg == selfPackage) return@mapNotNull null
                val label = resolveInfo.loadLabel(packageManager).toString().trim().ifEmpty { pkg }
                AppEntry(
                    label = label,
                    packageName = pkg,
                    componentName = ComponentName(pkg, activityInfo.name),
                    userHandle = currentUser
                )
            }
        }

        return AppListFilter.sortAlphabetically(
            items = rawEntries,
            labelSelector = { it.label },
            tieBreakerSelector = { it.componentName.flattenToShortString() }
        )
    }

    private companion object {
        const val REFRESH_DEBOUNCE_MS = 150L
    }
}
