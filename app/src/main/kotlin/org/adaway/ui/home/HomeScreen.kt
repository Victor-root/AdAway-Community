package org.adaway.ui.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.adaway.BuildConfig
import org.adaway.R
import org.adaway.blocklist.StatusMessage
import org.adaway.data.db.RuleType
import org.adaway.data.settings.BlockingMethod
import org.adaway.sources.UpdateProgress
import org.adaway.sources.isDownloading
import org.adaway.ui.common.PastelIcon
import org.adaway.ui.common.WordFitText
import org.adaway.ui.common.ruleTypeDescription
import org.adaway.ui.common.ruleTypeIcon
import org.adaway.ui.common.ruleTypeLabel
import org.adaway.ui.common.statusMessageText
import org.adaway.ui.theme.AdAwayType
import org.adaway.ui.theme.LocalAdAwayColors
import org.adaway.ui.theme.Pastel
import org.adaway.ui.theme.pastel
import org.adaway.update.AppRelease
import org.adaway.vpn.VpnStatus

private class HomeScreenActions(
    val openLists: (RuleType) -> Unit,
    val openSources: () -> Unit,
    val openPreferences: () -> Unit,
    val openHelp: () -> Unit,
    val openLog: () -> Unit,
    val openUpdate: () -> Unit,
    val sync: () -> Unit,
    val cancelSync: () -> Unit,
    val toggleBlocking: () -> Unit,
    val openPersistence: () -> Unit,
    val fix: (BlockingFix) -> Unit,
    val dismissLegacyImportFailure: () -> Unit,
)

/** Header share of the screen height, and the logo's. */
private const val HEADER_HEIGHT_FRACTION = 0.25f
private const val LOGO_HEIGHT_FRACTION = 0.12f
/** How far the counter cards climb onto the header. */
private val CounterOverlap = 30.dp
/**
 * The smallest logo, whose height the title and the subtitle share: on a wide and short screen, as
 * a tablet held flat, a share of the height alone leaves them no room.
 */
private val MinLogoSize = 72.dp
private val HeaderMargin = 16.dp
private val HeaderGap = 8.dp
private val BadgeSize = 48.dp
private val HomeCardShape = RoundedCornerShape(22.dp)

/** Phone home screen: header, counters straddling it, a scrolling zone of cards, and the bottom bar. */
@Composable
fun HomeScreen(state: HomeState, viewModel: HomeViewModel, navigation: HomeNavigation, blocking: BlockingActions) {
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val appUpdate by viewModel.appUpdate.collectAsStateWithLifecycle()
    HomeLayout(
        state = state,
        progress = progress,
        statusMessage = statusMessage,
        appUpdate = appUpdate,
        actions = HomeScreenActions(
            openLists = navigation.openLists,
            openSources = navigation.openSources,
            openPreferences = navigation.openPreferences,
            openHelp = navigation.openHelp,
            openLog = navigation.openLog,
            openUpdate = navigation.openUpdate,
            sync = viewModel::sync,
            cancelSync = viewModel::cancelSync,
            toggleBlocking = blocking.toggle,
            openPersistence = blocking.openPersistence,
            fix = blocking.fix,
            dismissLegacyImportFailure = viewModel::dismissLegacyImportFailure,
        ),
    )
}

