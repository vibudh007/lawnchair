package app.lawnchair.ui.preferences.components

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.getSystemService

/** Whether the device has a PIN, pattern or password that [ScreenLockGate] can ask for. */
fun Context.hasScreenLock(): Boolean = getSystemService<KeyguardManager>()?.isDeviceSecure == true

/**
 * Shows [content] only after the user confirms their screen lock, when [enabled] and the device
 * has one. [title] is shown on the lock prompt. Calls [onDeny] if the user cancels.
 */
@Composable
fun ScreenLockGate(
    enabled: Boolean,
    title: String,
    onDeny: () -> Unit,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val required = enabled && context.hasScreenLock()
    // Enabling the lock from inside the content doesn't lock the user out.
    var unlocked by rememberSaveable { mutableStateOf(!required) }
    // Saved so a recreated activity doesn't prompt twice.
    var isPrompting by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isPrompting = false
        if (it.resultCode == Activity.RESULT_OK) unlocked = true else onDeny()
    }
    if (!required || unlocked) {
        content()
        return
    }
    LaunchedEffect(Unit) {
        if (isPrompting) return@LaunchedEffect
        // Deprecated, but unlike BiometricPrompt it offers PIN, pattern and password on all
        // supported versions.
        @Suppress("DEPRECATION")
        val intent = context.getSystemService<KeyguardManager>()
            ?.createConfirmDeviceCredentialIntent(title, null)
        if (intent != null) {
            isPrompting = true
            launcher.launch(intent)
        } else {
            unlocked = true
        }
    }
}
