package app.lawnchair.allapps.colors

import android.content.Context
import app.lawnchair.preferences.PreferenceManager
import app.lawnchair.preferences.isColorsDrawer
import com.android.launcher3.model.data.AppInfo
import com.android.launcher3.util.ComponentKey

/**
 * Filter state for the Colors drawer layout: which category tab and which color are selected,
 * plus the categories computed from the current app list.
 *
 * One instance lives with each all-apps container. Views register a listener to redraw when the
 * selection or the category list changes; the app list registers to rebuild its adapter items.
 */
class ColorsDrawerState(private val context: Context) {

    fun interface Listener {
        fun onColorsDrawerStateChanged()
    }

    private val prefs = PreferenceManager.getInstance(context)
    private val listeners = LinkedHashSet<Listener>()

    /** Selected category id, or null for the "All" tab. */
    var selectedCategoryId: String? = null
        private set

    /** Selected color, or null when no color filter is active. */
    var selectedColor: AppColorBucket? = null
        private set

    /** Visible categories in display order (hidden ones removed). */
    var categories: List<AppCategory> = emptyList()
        private set

    /** Every category found, including hidden ones, for the category manager. */
    var allCategories: List<AppCategory> = emptyList()
        private set

    /** Colors that at least one app in the current tab has, in [AppColorBucket] order. */
    var availableColors: List<AppColorBucket> = emptyList()
        private set

    private var categoryKeys: Map<String, Set<ComponentKey>> = emptyMap()
    private var lastApps: List<AppInfo> = emptyList()

    val isEnabled: Boolean get() = prefs.isColorsDrawer()
    val isFiltering: Boolean get() = isEnabled && (selectedCategoryId != null || selectedColor != null)

    fun addListener(listener: Listener) {
        listeners.add(listener)
    }

    fun removeListener(listener: Listener) {
        listeners.remove(listener)
    }

    fun selectCategory(id: String?) {
        if (id == selectedCategoryId) return
        selectedCategoryId = id
        // A color picked in another tab may not exist here; drop it rather than show an empty list.
        recomputeColors()
        if (selectedColor != null && selectedColor !in availableColors) selectedColor = null
        notifyChanged()
    }

    /** Selects [bucket], or clears the color filter when it is already selected. */
    fun toggleColor(bucket: AppColorBucket) {
        selectedColor = if (selectedColor == bucket) null else bucket
        notifyChanged()
    }

    fun clear() {
        if (selectedCategoryId == null && selectedColor == null) return
        selectedCategoryId = null
        selectedColor = null
        recomputeColors()
        notifyChanged()
    }

    /**
     * Recomputes categories from the main profile's [apps]. Called by the app list whenever the
     * installed apps change; does not notify the app list itself.
     */
    fun updateApps(apps: List<AppInfo>) {
        lastApps = apps
        val found = ColorsCategorizer.categorize(context, apps)
        allCategories = applyOrder(found)
        val hidden = prefs.colorsHiddenCategories.get()
        categories = allCategories.filter { it.id !in hidden }
        categoryKeys = found.associate { cat -> cat.id to cat.apps.mapTo(HashSet()) { it.toComponentKey() } }
        if (selectedCategoryId != null && categories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = null
        }
        recomputeColors()
        if (selectedColor != null && selectedColor !in availableColors) selectedColor = null
        listeners.filterNot { it is AppListListener }.forEach { it.onColorsDrawerStateChanged() }
    }

    /** True when [app] passes the current category and color filters. */
    fun matches(app: AppInfo): Boolean {
        val categoryId = selectedCategoryId
        if (categoryId != null && categoryKeys[categoryId]?.contains(app.toComponentKey()) != true) return false
        val color = selectedColor
        return color == null || AppColorBucket.of(app) == color
    }

    fun selectedCategory(): AppCategory? = categories.firstOrNull { it.id == selectedCategoryId }

    private fun recomputeColors() {
        val categoryId = selectedCategoryId
        val inTab = if (categoryId == null) {
            lastApps
        } else {
            val keys = categoryKeys[categoryId].orEmpty()
            lastApps.filter { it.toComponentKey() in keys }
        }
        val present = inTab.mapTo(HashSet()) { AppColorBucket.of(it) }
        availableColors = AppColorBucket.entries.filter { it in present }
    }

    private fun applyOrder(found: List<AppCategory>): List<AppCategory> {
        val order = prefs.colorsCategoryOrder.get().split(',').filter { it.isNotBlank() }
        if (order.isEmpty()) return found.sortedWith(compareByDescending<AppCategory> { it.apps.size }.thenBy { it.label })
        val rank = order.withIndex().associate { it.value to it.index }
        return found.sortedWith(
            compareBy<AppCategory> { rank[it.id] ?: Int.MAX_VALUE }
                .thenByDescending { it.apps.size }
                .thenBy { it.label },
        )
    }

    private fun notifyChanged() {
        listeners.toList().forEach { it.onColorsDrawerStateChanged() }
    }

    /** Marker for the app list's listener, which must not be re-triggered by [updateApps]. */
    interface AppListListener : Listener
}
