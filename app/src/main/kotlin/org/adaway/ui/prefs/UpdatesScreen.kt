package org.adaway.ui.prefs

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.adaway.R
import org.adaway.ui.common.AdAwayScreen
import org.adaway.ui.common.appViewModel

/** The automatic updates of the app and of the sources. Installing a newer app opens the update screen. */
@Composable
fun UpdatesScreen(onBack: () -> Unit, openUpdate: () -> Unit) {
    val viewModel = appViewModel(::PreferencesViewModel)
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val appUpdate by viewModel.appUpdate.collectAsStateWithLifecycle()
    val current = settings ?: return
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    // Read at once, so that the line shows the right state from its first frame, and again on return from the settings.
    var notificationsEnabled by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    LifecycleResumeEffect(Unit) {
        notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose {}
    }
    AdAwayScreen(title = stringResource(R.string.pref_update_title), onBack = onBack) { padding ->
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(padding)) {
            Preference(
                if (notificationsEnabled) R.drawable.notifications_24 else R.drawable.notifications_off_24,
                stringResource(if (notificationsEnabled) R.string.pref_update_notifications_enabled else R.string.pref_update_enable_notifications),
                stringResource(if (notificationsEnabled) R.string.pref_update_notifications_enabled_summary else R.string.pref_update_enable_notifications_summary),
                onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                    )
                },
            )
            PreferenceCategory(stringResource(R.string.pref_update_app_category))
            SwitchPreference(
                R.drawable.ic_power_settings_new_24dp,
                stringResource(R.string.pref_update_check_app_startup),
                checked = current.appUpdateCheckOnStartup,
                onCheckedChange = { checked -> viewModel.update { it.copy(appUpdateCheckOnStartup = checked) } },
            )
            SwitchPreference(
                R.drawable.ic_schedule_24dp,
                stringResource(R.string.pref_update_check_app_daily),
                checked = current.appUpdatePeriodicCheck,
                onCheckedChange = { checked -> viewModel.update { it.copy(appUpdatePeriodicCheck = checked) } },
            )
            Preference(
                R.drawable.ic_refresh_24dp,
                stringResource(R.string.pref_update_check_now),
                // Left enabled while checking, so that the remote does not lose its focus.
                summary = if (checking) stringResource(R.string.progress_checking) else null,
                onClick = {
                    if (checking) return@Preference
                    checking = true
                    scope.launch {
                        val release = viewModel.checkAppUpdate()
                        checking = false
                        val message = when {
                            release == null -> resources.getString(R.string.pref_update_check_now_failed)
                            release.isNewer -> resources.getString(R.string.pref_update_check_now_update_available, release.version)
                            else -> resources.getString(R.string.pref_update_check_now_up_to_date)
                        }
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    }
                },
            )
            appUpdate?.let { release ->
                Preference(
                    R.drawable.ic_get_app_24dp,
                    stringResource(R.string.pref_update_install),
                    stringResource(R.string.pref_update_install_summary, release.version),
                    onClick = openUpdate,
                )
            }

            PreferenceCategory(stringResource(R.string.pref_update_hosts_category))
            SwitchPreference(
                R.drawable.ic_power_settings_new_24dp,
                stringResource(R.string.pref_update_check),
                checked = current.sourcesCheckOnStartup,
                onCheckedChange = { checked -> viewModel.update { it.copy(sourcesCheckOnStartup = checked) } },
            )
            SwitchPreference(
                R.drawable.ic_schedule_24dp,
                stringResource(R.string.pref_update_check_hosts_daily),
                checked = current.sourcesPeriodicCheck,
                onCheckedChange = { checked -> viewModel.update { it.copy(sourcesPeriodicCheck = checked) } },
            )
            SwitchPreference(
                R.drawable.ic_sync_24dp,
                stringResource(R.string.pref_update_sync_on_update),
                checked = current.sourcesAutoSync,
                onCheckedChange = { checked -> viewModel.update { it.copy(sourcesAutoSync = checked) } },
                enabled = current.sourcesPeriodicCheck,
            )
            // It holds back the startup check as well as the periodic one.
            SwitchPreference(
                R.drawable.ic_wifi_24dp,
                stringResource(R.string.pref_update_sync_unmetered_only),
                checked = current.sourcesUnmeteredOnly,
                onCheckedChange = { checked -> viewModel.update { it.copy(sourcesUnmeteredOnly = checked) } },
                enabled = current.sourcesCheckOnStartup || current.sourcesPeriodicCheck,
            )
        }
    }
}
