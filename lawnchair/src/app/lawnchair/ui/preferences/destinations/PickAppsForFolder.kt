package app.lawnchair.ui.preferences.destinations

import android.app.Activity
import android.content.Intent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.lawnchair.folder.AddAppsToFolder
import app.lawnchair.preferences.getAdapter
import app.lawnchair.preferences2.preferenceManager2
import app.lawnchair.ui.preferences.LocalIsExpandedScreen
import app.lawnchair.ui.preferences.components.AppItem
import app.lawnchair.ui.preferences.components.AppItemPlaceholder
import app.lawnchair.ui.preferences.components.layout.BottomSpacer
import app.lawnchair.ui.preferences.components.layout.PreferenceLazyColumn
import app.lawnchair.ui.preferences.components.layout.PreferenceScaffold
import app.lawnchair.ui.preferences.components.layout.preferenceGroupItems
import app.lawnchair.util.appsState
import com.android.launcher3.R
import com.android.launcher3.util.MSDLPlayerWrapper
import com.google.android.msdl.data.model.MSDLToken

/**
 * Lets the user check several apps and returns their component keys to the launcher,
 * which adds them to the folder. Apps in [excludedKeys] are already in the folder, and hidden
 * apps are left out.
 */
@Composable
fun PickAppsForFolder(
    excludedKeys: Set<String>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val mMSDLPlayerWrapper = MSDLPlayerWrapper.INSTANCE.get(context)
    val allApps by appsState()
    // Hidden apps stay hidden here too, as in the app drawer.
    val hiddenApps = preferenceManager2().hiddenApps.getAdapter().state.value
    val apps = remember(allApps, excludedKeys, hiddenApps) {
        allApps.filterNot { it.key.toString().let { key -> key in excludedKeys || key in hiddenApps } }
    }
    var selectedKeys by rememberSaveable { mutableStateOf(emptyList<String>()) }

    PreferenceScaffold(
        label = stringResource(R.string.add_apps),
        modifier = modifier,
        isExpandedScreen = LocalIsExpandedScreen.current,
        bottomBar = {
            // Opaque, since the app list scrolls underneath.
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
                Button(
                    enabled = selectedKeys.isNotEmpty(),
                    onClick = {
                        val activity = context as Activity
                        val result = Intent().putStringArrayListExtra(
                            AddAppsToFolder.EXTRA_COMPONENT_KEYS,
                            ArrayList(selectedKeys),
                        )
                        activity.setResult(Activity.RESULT_OK, result)
                        activity.finish()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(all = 16.dp),
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.add_label))
                }
                BottomSpacer()
            }
        },
    ) {
        Crossfade(targetState = allApps.isNotEmpty(), label = "") { present ->
            if (present) {
                PreferenceLazyColumn(it, state = rememberLazyListState()) {
                    preferenceGroupItems(
                        items = apps,
                        isFirstChild = true,
                    ) { _, app ->
                        val key = app.key.toString()
                        AppItem(
                            app = app,
                            onClick = {
                                mMSDLPlayerWrapper.playToken(MSDLToken.TAP_MEDIUM_EMPHASIS)
                                selectedKeys = if (key in selectedKeys) selectedKeys - key else selectedKeys + key
                            },
                        ) {
                            Checkbox(
                                checked = key in selectedKeys,
                                onCheckedChange = null,
                            )
                        }
                    }
                }
            } else {
                PreferenceLazyColumn(it, enabled = false) {
                    preferenceGroupItems(
                        count = 20,
                        isFirstChild = true,
                    ) {
                        AppItemPlaceholder()
                    }
                }
            }
        }
    }
}
