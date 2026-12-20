package org.adaway.ui.log

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.adaway.AppContainer
import org.adaway.R
import org.adaway.data.db.RuleType
import org.adaway.data.settings.BlockingMethod
import org.adaway.dnslog.DnsLogError
import org.adaway.engine.Engine
import org.adaway.system.FileExport
import org.adaway.ui.common.ConfigurationApplier
import org.adaway.vpn.VpnStatus
import java.io.OutputStream

/** A name asked for, with the rule of the user for it, if any, and what the final list decides. */
data class DnsLogEntry(val host: String, val userType: RuleType?, val verdict: Int) {
    /** The list the host is in: the one of the user, else the one of the sources. */
    val type: RuleType?
        get() = userType ?: when (verdict) {
            Engine.VERDICT_BLOCK -> RuleType.BLOCKED
            Engine.VERDICT_REDIRECT -> RuleType.REDIRECTED
            else -> null
        }
}

/** The order of the names; [comparator] is null for the order in which they were first asked. */
enum class DnsLogSort(@StringRes val label: Int, @DrawableRes val icon: Int, val comparator: Comparator<DnsLogEntry>?) {
    CHRONOLOGICAL(R.string.log_sort_chronological, R.drawable.ic_schedule_24dp, null),
    ALPHABETICAL(R.string.log_sort_alphabetical, R.drawable.baseline_sort_by_alpha_24, compareBy { it.host }),

    /** By domain, then subdomain: the names of a site stay together. */
    TOP_LEVEL_DOMAIN(R.string.log_sort_top_level_domain, R.drawable.ic_language_24dp, compareBy<DnsLogEntry> { entry ->
        entry.host.split('.').asReversed().joinToString("\u0000")
    }),
}

class DnsLogViewModel(private val container: AppContainer) : ViewModel() {
    private val dnsLog = container.dnsLog
    private val userRules = container.userRuleRepository
    /** In the order first asked. */
    private val mutableEntries = MutableStateFlow<List<DnsLogEntry>?>(null)
    private val mutableRecording = MutableStateFlow(false)
    private val mutableRefreshing = MutableStateFlow(false)
    private val mutableSort = MutableStateFlow(DnsLogSort.CHRONOLOGICAL)
    private val mutableFilter = MutableStateFlow("")
    private val mutableHideBlocked = MutableStateFlow(false)
    private val mutableError = MutableStateFlow<DnsLogError?>(null)

    val applier = ConfigurationApplier(container, viewModelScope)

    /** The names to show, sorted and filtered. Null until first read. */
    val entries: StateFlow<List<DnsLogEntry>?> = combine(mutableEntries, mutableSort, mutableFilter, mutableHideBlocked) { entries, sort, filter, hideBlocked ->
        entries?.filter { entry ->
            (!hideBlocked || entry.type != RuleType.BLOCKED) && (filter.isEmpty() || entry.host.contains(filter, ignoreCase = true))
        }?.let { shown -> sort.comparator?.let(shown::sortedWith) ?: shown }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    /** Whether the log holds names, some of which may be hidden by the search or [hideBlocked]. */
    val hasEntries: StateFlow<Boolean> = mutableEntries.map { !it.isNullOrEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)
    val filter: StateFlow<String> = mutableFilter.asStateFlow()
    val sort: StateFlow<DnsLogSort> = mutableSort.asStateFlow()

    /** Leaves out the names the lists block, to see what still goes through. */
    val hideBlocked: StateFlow<Boolean> = mutableHideBlocked.asStateFlow()
    val recording: StateFlow<Boolean> = mutableRecording.asStateFlow()
    val refreshing: StateFlow<Boolean> = mutableRefreshing.asStateFlow()
    val error: StateFlow<DnsLogError?> = mutableError.asStateFlow()

    /** In root mode, the names the hosts file blocks never reach the network. */
    val blockedRequestsIgnored: StateFlow<Boolean> = container.settingsRepository.settings
        .map { it.blockingMethod == BlockingMethod.ROOT }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    /** The VPN blocking is off, so its tunnel notes no names. */
    val vpnInactive: StateFlow<Boolean> = combine(container.settingsRepository.settings, container.vpnController.status) { settings, status ->
        settings.blockingMethod == BlockingMethod.VPN && !status.isServiceAlive()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    /** The VPN has no network, so it notes no names until the network is back. */
    val noNetwork: StateFlow<Boolean> = container.vpnController.status
        .map { it == VpnStatus.WAITING_FOR_NETWORK }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    fun refresh() {
        mutableRefreshing.value = true
        viewModelScope.launch {
            val names = dnsLog.names()
            val types = userRules.enabledTypes()
            val verdicts = verdicts(names)
            mutableEntries.value = names.mapIndexed { index, host -> DnsLogEntry(host, types[host], verdicts[index]) }
            mutableRecording.value = dnsLog.isRecording()
            mutableRefreshing.value = false
        }
    }

    fun toggleRecording() {
        viewModelScope.launch {
            val recording = !mutableRecording.value
            when (val error = dnsLog.setRecording(recording)) {
                null -> mutableRecording.value = recording
                else -> mutableError.value = error
            }
        }
    }

    /** Goes to the next sort, and returns it. */
    fun toggleSort(): DnsLogSort {
        val sorts = DnsLogSort.entries
        val sort = sorts[(mutableSort.value.ordinal + 1) % sorts.size]
        mutableSort.value = sort
        return sort
    }

    /** The names shown, as sorted and filtered, one per line: to copy or save them. */
    fun shownText(): String = entries.value.orEmpty().joinToString("\n", postfix = "\n") { it.host }

    fun saveShown(output: OutputStream) = output.write(shownText().toByteArray())

    fun search(filter: String) {
        mutableFilter.value = filter
    }

    /** Returns whether the blocked names are now hidden. */
    fun toggleHideBlocked(): Boolean {
        val hide = !mutableHideBlocked.value
        mutableHideBlocked.value = hide
        return hide
    }

    fun clear() {
        viewModelScope.launch {
            dnsLog.clear()
            mutableEntries.value = emptyList()
        }
    }

    /** Puts the host in the list of [type], with the [redirection] address for a redirection. */
    fun putHost(host: String, type: RuleType, redirection: String? = null) {
        viewModelScope.launch {
            userRules.putHost(host, type, redirection)
            setUserType(host, type)
        }
    }

    fun removeHost(host: String) {
        viewModelScope.launch {
            userRules.removeHost(host)
            setUserType(host, null)
        }
    }

    fun dismissError() {
        mutableError.value = null
    }

    private fun setUserType(host: String, type: RuleType?) {
        mutableEntries.value = mutableEntries.value?.map { if (it.host == host) it.copy(userType = type) else it }
    }

    /** All allowed when the final list cannot be read. */
    private suspend fun verdicts(names: List<String>): IntArray = withContext(Dispatchers.IO) {
        try {
            Engine.verdicts(container.engineFiles.finalDirectory.path, names.toTypedArray())
        } catch (_: RuntimeException) {
            IntArray(names.size).apply { fill(Engine.VERDICT_ALLOW) }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun logFileName(): String = FileExport.datedName("adaway-dns-log", "txt")
    }
}
