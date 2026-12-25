package app.lawnchair.ui.preferences.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.lawnchair.allapps.DrawerSortOrder
import app.lawnchair.preferences.getAdapter
import app.lawnchair.preferences2.preferenceManager2
import app.lawnchair.ui.preferences.components.controls.ListPreference
import app.lawnchair.ui.preferences.components.controls.ListPreferenceEntry
import com.android.launcher3.R

private val drawerSortOrderEntries = listOf(
    ListPreferenceEntry(DrawerSortOrder.NAME) { stringResource(R.string.drawer_sort_order_name) },
    ListPreferenceEntry(DrawerSortOrder.RECENTLY_INSTALLED) {
        stringResource(R.string.drawer_sort_order_recently_installed)
    },
    ListPreferenceEntry(DrawerSortOrder.ICON_COLOR) { stringResource(R.string.drawer_sort_order_icon_color) },
)

@Composable
fun DrawerSortOrderPreference() {
    ListPreference(
        adapter = preferenceManager2().drawerSortOrder.getAdapter(),
        entries = drawerSortOrderEntries,
        label = stringResource(R.string.drawer_sort_order_label),
    )
}
