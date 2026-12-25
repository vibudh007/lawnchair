package app.lawnchair.allapps

import android.content.Context
import android.content.pm.PackageManager
import app.lawnchair.allapps.colors.AppColorBucket
import com.android.launcher3.model.data.AppInfo

/** How apps are ordered in the app drawer. */
object DrawerSortOrder {
    const val NAME = "name"
    const val RECENTLY_INSTALLED = "recently_installed"
    const val ICON_COLOR = "icon_color"

    /**
     * Returns a comparator for [order]. Ties, and [NAME] itself, fall back to [nameComparator]
     * so the list stays stable and predictable.
     */
    fun comparator(
        context: Context,
        order: String,
        nameComparator: Comparator<AppInfo>,
    ): Comparator<AppInfo> = when (order) {
        RECENTLY_INSTALLED -> {
            val installTimes = mutableMapOf<String, Long>()
            compareByDescending<AppInfo> { app ->
                val packageName = app.targetPackage ?: return@compareByDescending 0L
                installTimes.getOrPut(packageName) { firstInstallTime(context, packageName) }
            }.then(nameComparator)
        }

        ICON_COLOR -> compareBy<AppInfo> { AppColorBucket.of(it).ordinal }.then(nameComparator)

        else -> nameComparator
    }

    private fun firstInstallTime(context: Context, packageName: String): Long = try {
        context.packageManager.getPackageInfo(packageName, 0).firstInstallTime
    } catch (_: PackageManager.NameNotFoundException) {
        0L
    }
}
