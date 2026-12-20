package org.adaway.ui.log

import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.adaway.R
import org.adaway.data.db.RuleType
import org.adaway.dnslog.DnsLogError
import org.adaway.engine.Engine
import org.adaway.system.FileExport
import org.adaway.system.copyAndTell
import org.adaway.system.copyHost
import org.adaway.system.openWebPage
import org.adaway.ui.common.AdAwayAlertDialog
import org.adaway.ui.common.AdAwayAppBar
import org.adaway.ui.common.AdAwayDialog
import org.adaway.ui.common.AdAwayEditText
import org.adaway.ui.common.AdAwayFab
import org.adaway.ui.common.AdAwayScreen
import org.adaway.ui.common.AppBarAction
import org.adaway.ui.common.AppBarSearchField
import org.adaway.ui.common.AppBarTitle
import org.adaway.ui.common.ApplyConfigurationSnackbar
import org.adaway.ui.common.DialogButton
import org.adaway.ui.common.SavedFileDialog
import org.adaway.ui.common.appViewModel
import org.adaway.ui.common.rememberFileSaver
import org.adaway.ui.common.ruleTypeIcon
import org.adaway.ui.theme.AdAwayType
import org.adaway.ui.theme.LocalAdAwayColors

/**
 * The names asked for while recording, each with its three lists: a tap puts the name in a list, a
 * tap on the list of the user takes it out. A tap on the name opens it, a long press copies it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DnsLogScreen(onBack: () -> Unit) {
    val viewModel = appViewModel(::DnsLogViewModel)
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val recording by viewModel.recording.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val blockedRequestsIgnored by viewModel.blockedRequestsIgnored.collectAsStateWithLifecycle()
    val vpnInactive by viewModel.vpnInactive.collectAsStateWithLifecycle()
    val noNetwork by viewModel.noNetwork.collectAsStateWithLifecycle()
    val hasEntries by viewModel.hasEntries.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val hideBlocked by viewModel.hideBlocked.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    var searching by rememberSaveable { mutableStateOf(filter.isNotEmpty()) }
    val closeSearch = {
        searching = false
        viewModel.search("")
    }
    // The back key ends the search before leaving the screen, as the arrow of the bar does.
    BackHandler(enabled = searching, onBack = closeSearch)
    val context = LocalContext.current
    var redirecting by rememberSaveable { mutableStateOf<String?>(null) }
    val resources = LocalResources.current
    val saver = rememberFileSaver(FileExport.TEXT_MIME_TYPE, R.string.file_save_failed, viewModel::saveShown)
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    AdAwayScreen(
        title = stringResource(R.string.shortcut_dns_requests),
        onBack = onBack,
        topBar = {
            if (searching) {
                AdAwayAppBar(onNavigation = closeSearch) {
                    AppBarSearchField(filter, stringResource(R.string.lists_search_hint), KeyboardType.Uri, viewModel::search)
                }
            } else {
                AdAwayAppBar(
                    onNavigation = onBack,
                    actions = {
                        AppBarAction(painterResource(R.drawable.baseline_search_24), stringResource(R.string.lists_search)) { searching = true }
                        LogMenu(
                            hideBlocked,
                            sort,
                            shown = !entries.isNullOrEmpty(),
                            onRefresh = viewModel::refresh,
                            onToggleHideBlocked = {
                                val hidden = viewModel.toggleHideBlocked()
                                Toast.makeText(context, resources.getString(if (hidden) R.string.log_blocked_hidden else R.string.log_blocked_shown), Toast.LENGTH_SHORT).show()
                            },
                            onSort = { Toast.makeText(context, resources.getString(viewModel.toggleSort().label), Toast.LENGTH_SHORT).show() },
                            onCopy = { context.copyAndTell(viewModel.shownText(), R.string.log_copied) },
                            onSave = { saver.save(DnsLogViewModel.logFileName()) },
                            onClear = viewModel::clear,
                        )
                    },
                ) { AppBarTitle(stringResource(R.string.shortcut_dns_requests)) }
            }
        },
        floatingActionButton = {
            // Without the VPN, a recording started now notes the names once it runs again.
            AdAwayFab(
                painterResource(if (recording) R.drawable.ic_pause_24dp else R.drawable.ic_record_24dp),
                stringResource(R.string.log_toggle_recording_description),
                onClick = viewModel::toggleRecording,
            )
        },
        snackbar = { ApplyConfigurationSnackbar(viewModel.applier) },
    ) { padding ->
        PullToRefreshBox(isRefreshing = refreshing, onRefresh = viewModel::refresh, modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            val list = entries.orEmpty()
            Column(modifier = Modifier.fillMaxSize()) {
                RecordingNote(vpnInactive, noNetwork)
                if (list.isEmpty()) {
                    EmptyLog(if (hasEntries) stringResource(R.string.log_no_match) else startText(blockedRequestsIgnored))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 88.dp),
                    ) {
                        items(list, key = DnsLogEntry::host) { entry ->
                            DnsLogRow(
                                entry,
                                onSelect = { type ->
                                    when {
                                        entry.type == type -> if (entry.userType == type) viewModel.removeHost(entry.host)
                                        type == RuleType.REDIRECTED -> redirecting = entry.host
                                        else -> viewModel.putHost(entry.host, type)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
    redirecting?.let { host ->
        RedirectDialog(onRedirect = { address -> viewModel.putHost(host, RuleType.REDIRECTED, address) }, onDismiss = { redirecting = null })
    }
    error?.let { DnsLogErrorDialog(it, onDismiss = viewModel::dismissError) }
    SavedFileDialog(saver, stringResource(R.string.shortcut_dns_requests), R.string.file_saved)
}

/** The actions on the shown names, in a menu that leaves room for the title. */
@Composable
private fun LogMenu(
    hideBlocked: Boolean,
    sort: DnsLogSort,
    shown: Boolean,
    onRefresh: () -> Unit,
    onToggleHideBlocked: () -> Unit,
    onSort: () -> Unit,
    onCopy: () -> Unit,
    onSave: () -> Unit,
    onClear: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val colors = LocalAdAwayColors.current
    @Composable
    fun Item(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit, enabled: Boolean = true, @StringRes detail: Int? = null) {
        DropdownMenuItem(
            text = {
                Column {
                    Text(stringResource(label))
                    detail?.let { Text(stringResource(it), style = AdAwayType.body2, color = colors.textSecondary) }
                }
            },
            leadingIcon = { Icon(painterResource(icon), contentDescription = null) },
            enabled = enabled,
            onClick = {
                menuOpen = false
                onClick()
            },
        )
    }
    Box {
        AppBarAction(painterResource(R.drawable.ic_more_vert_24dp), stringResource(R.string.log_more_options)) { menuOpen = true }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            Item(R.drawable.ic_refresh_24dp, R.string.menu_refresh, onRefresh)
            Item(
                if (hideBlocked) R.drawable.baseline_visibility_24 else R.drawable.baseline_visibility_off_24,
                if (hideBlocked) R.string.log_show_blocked else R.string.log_hide_blocked,
                onToggleHideBlocked,
            )
            // The icon and the line below tell the sort in use.
            Item(sort.icon, R.string.log_sort, onSort, detail = sort.label)
            Item(R.drawable.ic_content_copy_24dp, R.string.log_copy, onCopy, enabled = shown)
            Item(R.drawable.ic_save_24dp, R.string.log_save, onSave, enabled = shown)
            Item(R.drawable.baseline_clear_all_24, R.string.log_clear, onClear)
        }
    }
}

