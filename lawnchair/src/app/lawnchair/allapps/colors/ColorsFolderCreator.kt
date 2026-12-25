package app.lawnchair.allapps.colors

import android.content.Context
import android.widget.Toast
import app.lawnchair.launcherNullable
import com.android.launcher3.LauncherSettings
import com.android.launcher3.LauncherState
import com.android.launcher3.R
import com.android.launcher3.model.data.FolderInfo
import com.android.launcher3.model.data.ItemInfo

/**
 * Turns a drawer category into a folder on the first home-screen page that has a free cell.
 */
object ColorsFolderCreator {

    fun addCategoryFolderToHome(context: Context, category: AppCategory) {
        val launcher = context.launcherNullable ?: return
        val workspace = launcher.workspace
        val modelWriter = launcher.modelWriter
        val cell = IntArray(2)

        val screenId = workspace.screenOrder.toArray().firstOrNull { id ->
            workspace.getScreenWithId(id)?.findCellForSpan(cell, 1, 1) == true
        }
        if (screenId == null) {
            Toast.makeText(context, R.string.colors_drawer_folder_no_space, Toast.LENGTH_SHORT).show()
            return
        }

        val folder = FolderInfo().apply { title = category.label }
        modelWriter.addItemToDatabase(
            folder,
            LauncherSettings.Favorites.CONTAINER_DESKTOP,
            screenId,
            cell[0],
            cell[1],
        )

        val columns = launcher.deviceProfile.inv.numFolderColumns.firstOrNull()?.coerceAtLeast(1) ?: 4
        category.apps.sortedBy { it.title?.toString()?.lowercase() }.forEachIndexed { rank, app ->
            val item = app.makeWorkspaceItem(context) ?: return@forEachIndexed
            item.rank = rank
            modelWriter.addItemToDatabase(item, folder.id, 0, rank % columns, rank / columns)
            folder.add(item)
        }

        launcher.bindItemsAdded(listOf<ItemInfo>(folder))
        launcher.stateManager.goToState(LauncherState.NORMAL)
        workspace.snapToPage(workspace.getPageIndexForScreenId(screenId))
        Toast.makeText(
            context,
            context.getString(R.string.colors_drawer_folder_added, category.label),
            Toast.LENGTH_SHORT,
        ).show()
    }
}
