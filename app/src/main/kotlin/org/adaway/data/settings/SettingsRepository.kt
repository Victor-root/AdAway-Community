package org.adaway.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.json.JSONArray
import org.json.JSONObject

class SettingsRepository(private val dataStore: DataStore<Preferences>, scope: CoroutineScope) {
    val settings: Flow<Settings> = dataStore.data.map(::read)

    /** The settings as last read, null before the first read: a screen shows them from its first frame. */
    val current: StateFlow<Settings?> = settings.stateIn(scope, SharingStarted.Eagerly, null)

    suspend fun update(transform: (Settings) -> Settings) {
        dataStore.edit { preferences -> write(preferences, transform(read(preferences))) }
    }

    suspend fun isDataInitialized(): Boolean = dataStore.data.first()[Keys.dataInitialized] == true

    /** Whether the sources and lists of the previous app version could not be recovered. */
    val legacyImportFailed: Flow<Boolean> = dataStore.data.map { it[Keys.legacyImportFailed] == true }

    /** Stores the initial settings and marks the app data as initialized, in one write. */
    suspend fun completeDataInitialization(initial: Settings, legacyImportFailed: Boolean) {
        dataStore.edit { preferences ->
            write(preferences, initial)
            preferences[Keys.legacyImportFailed] = legacyImportFailed
            preferences[Keys.dataInitialized] = true
        }
    }

    suspend fun dismissLegacyImportFailure() {
        dataStore.edit { it.remove(Keys.legacyImportFailed) }
    }

    /**
     * The settings a backup carries, by their stored name. The blocking method, the state of the app
     * and the web server, which needs root to set up, stay with the device.
     */
    suspend fun backup(): JSONObject {
        val preferences = dataStore.data.first()
        return JSONObject().apply {
            for (key in Keys.backedUp) {
                when (val value = preferences[key]) {
                    is Set<*> -> put(key.name, JSONArray(value))
                    null -> {}
                    else -> put(key.name, value)
                }
            }
        }
    }

    /**
     * Takes the settings of [backup], each one only if it has the right type; the others stay as they
     * are. [validate] gets them read and the current ones, and returns what to keep.
     */
    suspend fun restore(backup: JSONObject, validate: (restored: Settings, current: Settings) -> Settings) {
        dataStore.edit { preferences ->
            val current = read(preferences)
            for (key in Keys.backedUp) {
                if (!backup.has(key.name)) continue
                @Suppress("UNCHECKED_CAST")
                when (val value = backup.get(key.name)) {
                    is Boolean -> if (key in Keys.booleans) preferences[key as Preferences.Key<Boolean>] = value
                    is String -> if (key in Keys.strings) preferences[key as Preferences.Key<String>] = value
                    is JSONArray -> if (key in Keys.stringSets) {
                        preferences[key as Preferences.Key<Set<String>>] = (0 until value.length()).mapNotNull { value.optString(it).ifEmpty { null } }.toSet()
                    }
                }
            }
            write(preferences, validate(read(preferences), current))
        }
    }

