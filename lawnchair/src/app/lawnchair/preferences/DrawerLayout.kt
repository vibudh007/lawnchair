package app.lawnchair.preferences

/**
 * Values of [PreferenceManager.drawerLayout].
 */
object DrawerLayout {
    /** Plain alphabetical list, with optional user-made drawer folders. */
    const val DEFAULT = "default"

    /** Apps grouped into automatic category folders. */
    const val CADDY = "caddy"

    /** Alphabetical list with category tabs and a color filter bar. */
    const val COLORS = "colors"
}

fun PreferenceManager.isColorsDrawer() = drawerLayout.get() == DrawerLayout.COLORS
fun PreferenceManager.isCaddyDrawer() = drawerLayout.get() == DrawerLayout.CADDY
