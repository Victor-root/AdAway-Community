package org.adaway.ui.home

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.adaway.R
import org.adaway.ui.common.AdAwayAlertDialog
import org.adaway.ui.common.CommandBlock
import org.adaway.ui.common.DialogButton
import org.adaway.ui.common.DialogMessage
import org.adaway.ui.common.rememberOpenVpnSettings
import org.adaway.ui.theme.LocalTelevision
import org.adaway.vpn.AlwaysOnMode
import org.adaway.vpn.VpnStatus

/** The blocking actions of the home screens. [toggle] asks for the VPN consent when needed. */
class BlockingActions(val toggle: () -> Unit, val openPersistence: () -> Unit, val fix: (BlockingFix) -> Unit)

/** What the user can do about a status, offered by a button under it. */
enum class BlockingFix(@StringRes val label: Int) {
    /** Accept that the network sees the sites visited, while the DNS over HTTPS server is blocked. */
    NETWORK_DNS(R.string.home_use_network_dns),

    /** The same with the custom DNS servers. */
    CUSTOM_DNS(R.string.home_use_custom_dns),

    /** Give the app back its network access, in its Android settings. */
    APP_SETTINGS(R.string.home_open_app_settings),
}

fun blockingFix(blocking: BlockingState): BlockingFix? = when (blocking.vpnStatus) {
    VpnStatus.DNS_UNREACHABLE -> if (blocking.customDns) BlockingFix.CUSTOM_DNS else BlockingFix.NETWORK_DNS
    VpnStatus.APP_NETWORK_BLOCKED -> BlockingFix.APP_SETTINGS
    else -> null
}

/** What goes on between on and off: starting, waiting for a network, reconnecting, consent missing, DNS server or network access blocked. */
@StringRes
fun blockingDetail(blocking: BlockingState): Int? = when (blocking.vpnStatus) {
    VpnStatus.STARTING -> R.string.home_blocking_starting
    VpnStatus.WAITING_FOR_NETWORK -> R.string.home_blocking_waiting_for_network
    VpnStatus.RECONNECTING -> R.string.home_blocking_reconnecting
    VpnStatus.DNS_UNREACHABLE -> if (blocking.customDns) R.string.home_blocking_dns_unreachable_custom else R.string.home_blocking_dns_unreachable
    VpnStatus.APP_NETWORK_BLOCKED -> R.string.home_blocking_app_network_blocked
    VpnStatus.DNS_FALLBACK -> R.string.home_blocking_dns_fallback
    VpnStatus.DNS_FALLBACK_CUSTOM -> R.string.home_blocking_dns_fallback_custom
    VpnStatus.CONSENT_REQUIRED -> R.string.home_blocking_consent_required
    VpnStatus.RUNNING, VpnStatus.STOPPED -> null
}

/**
 * Explains how the VPN stays on, and leads to the Android always-on VPN setting. On TV, where that
 * setting is often hidden, it also gives the ADB commands, and stays open if the setting cannot open.
 */
@Composable
fun VpnPersistenceDialog(mode: AlwaysOnMode, onDismiss: () -> Unit) {
    val isTelevision = LocalTelevision.current
    val packageName = LocalContext.current.packageName
    val openVpnSettings = rememberOpenVpnSettings(
        if (isTelevision) R.string.vpn_persistence_tv_settings_unavailable else R.string.vpn_settings_unavailable,
    )
    val paragraphs = listOfNotNull(
        when (mode) {
            AlwaysOnMode.ON, AlwaysOnMode.LOCKDOWN -> stringResource(R.string.vpn_persistence_enabled)
            AlwaysOnMode.OFF -> stringResource(R.string.vpn_persistence_disabled)
            AlwaysOnMode.UNKNOWN -> null
        },
        if (mode == AlwaysOnMode.LOCKDOWN) stringResource(R.string.vpn_persistence_lockdown) else null,
        stringResource(R.string.vpn_persistence_message),
        if (isTelevision) stringResource(R.string.vpn_persistence_adb_commands, packageName) else null,
    )
    AdAwayAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.vpn_persistence_title),
        confirmButton = DialogButton(stringResource(R.string.open_vpn_settings), onClick = {
            if (openVpnSettings() || !isTelevision) onDismiss()
        }),
        dismissButton = DialogButton(stringResource(R.string.vpn_persistence_dismiss), onClick = onDismiss),
    ) {
        messageParts(paragraphs.joinToString("\n\n")).forEach { (text, isCommand) ->
            if (isCommand) CommandBlock(text) else DialogMessage(text)
        }
    }
}

/** Splits [message] around its ADB commands, each on a line of its own, the texts between them trimmed. */
private fun messageParts(message: String): List<Pair<String, Boolean>> {
    val parts = mutableListOf<Pair<String, Boolean>>()
    val text = StringBuilder()
    fun addText() {
        text.toString().trim().takeIf { it.isNotEmpty() }?.let { parts += it to false }
        text.clear()
    }
    message.lines().forEach { line ->
        if (line.trimStart().startsWith("adb ")) {
            addText()
            parts += line.trim() to true
        } else {
            text.appendLine(line)
        }
    }
    addText()
    return parts
}
