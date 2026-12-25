package app.lawnchair.ui.preferences.destinations

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.lawnchair.allapps.colors.AppCategory
import app.lawnchair.allapps.colors.ColorsCategorizer
import app.lawnchair.preferences.getAdapter
import app.lawnchair.preferences.preferenceManager
import app.lawnchair.ui.preferences.LocalIsExpandedScreen
import app.lawnchair.ui.preferences.components.layout.PreferenceGroup
import app.lawnchair.ui.preferences.components.layout.PreferenceLayout
import app.lawnchair.ui.preferences.components.layout.PreferenceTemplate
import app.lawnchair.util.appsState
import com.android.launcher3.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lets the user show, hide and reorder the category tabs of the Colors drawer layout.
 */
@Composable
fun ColorsCategoriesPreferences(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val prefs = preferenceManager()
    val hiddenAdapter = prefs.colorsHiddenCategories.getAdapter()
    val orderAdapter = prefs.colorsCategoryOrder.getAdapter()
    val apps by appsState()
    var categories by remember { mutableStateOf<List<AppCategory>>(emptyList()) }

    LaunchedEffect(apps) {
        if (apps.isEmpty()) return@LaunchedEffect
        categories = withContext(Dispatchers.Default) {
            ColorsCategorizer.categorize(context, apps.map { it.toAppInfo(context) })
        }
    }

    // Saved order first, then any category not yet ordered, largest first (as in the drawer).
    val savedOrder = orderAdapter.state.value.split(',').filter { it.isNotBlank() }
    val ordered = categories.sortedWith(
        compareBy<AppCategory> { savedOrder.indexOf(it.id).let { i -> if (i < 0) Int.MAX_VALUE else i } }
            .thenByDescending { it.apps.size }
            .thenBy { it.label },
    )
    val hidden = hiddenAdapter.state.value

    fun saveOrder(list: List<AppCategory>) = orderAdapter.onChange(list.joinToString(",") { it.id })

    PreferenceLayout(
        label = stringResource(id = R.string.colors_drawer_categories_label),
        backArrowVisible = !LocalIsExpandedScreen.current,
        modifier = modifier,
        actions = {
            TextButton(onClick = { orderAdapter.onChange("") }) {
                Text(stringResource(R.string.colors_drawer_reset_order))
            }
        },
    ) {
        if (ordered.isEmpty()) {
            Text(
                text = stringResource(R.string.colors_drawer_categories_empty),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
            return@PreferenceLayout
        }
        PreferenceGroup(description = stringResource(R.string.colors_drawer_categories_description)) {
            ordered.forEachIndexed { index, category ->
                val visible = category.id !in hidden
                PreferenceTemplate(
                    title = { Text(category.label) },
                    description = {
                        Text(pluralStringResource(R.plurals.apps_count, category.apps.size, category.apps.size))
                    },
                    startWidget = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                enabled = index > 0,
                                onClick = {
                                    saveOrder(ordered.toMutableList().apply { add(index - 1, removeAt(index)) })
                                },
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowUp, stringResource(R.string.colors_drawer_move_up))
                            }
                            IconButton(
                                enabled = index < ordered.lastIndex,
                                onClick = {
                                    saveOrder(ordered.toMutableList().apply { add(index + 1, removeAt(index)) })
                                },
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowDown, stringResource(R.string.colors_drawer_move_down))
                            }
                        }
                    },
                    endWidget = {
                        Switch(
                            checked = visible,
                            onCheckedChange = { show ->
                                hiddenAdapter.onChange(if (show) hidden - category.id else hidden + category.id)
                            },
                        )
                    },
                    onClick = {
                        hiddenAdapter.onChange(if (visible) hidden + category.id else hidden - category.id)
                    },
                )
            }
        }
    }
}
