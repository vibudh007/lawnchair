package app.lawnchair.folder

import android.app.Activity
import androidx.lifecycle.lifecycleScope
import app.lawnchair.BlankActivity
import app.lawnchair.LawnchairLauncher
import app.lawnchair.ui.preferences.PreferenceActivity
import app.lawnchair.ui.preferences.navigation.FolderPickApps
import com.android.launcher3.LauncherSettings.Favorites.ITEM_TYPE_APPLICATION
import com.android.launcher3.folder.Folder
import com.android.launcher3.util.ComponentKey
import kotlinx.coroutines.launch

/** The "+" button of home screen folders: picks apps in settings, then adds them to the folder. */
object AddAppsToFolder {

    const val EXTRA_COMPONENT_KEYS = "component_keys"

    @JvmStatic
    fun start(launcher: LawnchairLauncher, folder: Folder) {
        val currentKeys = folder.info.getContents()
            .filter { it.itemType == ITEM_TYPE_APPLICATION }
            .mapNotNull { item -> item.targetComponent?.let { ComponentKey(it, item.user).toString() } }
        val intent = PreferenceActivity.createIntent(launcher, FolderPickApps(currentKeys))

        launcher.lifecycleScope.launch {
            val result = BlankActivity.startBlankActivityForResult(launcher, intent)
            if (result.resultCode != Activity.RESULT_OK) return@launch
            val appsStore = launcher.appsView.appsStore
            val apps = result.data?.getStringArrayListExtra(EXTRA_COMPONENT_KEYS).orEmpty()
                .mapNotNull { key -> ComponentKey.fromString(key)?.let(appsStore::getApp) }
            apps.forEach { app -> folder.addFolderContent(app.makeWorkspaceItem(launcher)) }
            // Leaving the launcher for the picker closed the folder, so show the apps just added.
            if (apps.isNotEmpty() && !folder.isOpen && !folder.isDestroyed) folder.animateOpenOnLastPage()
        }
    }
}
