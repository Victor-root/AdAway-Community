package org.adaway.ui.update

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.adaway.R
import org.adaway.system.launchOr
import org.adaway.ui.common.AdAwayScreen
import org.adaway.ui.common.appViewModel
import org.adaway.ui.common.remoteScroll
import org.adaway.ui.theme.AdAwayType
import org.adaway.ui.theme.BrandRed
import org.adaway.ui.theme.LocalTelevision
import org.adaway.ui.theme.RedNavigationBar

/** The latest release and its changes, on the red background of the first launch screens. */
@Composable
fun UpdateScreen(onBack: () -> Unit) {
    RedNavigationBar()
    val viewModel = appViewModel(::UpdateViewModel)
    val latest by viewModel.latest.collectAsStateWithLifecycle()
    val checking by viewModel.checking.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val failure by viewModel.failure.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    LaunchedEffect(failure) {
        val message = failure ?: return@LaunchedEffect
        Toast.makeText(context, resources.getString(message), Toast.LENGTH_LONG).show()
        viewModel.failureShown()
    }
    // Android drops the install when it has to ask for this permission on the way: asked first, one tap is enough.
    val installPermission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (context.packageManager.canRequestPackageInstalls()) viewModel.update()
    }
    val update = {
        if (context.packageManager.canRequestPackageInstalls()) {
            viewModel.update()
        } else {
            installPermission.launchOr(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.fromParts("package", context.packageName, null)), context, viewModel::update)
        }
    }
    val release = latest
    val updateAvailable = release?.isNewer == true
    val scroll = rememberScrollState()
    val changesFocus = remember { FocusRequester() }
    val updateFocus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    AdAwayScreen(title = stringResource(R.string.update_title), onBack = onBack) { padding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(BrandRed).padding(padding)) {
            val iconSize = maxHeight * 0.2f
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(scroll).padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // The logo of the launcher icon, whose background is this red.
                Image(
                    painterResource(R.mipmap.icon_foreground),
                    contentDescription = stringResource(R.string.logo_description),
                    modifier = Modifier.size(iconSize),
                )
                // Nothing to tell yet while checking, or after a failed check.
                val header = when {
                    progress != null -> R.string.update_updating_header
                    release == null -> null
                    updateAvailable -> R.string.update_update_available_header
                    else -> R.string.update_up_to_date_header
                }
                header?.let {
                    Text(
                        stringResource(it),
                        fontSize = 34.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 32.dp),
                    )
                }
                when {
                    checking -> CircularProgressIndicator(color = Color.White, modifier = Modifier.padding(top = 24.dp))
                    release == null -> Text(
                        stringResource(R.string.pref_update_check_now_failed),
                        style = AdAwayType.medium,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(start = 32.dp, top = 24.dp, end = 32.dp),
                    )
                }
                val current = progress
                if (current != null) {
                    DownloadProgress(current)
                } else if (updateAvailable) {
                    OutlinedWhiteButton(
                        stringResource(R.string.update_update_button),
                        update,
                        // Reached with the remote, the button shows the page from its top, logo included.
                        Modifier.focusRequester(updateFocus).onFocusChanged { if (it.isFocused) scope.launch { scroll.animateScrollTo(0) } },
                    )
                }
                if (release != null) {
                    Text(
                        stringResource(if (updateAvailable) R.string.update_new_changelog_title else R.string.update_last_changelog_title),
                        style = AdAwayType.large,
                        color = Color.White,
                        // On TV, the remote reads the changes from their title, and reaches the update button above.
                        // The title takes the focus rather than the changes, which would scroll down to show them whole.
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(changesFocus)
                            .remoteScroll(scroll)
                            .padding(start = 32.dp, top = 32.dp, end = 32.dp),
                    )
                    Text(
                        markdown(release.changelog),
                        style = AdAwayType.medium,
                        color = Color.White,
                        textAlign = TextAlign.Justify,
                        modifier = Modifier.fillMaxWidth().padding(start = 32.dp, top = 16.dp, end = 32.dp),
                    )
                    // On TV, the remote starts on the update button when there is one, else on the changes.
                    val focusUpdate = updateAvailable && current == null
                    if (LocalTelevision.current) LaunchedEffect(focusUpdate) { (if (focusUpdate) updateFocus else changesFocus).requestFocus() }
                }
            }
        }
    }
}

