package app.lawnchair.allapps.colors

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import app.lawnchair.flowerpot.Flowerpot
import com.android.launcher3.model.data.AppInfo

/**
 * A drawer category: a stable [id] (the Flowerpot file name, e.g. `SOCIAL`) and a localised [label].
 */
data class AppCategory(val id: String, val label: String, val apps: List<AppInfo>)

/**
 * Sorts apps into categories for the Colors drawer layout.
 *
 * Uses Lawnchair's on-device Flowerpot rules first, then the category an app declares in its
 * manifest ([ApplicationInfo.category]). Every app lands in at most one category; apps that match
 * nothing only appear in the "All" tab.
 */
object ColorsCategorizer {

    /** Maps manifest categories to the matching Flowerpot category id. */
    private val manifestCategoryToPot = mapOf(
        ApplicationInfo.CATEGORY_GAME to "GAME",
        ApplicationInfo.CATEGORY_AUDIO to "MUSIC",
        ApplicationInfo.CATEGORY_VIDEO to "VIDEO",
        ApplicationInfo.CATEGORY_IMAGE to "PHOTOGRAPHY",
        ApplicationInfo.CATEGORY_SOCIAL to "SOCIAL",
        ApplicationInfo.CATEGORY_NEWS to "NEWS",
        ApplicationInfo.CATEGORY_MAPS to "MAPS_AND_NAVIGATION",
        ApplicationInfo.CATEGORY_PRODUCTIVITY to "PRODUCTIVITY",
    )

    fun categorize(context: Context, apps: List<AppInfo>): List<AppCategory> {
        val manager = Flowerpot.Manager.getInstance(context)
        val pots = manager.getAllPots().sortedBy { it.name }
        val assigned = HashSet<String>()
        val byPot = LinkedHashMap<String, MutableList<AppInfo>>()

        pots.forEach { pot ->
            pot.categorizeApps(apps).values.flatten().forEach { app ->
                if (assigned.add(app.toComponentKey().toString())) {
                    byPot.getOrPut(pot.name) { mutableListOf() }.add(app)
                }
            }
        }

        val pm = context.packageManager
        apps.forEach { app ->
            val key = app.toComponentKey().toString()
            if (key in assigned) return@forEach
            val potName = manifestCategory(pm, app)?.let(manifestCategoryToPot::get) ?: return@forEach
            assigned.add(key)
            byPot.getOrPut(potName) { mutableListOf() }.add(app)
        }

        return byPot.mapNotNull { (id, list) ->
            val pot = manager.getPot(id, forceLoad = false) ?: return@mapNotNull null
            AppCategory(id, pot.displayName, list)
        }
    }

    /**
     * Sorts [categories] by the user's [order] (comma-separated ids, see
     * [app.lawnchair.preferences.PreferenceManager.colorsCategoryOrder]). Categories not in it
     * follow, largest first.
     */
    fun sortByUserOrder(categories: List<AppCategory>, order: String): List<AppCategory> {
        val rank = order.split(',').withIndex().associate { it.value to it.index }
        return categories.sortedWith(
            compareBy<AppCategory> { rank[it.id] ?: Int.MAX_VALUE }
                .thenByDescending { it.apps.size }
                .thenBy { it.label },
        )
    }

    private fun manifestCategory(pm: PackageManager, app: AppInfo): Int? {
        val pkg = app.targetPackage ?: return null
        return runCatching { pm.getApplicationInfo(pkg, 0).category }
            .getOrNull()
            ?.takeIf { it != ApplicationInfo.CATEGORY_UNDEFINED }
    }
}