    private fun read(preferences: Preferences): Settings {
        val defaults = Settings()
        return Settings(
            blockingMethod = preferences.enum(Keys.blockingMethod) ?: defaults.blockingMethod,
            welcomeCompleted = preferences[Keys.welcomeCompleted] ?: defaults.welcomeCompleted,
            themeMode = preferences.enum<ThemeMode>(Keys.themeMode),
            vpnWanted = preferences[Keys.vpnWanted] ?: defaults.vpnWanted,
            vpnStartOnBoot = preferences[Keys.vpnStartOnBoot] ?: defaults.vpnStartOnBoot,
            vpnConnectionMonitor = preferences[Keys.vpnConnectionMonitor] ?: defaults.vpnConnectionMonitor,
            vpnSystemAppExclusion = preferences.enum(Keys.vpnSystemAppExclusion) ?: defaults.vpnSystemAppExclusion,
            vpnUserAppExclusion = preferences.enum(Keys.vpnUserAppExclusion) ?: defaults.vpnUserAppExclusion,
            vpnExcludedApps = preferences[Keys.vpnExcludedApps] ?: defaults.vpnExcludedApps,
            vpnDnsMode = preferences.enum(Keys.vpnDnsMode) ?: defaults.vpnDnsMode,
            vpnCustomDnsServers = preferences[Keys.vpnCustomDnsServers]?.split(LIST_SEPARATOR)?.filter { it.isNotEmpty() }
                ?: defaults.vpnCustomDnsServers,
            vpnDohUrl = preferences[Keys.vpnDohUrl] ?: defaults.vpnDohUrl,
            ipv6Enabled = preferences[Keys.ipv6Enabled] ?: defaults.ipv6Enabled,
            rootRedirectionIpv4 = preferences[Keys.rootRedirectionIpv4] ?: defaults.rootRedirectionIpv4,
            rootRedirectionIpv6 = preferences[Keys.rootRedirectionIpv6] ?: defaults.rootRedirectionIpv6,
            webServerEnabled = preferences[Keys.webServerEnabled] ?: defaults.webServerEnabled,
            webServerIcon = preferences[Keys.webServerIcon] ?: defaults.webServerIcon,
            sourcesCheckOnStartup = preferences[Keys.sourcesCheckOnStartup] ?: defaults.sourcesCheckOnStartup,
            sourcesPeriodicCheck = preferences[Keys.sourcesPeriodicCheck] ?: defaults.sourcesPeriodicCheck,
            sourcesAutoSync = preferences[Keys.sourcesAutoSync] ?: defaults.sourcesAutoSync,
            sourcesUnmeteredOnly = preferences[Keys.sourcesUnmeteredOnly] ?: defaults.sourcesUnmeteredOnly,
            appUpdateCheckOnStartup = preferences[Keys.appUpdateCheckOnStartup] ?: defaults.appUpdateCheckOnStartup,
            appUpdatePeriodicCheck = preferences[Keys.appUpdatePeriodicCheck] ?: defaults.appUpdatePeriodicCheck,
            diagnosticLogEnabled = preferences[Keys.diagnosticLogEnabled] ?: defaults.diagnosticLogEnabled,
        )
    }

    private fun write(preferences: MutablePreferences, settings: Settings) {
        preferences[Keys.blockingMethod] = settings.blockingMethod.name
        preferences[Keys.welcomeCompleted] = settings.welcomeCompleted
        val themeMode = settings.themeMode
        if (themeMode == null) preferences.remove(Keys.themeMode) else preferences[Keys.themeMode] = themeMode.name
        preferences[Keys.vpnWanted] = settings.vpnWanted
        preferences[Keys.vpnStartOnBoot] = settings.vpnStartOnBoot
        preferences[Keys.vpnConnectionMonitor] = settings.vpnConnectionMonitor
        preferences[Keys.vpnSystemAppExclusion] = settings.vpnSystemAppExclusion.name
        preferences[Keys.vpnUserAppExclusion] = settings.vpnUserAppExclusion.name
        preferences[Keys.vpnExcludedApps] = settings.vpnExcludedApps
        preferences[Keys.vpnDnsMode] = settings.vpnDnsMode.name
        preferences[Keys.vpnCustomDnsServers] = settings.vpnCustomDnsServers.joinToString(LIST_SEPARATOR)
        preferences[Keys.vpnDohUrl] = settings.vpnDohUrl
        preferences[Keys.ipv6Enabled] = settings.ipv6Enabled
        preferences[Keys.rootRedirectionIpv4] = settings.rootRedirectionIpv4
        preferences[Keys.rootRedirectionIpv6] = settings.rootRedirectionIpv6
        preferences[Keys.webServerEnabled] = settings.webServerEnabled
        preferences[Keys.webServerIcon] = settings.webServerIcon
        preferences[Keys.sourcesCheckOnStartup] = settings.sourcesCheckOnStartup
        preferences[Keys.sourcesPeriodicCheck] = settings.sourcesPeriodicCheck
        preferences[Keys.sourcesAutoSync] = settings.sourcesAutoSync
        preferences[Keys.sourcesUnmeteredOnly] = settings.sourcesUnmeteredOnly
        preferences[Keys.appUpdateCheckOnStartup] = settings.appUpdateCheckOnStartup
        preferences[Keys.appUpdatePeriodicCheck] = settings.appUpdatePeriodicCheck
        preferences[Keys.diagnosticLogEnabled] = settings.diagnosticLogEnabled
    }

