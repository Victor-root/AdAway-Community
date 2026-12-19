package org.adaway.backup

import android.content.res.Resources
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.adaway.blocklist.BlockListState
import org.adaway.data.db.AppDatabase
import org.adaway.data.db.BuiltInSource
import org.adaway.data.db.RuleType
import org.adaway.data.db.SourceEntity
import org.adaway.data.db.SourceFormat
import org.adaway.data.legacy.LegacyConversion
import org.adaway.data.legacy.LegacySource
import org.adaway.data.legacy.LegacyUserRule
import org.adaway.data.settings.Settings
import org.adaway.data.settings.SettingsRepository
import org.adaway.engine.Engine
import org.adaway.ui.common.sourceLabel
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream

/** What a restore does with what the app already has. */
enum class RestoreMode {
    /** A known source is kept, a known host takes the rule of the backup, and the settings stay. */
    ADD,

    /** The sources, the rules and the settings become those of the backup. */
    REPLACE,
}

/**
 * The backup file of the sources, the user rules and the settings, in the JSON of the 6.x versions
 * so that their backups restore too; theirs carry no settings. Invalid entries are skipped, as the
 * previous data is when imported.
 */
class BackupFile(
    private val database: AppDatabase,
    private val conversion: LegacyConversion,
    private val state: BlockListState,
    private val settingsRepository: SettingsRepository,
    private val resources: Resources,
) {
    /** Leaves [output] open. */
    suspend fun export(output: OutputStream) = withContext(Dispatchers.IO) {
        val rules = database.userRuleDao().getAll().groupBy { it.type }
        val backup = JSONObject().put(SOURCES, JSONArray(database.sourceDao().getAll().map { source ->
            JSONObject()
                .put(LABEL, sourceLabel(source, resources))
                .put(URL, source.url)
                .put(ENABLED, source.enabled)
                .put(ALLOW, source.format == SourceFormat.ALLOW)
                .put(REDIRECT, source.redirectsEnabled)
        }))
        for ((type, key) in RULE_KEYS) {
            backup.put(key, JSONArray(rules[type].orEmpty().map { rule ->
                JSONObject().put(HOST, rule.host).putOpt(REDIRECT, rule.redirection).put(ENABLED, rule.enabled)
            }))
        }
        backup.put(SETTINGS, settingsRepository.backup())
        output.write(backup.toString(INDENT).toByteArray())
    }

    /** Leaves [input] open. Throws a [JSONException] when the file is not a backup. */
    suspend fun restore(input: InputStream, mode: RestoreMode) = withContext(Dispatchers.IO) {
        val backup = JSONObject(input.readBytes().decodeToString())
        val sources = conversion.convertSources(backup.getJSONArray(SOURCES).objects().mapNotNull(::readSource))
            .map { source ->
                val builtIn = BuiltInSource.entries.firstOrNull { it.url == source.url }
                // A built-in source keeps its translated name, unless the user renamed it.
                if (builtIn != null && source.label == sourceLabel(source.copy(label = null, builtIn = builtIn), resources)) {
                    source.copy(label = null, builtIn = builtIn)
                } else {
                    source.copy(builtIn = builtIn)
                }
            }
        val rules = conversion.convertRules(
            RULE_KEYS.flatMap { (type, key) -> backup.getJSONArray(key).objects().mapNotNull { readRule(it, type) } },
        )
        val sourceDao = database.sourceDao()
        val ruleDao = database.userRuleDao()
        database.withTransaction {
            when (mode) {
                RestoreMode.ADD -> {
                    sources.forEach { sourceDao.insertIfAbsent(it) }
                    for (rule in rules) {
                        val existing = ruleDao.findByHost(rule.host)
                        if (existing == null) ruleDao.insert(rule) else ruleDao.update(rule.copy(id = existing.id))
                    }
                }
                RestoreMode.REPLACE -> {
                    // A source already there keeps its downloaded list, unless the backup reads it another way.
                    val existing = sourceDao.getAll().associateBy { it.url }
                    val inBackup = sources.associateBy { it.url }
                    val kept = existing.values.filter { current -> inBackup[current.url]?.let { readsAlike(current, it) } == true }
                    (existing.values - kept.toSet()).forEach { sourceDao.delete(it.id) }
                    for (source in sources) {
                        val current = kept.firstOrNull { it.url == source.url }
                        if (current == null) {
                            sourceDao.insert(source)
                        } else {
                            sourceDao.update(current.copy(label = source.label, builtIn = source.builtIn, enabled = source.enabled))
                        }
                    }
                    ruleDao.deleteAll()
                    ruleDao.insertAll(rules)
                }
            }
        }
        if (mode == RestoreMode.REPLACE) backup.optJSONObject(SETTINGS)?.let { settingsRepository.restore(it, ::validSettings) }
        state.markConfigurationChanged()
    }

    private fun readsAlike(current: SourceEntity, restored: SourceEntity) =
        current.format == restored.format && current.redirectsEnabled == restored.redirectsEnabled

    /** The restored addresses that are not valid give way to the current ones. */
    private fun validSettings(restored: Settings, current: Settings): Settings {
        val customDns = restored.vpnCustomDnsServers.map(Engine::normalizeIpAddress)
        return restored.copy(
            vpnCustomDnsServers = if (null in customDns) current.vpnCustomDnsServers else customDns.filterNotNull().distinct(),
            vpnDohUrl = restored.vpnDohUrl.takeIf { Engine.dohHost(it) != null } ?: current.vpnDohUrl,
            rootRedirectionIpv4 = Engine.normalizeIpAddress(restored.rootRedirectionIpv4)?.takeUnless { ':' in it } ?: current.rootRedirectionIpv4,
            rootRedirectionIpv6 = Engine.normalizeIpAddress(restored.rootRedirectionIpv6)?.takeIf { ':' in it } ?: current.rootRedirectionIpv6,
        )
    }

    private fun readSource(source: JSONObject): LegacySource? = try {
        LegacySource(
            label = source.getString(LABEL),
            url = source.getString(URL),
            enabled = source.getBoolean(ENABLED),
            allowFormat = source.getBoolean(ALLOW),
            redirectsEnabled = source.getBoolean(REDIRECT),
        )
    } catch (_: JSONException) {
        null
    }

    private fun readRule(rule: JSONObject, type: RuleType): LegacyUserRule? = try {
        LegacyUserRule(
            host = rule.getString(HOST),
            type = LegacyConversion.ruleTypeCode(type),
            enabled = rule.getBoolean(ENABLED),
            redirection = rule.optString(REDIRECT).ifEmpty { null },
        )
    } catch (_: JSONException) {
        null
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).mapNotNull { optJSONObject(it) }

    private companion object {
        const val SOURCES = "sources"
        const val SETTINGS = "settings"
        const val LABEL = "label"
        const val URL = "url"
        const val ENABLED = "enabled"
        const val ALLOW = "allow"
        const val REDIRECT = "redirect"
        const val HOST = "host"
        const val INDENT = 4
        val RULE_KEYS = listOf(RuleType.BLOCKED to "blocked", RuleType.ALLOWED to "allowed", RuleType.REDIRECTED to "redirected")
    }
}