/** Why nothing is recorded now, kept above the names so that it is told whatever the log holds. */
@Composable
private fun RecordingNote(vpnInactive: Boolean, noNetwork: Boolean) {
    val note = when {
        vpnInactive -> R.string.log_vpn_inactive
        noNetwork -> R.string.log_no_network
        else -> return
    }
    Text(
        stringResource(note),
        style = AdAwayType.body2,
        color = LocalAdAwayColors.current.textSecondary,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 4.dp),
    )
}

/** Scrollable, so that the pull to refresh works on it too. */
@Composable
private fun ColumnScope.EmptyLog(text: String) {
    Column(modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
        Text(
            text,
            style = AdAwayType.body2,
            color = LocalAdAwayColors.current.textPrimary,
            modifier = Modifier.padding(start = 16.dp, top = 24.dp, end = 16.dp),
        )
    }
}

@Composable
private fun startText(blockedRequestsIgnored: Boolean): String =
    stringResource(R.string.log_start_recording) + if (blockedRequestsIgnored) stringResource(R.string.log_blocked_requests_ignored) else ""

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DnsLogRow(entry: DnsLogEntry, onSelect: (RuleType) -> Unit) {
    val context = LocalContext.current
    Row(modifier = Modifier.fillMaxWidth().height(48.dp).padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        ListIcon(ruleTypeIcon(RuleType.BLOCKED), R.string.log_block, entry.type == RuleType.BLOCKED) { onSelect(RuleType.BLOCKED) }
        ListIcon(ruleTypeIcon(RuleType.ALLOWED), R.string.log_allow, entry.type == RuleType.ALLOWED) { onSelect(RuleType.ALLOWED) }
        ListIcon(ruleTypeIcon(RuleType.REDIRECTED), R.string.log_redirect, entry.type == RuleType.REDIRECTED) { onSelect(RuleType.REDIRECTED) }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .combinedClickable(
                    onClick = { context.openWebPage("http://${entry.host}") },
                    onLongClick = {
                        context.copyHost(entry.host)
                    },
                )
                .padding(start = 8.dp, end = 16.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(entry.host, style = AdAwayType.body2, color = LocalAdAwayColors.current.textPrimary, maxLines = 1)
        }
    }
}

/** Red when the host is in that list. */
@Composable
private fun ListIcon(@DrawableRes icon: Int, @StringRes description: Int, active: Boolean, onClick: () -> Unit) {
    val colors = LocalAdAwayColors.current
    Box(
        modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = stringResource(description),
            tint = if (active) colors.primary else colors.textSecondary,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun RedirectDialog(onRedirect: (String) -> Unit, onDismiss: () -> Unit) {
    val colors = LocalAdAwayColors.current
    var address by rememberSaveable { mutableStateOf("") }
    val add = DialogButton(
        stringResource(R.string.add),
        onClick = {
            onDismiss()
            onRedirect(address)
        },
        enabled = Engine.normalizeIpAddress(address) != null,
    )
    AdAwayDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.log_redirect_dialog_title),
        confirmButton = add,
        dismissButton = DialogButton(stringResource(R.string.cancel), onClick = onDismiss),
    ) {
        Column(modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp)) {
            Text(stringResource(R.string.rule_address), style = AdAwayType.medium, color = colors.textPrimary)
            AdAwayEditText(
                address,
                { address = it },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
                onDone = add::press,
            )
        }
    }
}

@Composable
fun DnsLogErrorDialog(error: DnsLogError, onDismiss: () -> Unit) {
    AdAwayAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(if (error == DnsLogError.ROOT_DENIED) R.string.root_error_denied_title else R.string.shortcut_dns_requests),
        message = stringResource(if (error == DnsLogError.ROOT_DENIED) R.string.root_error_denied_text else R.string.log_capture_failed),
        confirmButton = DialogButton(stringResource(R.string.close), onClick = onDismiss),
    )
}