@Composable
private fun HomeLayout(state: HomeState, progress: UpdateProgress?, statusMessage: StatusMessage?, appUpdate: AppRelease?, actions: HomeScreenActions) {
    val colors = LocalAdAwayColors.current
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val usesVpn = state.blocking.method == BlockingMethod.VPN
    val busy = progress != null || state.blocking.rootBusy
    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(colors.homeBackground)) {
        val contentHeight = maxHeight - statusBar - navigationBar
        val logoSize = maxOf(contentHeight * LOGO_HEIGHT_FRACTION, MinLogoSize)
        // Tall enough for the logo above the counters climbing onto it.
        val headerHeight = statusBar + maxOf(
            contentHeight * HEADER_HEIGHT_FRACTION,
            HeaderMargin + logoSize + HeaderGap + CounterOverlap + BadgeSize / 2,
        )
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Header(
                    blockingOn = state.blocking.active,
                    logoSize = logoSize,
                    modifier = Modifier.fillMaxWidth().height(headerHeight),
                    contentTop = statusBar,
                    openUpdate = actions.openUpdate,
                )
                Column {
                    Spacer(modifier = Modifier.height(headerHeight - CounterOverlap - BadgeSize / 2))
                    Counters(state, actions.openLists)
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 12.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp + BumpBottomBarReservedHeight + navigationBar),
            ) {
                appUpdate?.let { AppUpdateCard(it, actions.openUpdate, modifier = Modifier.padding(bottom = 16.dp)) }
                if (state.legacyImportFailed) {
                    LegacyImportFailedCard(actions.dismissLegacyImportFailure, modifier = Modifier.padding(bottom = 20.dp))
                }
                SourcesCard(state.sources, busy, progress.isDownloading, statusMessage?.let { statusMessageText(it, usesVpn) }, actions, modifier = Modifier.padding(bottom = 20.dp))
                if (usesVpn) {
                    blockingDetail(state.blocking)?.let { detail ->
                        BlockingStatusCard(state.blocking, detail, actions.toggleBlocking, actions.fix, modifier = Modifier.padding(bottom = 20.dp))
                    }
                }
                Tiles(actions)
                if (usesVpn) PersistenceCard(actions.openPersistence, modifier = Modifier.padding(top = 20.dp))
            }
        }
        BumpBottomBar(
            icon = painterResource(if (state.blocking.active) R.drawable.ic_pause_24dp else R.drawable.logo),
            contentDescription = stringResource(R.string.home_toggle_blocking),
            enabled = state.blocking.method != BlockingMethod.UNSET,
            onClick = { if (!busy) actions.toggleBlocking() },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

/**
 * Brand color while blocking, gray otherwise; it also colors the status bar behind it. The title
 * and the subtitle share the logo height, weighted 1 to 1.4, each as large as it fits. The version,
 * which opens the update screen, sits in the corner above the title, which then takes the whole
 * width; with a font too large for that room, the title stops before it instead.
 */
@Composable
private fun Header(blockingOn: Boolean, logoSize: Dp, contentTop: Dp, openUpdate: () -> Unit, modifier: Modifier) {
    val colors = LocalAdAwayColors.current
    val white = colors.onPrimary
    Layout(
        modifier = modifier.background(if (blockingOn) colors.primary else colors.headerOff),
        content = {
            Box(modifier = Modifier.clip(RoundedCornerShape(25)).background(colors.primary)) {
                Image(
                    painter = painterResource(R.mipmap.icon_foreground),
                    contentDescription = stringResource(R.string.logo_description),
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(contentAlignment = Alignment.BottomStart) {
                BasicText(
                    text = stringResource(R.string.app_title),
                    style = AdAwayType.large.copy(color = white, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    // Clipped, not ellipsized: the size then fits the height too, not only the width.
                    autoSize = TextAutoSize.StepBased(minFontSize = 13.sp, maxFontSize = AdAwayType.large.fontSize, stepSize = 1.sp),
                )
            }
            BasicText(
                text = stringResource(R.string.app_subtitle),
                style = AdAwayType.medium.copy(color = white),
                maxLines = 3,
                autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 20.sp, stepSize = 1.sp),
            )
            Text(
                text = BuildConfig.VERSION_NAME,
                style = AdAwayType.small,
                color = white,
                modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable(onClick = openUpdate).padding(2.dp),
            )
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val top = contentTop.roundToPx()
        val logo = logoSize.roundToPx()
        val margin = HeaderMargin.roundToPx()
        val gap = HeaderGap.roundToPx()
        val version = measurables[3].measure(Constraints())
        val textLeft = margin + logo + gap
        val textHeight = (logo - 2 * gap).coerceAtLeast(0)
        val titleHeight = (textHeight / 2.4f).toInt()
        val versionAbove = version.height <= margin + gap
        val titleRight = if (versionAbove) width - margin else width - margin - version.width - gap
        val title = measurables[1].measure(Constraints.fixed((titleRight - textLeft).coerceAtLeast(0), titleHeight))
        val subtitle = measurables[2].measure(
            Constraints.fixed((width - gap - textLeft).coerceAtLeast(0), textHeight - titleHeight),
        )
        val logoPlaceable = measurables[0].measure(Constraints.fixed(logo, logo))
        layout(width, constraints.maxHeight) {
            logoPlaceable.placeRelative(margin, top + margin)
            title.placeRelative(textLeft, top + margin + gap)
            subtitle.placeRelative(textLeft, top + margin + gap + titleHeight)
            version.placeRelative(width - margin - version.width, top + if (versionAbove) (margin + gap - version.height) / 2 else gap)
        }
    }
}

@Composable
private fun Counters(state: HomeState, openLists: (RuleType) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.Top) {
        RuleType.entries.forEachIndexed { index, type ->
            if (index > 0) Spacer(modifier = Modifier.weight(0.2f))
            CounterCard(type, state.summary.count(type), onClick = { openLists(type) }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun CounterCard(type: RuleType, count: Long, onClick: () -> Unit, modifier: Modifier) {
    val colors = LocalAdAwayColors.current
    val label = ruleTypeLabel(type)
    Box(modifier = modifier) {
        Surface(
            onClick = onClick,
            modifier = Modifier.padding(top = BadgeSize / 2).fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = colors.card,
            shadowElevation = 10.dp,
        ) {
            Column(
                modifier = Modifier.padding(start = 8.dp, top = 30.dp, end = 8.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // The raw count, without thousands separators, shrunk to fit a narrow card.
                BasicText(
                    text = count.toString(),
                    style = AdAwayType.large.copy(fontWeight = FontWeight.Bold, color = colors.textPrimary),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = AdAwayType.large.fontSize, stepSize = 1.sp),
                )
                WordFitText(
                    text = label,
                    style = AdAwayType.small.copy(color = colors.textSecondary, textAlign = TextAlign.Center),
                    minFontSize = 9.sp,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                WordFitText(
                    text = ruleTypeDescription(type),
                    style = AdAwayType.caption.copy(color = colors.homeCardSubtitle, textAlign = TextAlign.Center),
                    minFontSize = 8.sp,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                )
            }
        }
        PastelIcon(ruleTypeIcon(type), colors.pastel(type), contentDescription = label, modifier = Modifier.align(Alignment.TopCenter).shadow(12.dp, CircleShape))
    }
}

@Composable
private fun SourcesCard(stats: SourceStats, busy: Boolean, downloading: Boolean, message: String?, actions: HomeScreenActions, modifier: Modifier) {
    val colors = LocalAdAwayColors.current
    HomeCard(onClick = actions.openSources, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PastelIcon(R.drawable.ic_collections_bookmark_24dp, colors.pastelRed, contentDescription = null)
                Column(modifier = Modifier.weight(1f).padding(start = 16.dp)) {
                    Text(
                        pluralStringResource(R.plurals.home_sources_up_to_date, stats.upToDate, stats.upToDate),
                        style = AdAwayType.subtitle1,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                    Text(
                        pluralStringResource(R.plurals.home_sources_outdated, stats.outdated, stats.outdated),
                        style = AdAwayType.body2,
                        color = colors.homeCardSubtitle,
                    )
                }
                // While downloading, the button stops it.
                PastelIcon(
                    if (downloading) R.drawable.ic_stop_24dp else R.drawable.ic_sync_24dp,
                    colors.pastelBlue,
                    contentDescription = stringResource(if (downloading) R.string.stop_sync else R.string.sync_sources),
                    size = 44.dp,
                    padding = 10.dp,
                    onClick = if (downloading) actions.cancelSync else actions.sync,
                )
            }
            if (busy) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    color = colors.primary,
                    trackColor = colors.primary.copy(alpha = 0.24f),
                    strokeCap = StrokeCap.Butt,
                    gapSize = 0.dp,
                )
            }
            message?.let {
                Text(it, style = AdAwayType.body2, color = colors.homeCardSubtitle, modifier = Modifier.padding(top = 12.dp))
            }
        }
    }
}

@Composable
private fun Tiles(actions: HomeScreenActions) {
    val colors = LocalAdAwayColors.current
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Tile(R.drawable.ic_outline_rule_24, colors.pastelBlue, R.string.home_tile_log, R.string.home_log_subtitle, onClick = actions.openLog)
        Tile(R.drawable.ic_help_24dp, colors.pastelAmber, R.string.home_tile_help, R.string.home_help_subtitle, onClick = actions.openHelp)
        Tile(R.drawable.ic_settings_24dp, colors.pastelGrey, R.string.home_tile_preferences, R.string.home_preferences_subtitle, onClick = actions.openPreferences)
    }
}

@Composable
private fun RowScope.Tile(
    @DrawableRes icon: Int,
    pastel: Pastel,
    @StringRes title: Int,
    @StringRes subtitle: Int,
    onClick: () -> Unit,
) {
    val colors = LocalAdAwayColors.current
    HomeCard(onClick = onClick, modifier = Modifier.weight(1f).fillMaxHeight()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            PastelIcon(icon, pastel, contentDescription = null)
            BasicText(
                text = stringResource(title),
                style = AdAwayType.body2.copy(color = colors.textPrimary, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 14.sp, stepSize = 1.sp),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            WordFitText(
                text = stringResource(subtitle),
                style = AdAwayType.caption.copy(color = colors.homeCardSubtitle, textAlign = TextAlign.Center),
                minFontSize = 8.sp,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            )
        }
    }
}

/**
 * Shown only while the VPN is between on and off. Without the consent, a tap asks for it. A button
 * offers what the user can do about the status, if anything.
 */
@Composable
private fun BlockingStatusCard(blocking: BlockingState, @StringRes detail: Int, toggleBlocking: () -> Unit, fix: (BlockingFix) -> Unit, modifier: Modifier) {
    val colors = LocalAdAwayColors.current
    val needsConsent = blocking.vpnStatus == VpnStatus.CONSENT_REQUIRED
    HomeCard(onClick = if (needsConsent) toggleBlocking else null, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PastelIcon(R.drawable.ic_network_check_24dp, colors.pastelAmber, contentDescription = null)
                Column(modifier = Modifier.padding(start = 16.dp)) {
                    Text(
                        stringResource(if (blocking.active) R.string.home_blocking_enabled else R.string.home_blocking_disabled),
                        style = AdAwayType.subtitle1,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                    Text(stringResource(detail), style = AdAwayType.body2, color = colors.homeCardSubtitle)
                }
            }
            blockingFix(blocking)?.let { offered ->
                Text(
                    stringResource(offered.label).uppercase(),
                    style = AdAwayType.button,
                    color = colors.primary,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { fix(offered) }
                        .padding(8.dp),
                )
            }
        }
    }
}

@Composable
private fun PersistenceCard(onClick: () -> Unit, modifier: Modifier) {
    val colors = LocalAdAwayColors.current
    HomeCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            PastelIcon(R.drawable.ic_vpn_key_24dp, colors.pastelGreen, contentDescription = null)
            Column(modifier = Modifier.padding(start = 16.dp)) {
                Text(stringResource(R.string.vpn_persistence_title), style = AdAwayType.subtitle1, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                Text(stringResource(R.string.vpn_persistence_summary), style = AdAwayType.body2, color = colors.homeCardSubtitle)
            }
        }
    }
}

/** The red card of a newer app version. */
@Composable
private fun AppUpdateCard(release: AppRelease, onClick: () -> Unit, modifier: Modifier) {
    val colors = LocalAdAwayColors.current
    Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = colors.primary) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(R.drawable.ic_get_app_24dp),
                contentDescription = stringResource(R.string.update_banner_title),
                tint = colors.onPrimary,
                modifier = Modifier.size(32.dp),
            )
            Column(modifier = Modifier.padding(start = 16.dp)) {
                Text(stringResource(R.string.update_banner_title), style = AdAwayType.medium, fontWeight = FontWeight.Bold, color = colors.onPrimary)
                Text(stringResource(R.string.update_banner_subtitle, release.version), style = AdAwayType.small, color = colors.onPrimary)
            }
        }
    }
}

@Composable
private fun LegacyImportFailedCard(onDismiss: () -> Unit, modifier: Modifier) {
    val colors = LocalAdAwayColors.current
    HomeCard(onClick = null, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PastelIcon(R.drawable.ic_collections_bookmark_24dp, colors.pastelAmber, contentDescription = null)
                Text(
                    stringResource(R.string.home_legacy_import_failed),
                    style = AdAwayType.body2,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f).padding(start = 16.dp),
                )
            }
            Text(
                stringResource(R.string.dismiss).uppercase(),
                style = AdAwayType.button,
                color = colors.primary,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(onClick = onDismiss)
                    .padding(8.dp),
            )
        }
    }
}

/** The rounded white cards of the scrolling zone, with their soft shadow. */
@Composable
private fun HomeCard(onClick: (() -> Unit)?, modifier: Modifier, content: @Composable () -> Unit) {
    val colors = LocalAdAwayColors.current
    if (onClick == null) {
        Surface(modifier = modifier, shape = HomeCardShape, color = colors.homeCard, shadowElevation = 2.dp, content = content)
    } else {
        Surface(onClick = onClick, modifier = modifier, shape = HomeCardShape, color = colors.homeCard, shadowElevation = 2.dp, content = content)
    }
}