@Composable
private fun DownloadProgress(progress: UpdateProgress) {
    val context = LocalContext.current
    val downloading = progress as? UpdateProgress.Downloading
    val fraction = when {
        downloading == null -> 1f
        downloading.total > 0 -> downloading.downloaded.toFloat() / downloading.total
        else -> null
    }
    val trackColor = Color.White.copy(alpha = 0.3f)
    if (fraction == null) {
        LinearProgressIndicator(color = Color.White, trackColor = trackColor, modifier = Modifier.fillMaxWidth().padding(start = 32.dp, top = 24.dp, end = 32.dp))
    } else {
        LinearProgressIndicator(
            progress = { fraction },
            color = Color.White,
            trackColor = trackColor,
            modifier = Modifier.fillMaxWidth().padding(start = 32.dp, top = 24.dp, end = 32.dp),
        )
    }
    Text(
        if (downloading == null) {
            stringResource(R.string.update_complete_label)
        } else {
            stringResource(
                R.string.update_progress_label,
                Formatter.formatShortFileSize(context, downloading.downloaded),
                Formatter.formatShortFileSize(context, downloading.total.coerceAtLeast(0)),
            )
        },
        style = AdAwayType.large,
        color = Color.White,
        modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp),
    )
}

/** The outlined white button of the first launch screens, filled white while focused with the remote. */
@Composable
private fun OutlinedWhiteButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(4.dp)
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 48.dp, top = 24.dp, end = 48.dp)
            .clip(shape)
            .background(if (focused) Color.White else Color.Transparent)
            .border(BorderStroke(2.dp, Color.White), shape)
            .clickable(interactionSource = interactions, indication = ripple(), onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text.uppercase(), style = AdAwayType.button, color = if (focused) BrandRed else Color.White)
    }
}

/** A GitHub alert, the first line of a quote such as `> [!WARNING]`, which GitHub draws as a box. */
private val ALERT = Regex("""^\[!(NOTE|TIP|IMPORTANT|WARNING|CAUTION)]$""")

/** A line that only separates two parts. */
private val RULE = Regex("""^(-{3,}|\*{3,}|_{3,})$""")

/**
 * The release notes, in the Markdown GitHub shows: titles and bold in bold, lists with bullets,
 * code in monospace. A quote loses its marks, and the alert it may open becomes a sign before its
 * text. A separating line is left out, and empty lines in a row count as one.
 */
private fun markdown(text: String): AnnotatedString = buildAnnotatedString {
    val bold = SpanStyle(fontWeight = FontWeight.Bold)
    val code = SpanStyle(fontFamily = FontFamily.Monospace)
    var inCodeBlock = false
    var alertSign: String? = null
    var firstLine = true
    var lastBlank = false
    text.lines().forEach { rawLine ->
        val line = rawLine.trimEnd()
        if (line.trimStart().startsWith("```")) {
            inCodeBlock = !inCodeBlock
            return@forEach
        }
        val content = if (!inCodeBlock && line.startsWith(">")) line.removePrefix(">").trimStart() else line
        ALERT.matchEntire(content)?.let { alert ->
            alertSign = if (alert.groupValues[1] in setOf("WARNING", "CAUTION")) "⚠️ " else "ℹ️ "
            return@forEach
        }
        val item = content.trimStart()
        val blank = item.isEmpty() && !inCodeBlock
        if (RULE.matches(item) && !inCodeBlock || blank && lastBlank) return@forEach
        lastBlank = blank
        if (!firstLine) append('\n')
        firstLine = false
        when {
            inCodeBlock -> withStyle(code) { append(content) }
            item.startsWith("#") -> withStyle(bold) { append(item.trimStart('#').trim().replace("**", "")) }
            else -> {
                alertSign?.takeIf { item.isNotEmpty() }?.let {
                    append(it)
                    alertSign = null
                }
                if (item.startsWith("- ") || item.startsWith("* ")) {
                    append("• ")
                    appendInline(item.substring(2), bold, code)
                } else {
                    appendInline(content, bold, code)
                }
            }
        }
    }
}

/** Every other part between `**` is [bold], and every other part between backticks is [code]. */
private fun AnnotatedString.Builder.appendInline(text: String, bold: SpanStyle, code: SpanStyle) {
    text.split("**").forEachIndexed { boldIndex, boldPart ->
        boldPart.split('`').forEachIndexed { codeIndex, part ->
            val style = listOfNotNull(bold.takeIf { boldIndex % 2 == 1 }, code.takeIf { codeIndex % 2 == 1 })
                .reduceOrNull(SpanStyle::merge)
            if (style == null) append(part) else withStyle(style) { append(part) }
        }
    }
}