    private companion object {
        /** Between the items of an ordered list stored as one text. */
        const val LIST_SEPARATOR = ","
    }

    private inline fun <reified T : Enum<T>> Preferences.enum(key: Preferences.Key<String>): T? =
        this[key]?.let { name -> enumValues<T>().firstOrNull { it.name == name } }

    private object Keys {
        val dataInitialized = booleanPreferencesKey("data_initialized")
        val legacyImportFailed = booleanPreferencesKey("legacy_import_failed")
        val blockingMethod = stringPreferencesKey("blocking_method")
        val welcomeCompleted = booleanPreferencesKey("welcome_completed")
        val themeMode = stringPreferencesKey("theme_mode")
        val vpnWanted = booleanPreferencesKey("vpn_wanted")
        val vpnStartOnBoot = booleanPreferencesKey("vpn_start_on_boot")
        val vpnConnectionMonitor = booleanPreferencesKey("vpn_connection_monitor")
        val vpnSystemAppExclusion = stringPreferencesKey("vpn_system_app_exclusion")
        val vpnUserAppExclusion = stringPreferencesKey("vpn_user_app_exclusion")
        val vpnExcludedApps = stringSetPreferencesKey("vpn_excluded_apps")
        val vpnDnsMode = stringPreferencesKey("vpn_dns_mode")
        val vpnCustomDnsServers = stringPreferencesKey("vpn_custom_dns_servers")
        val vpnDohUrl = stringPreferencesKey("vpn_doh_url")
        val ipv6Enabled = booleanPreferencesKey("ipv6_enabled")
        val rootRedirectionIpv4 = stringPreferencesKey("root_redirection_ipv4")
        val rootRedirectionIpv6 = stringPreferencesKey("root_redirection_ipv6")
        val webServerEnabled = booleanPreferencesKey("web_server_enabled")
        val webServerIcon = booleanPreferencesKey("web_server_icon")
        val sourcesCheckOnStartup = booleanPreferencesKey("sources_check_on_startup")
        val sourcesPeriodicCheck = booleanPreferencesKey("sources_periodic_check")
        val sourcesAutoSync = booleanPreferencesKey("sources_auto_sync")
        val sourcesUnmeteredOnly = booleanPreferencesKey("sources_unmetered_only")
        val appUpdateCheckOnStartup = booleanPreferencesKey("app_update_check_on_startup")
        val appUpdatePeriodicCheck = booleanPreferencesKey("app_update_periodic_check")
        val diagnosticLogEnabled = booleanPreferencesKey("diagnostic_log_enabled")

        val booleans = setOf(
            vpnStartOnBoot, vpnConnectionMonitor, ipv6Enabled, webServerIcon, sourcesCheckOnStartup, sourcesPeriodicCheck,
            sourcesAutoSync, sourcesUnmeteredOnly, appUpdateCheckOnStartup, appUpdatePeriodicCheck,
        )
        val strings = setOf(
            themeMode, vpnSystemAppExclusion, vpnUserAppExclusion, vpnDnsMode, vpnCustomDnsServers, vpnDohUrl,
            rootRedirectionIpv4, rootRedirectionIpv6,
        )
        val stringSets = setOf(vpnExcludedApps)
        val backedUp: Set<Preferences.Key<*>> = booleans + strings + stringSets
    }
}
