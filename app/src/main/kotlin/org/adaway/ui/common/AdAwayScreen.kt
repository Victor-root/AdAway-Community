package org.adaway.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.adaway.R
import org.adaway.ui.theme.AdAwayType
import org.adaway.ui.theme.LocalAdAwayColors
import org.adaway.ui.theme.LocalTelevision

/**
 * A phone screen of the 6.x interface: the red app bar with its back arrow, the content, an optional
 * bottom bar, and at the bottom end the round button above the snackbar, which pushes it up.
 */
@Composable
fun AdAwayScreen(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    topBar: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    floatingActionButton: @Composable () -> Unit = {},
    snackbar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val colors = LocalAdAwayColors.current
    // Without a bottom bar, the content runs under the gesture bar of Android, but not under the
    // buttons of its navigation bar, which would hide behind the text.
    val bottomInset = if (bottomBar == null) WindowInsets.navigationBars.exclude(WindowInsets.tappableElement).asPaddingValues() else PaddingValues()
    Column(modifier = Modifier.fillMaxSize().background(colors.surface)) {
        topBar?.invoke() ?: AdAwayAppBar(onNavigation = onBack, actions = actions) { AppBarTitle(title) }
        Box(modifier = Modifier.weight(1f)) {
            RememberFocus { content(bottomInset) }
            Column(
                modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = bottomInset.calculateBottomPadding()),
                horizontalAlignment = Alignment.End,
            ) {
                Box(modifier = Modifier.padding(16.dp)) { floatingActionButton() }
                snackbar()
            }
        }
        bottomBar?.invoke() ?: Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.tappableElement))
    }
}

/** The red 6.x app bar: a navigation icon, the [title] taking the room left, then the actions. */
@Composable
fun AdAwayAppBar(
    onNavigation: () -> Unit,
    navigationIcon: Painter = painterResource(R.drawable.ic_arrow_back),
    navigationDescription: String = stringResource(R.string.back),
    actions: @Composable RowScope.() -> Unit = {},
    title: @Composable RowScope.() -> Unit,
) {
    val colors = LocalAdAwayColors.current
    Surface(color = colors.primary, shadowElevation = 4.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().height(56.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // On TV, the back button of the remote does the same: the focus starts on the content instead.
            val isTelevision = LocalTelevision.current
            IconButton(onClick = onNavigation, modifier = Modifier.focusProperties { canFocus = !isTelevision }) {
                Icon(navigationIcon, contentDescription = navigationDescription, tint = colors.onPrimary)
            }
            title()
            actions()
        }
    }
}

/** The title starts 72 dp from the edge, as on the 6.x app bar. */
@Composable
fun RowScope.AppBarTitle(title: String) {
    Text(
        title,
        style = AdAwayType.headline6,
        color = LocalAdAwayColors.current.onPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f).padding(start = 20.dp),
    )
}

/** An app bar action icon, white on the red bar. */
@Composable
fun AppBarAction(icon: Painter, contentDescription: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(icon, contentDescription = contentDescription, tint = LocalAdAwayColors.current.onPrimary)
    }
}

/** The round red button of the 6.x screens, faded while it is not [enabled]. */
@Composable
fun AdAwayFab(icon: Painter, contentDescription: String, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = LocalAdAwayColors.current
    val alpha = if (enabled) 1f else DISABLED_ALPHA
    Box(
        modifier = Modifier
            .size(56.dp)
            .shadow(if (enabled) 6.dp else 0.dp, CircleShape)
            .clip(CircleShape)
            .background(colors.primary.copy(alpha = alpha))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = colors.onPrimary.copy(alpha = alpha), modifier = Modifier.size(24.dp))
    }
}

/** The 6.x snackbar: a message, then an action or any [trailing] content such as a progress. */
@Composable
fun AdAwaySnackbar(
    message: String,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
    trailing: @Composable () -> Unit = {},
) {
    val colors = LocalAdAwayColors.current
    Surface(
        modifier = Modifier.fillMaxWidth().padding(8.dp),
        shape = RoundedCornerShape(4.dp),
        color = colors.snackbarBackground,
        shadowElevation = 6.dp,
    ) {
        Row(modifier = Modifier.defaultMinSize(minHeight = 48.dp).padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                message,
                style = AdAwayType.body2,
                color = colors.snackbarText,
                modifier = Modifier.weight(1f).padding(top = 14.dp, end = 8.dp, bottom = 14.dp),
            )
            if (actionLabel != null) {
                Text(
                    actionLabel.uppercase(),
                    style = AdAwayType.button,
                    color = colors.snackbarAction,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onAction)
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                )
            }
            trailing()
        }
    }
}
