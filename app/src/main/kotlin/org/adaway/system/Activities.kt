package org.adaway.system

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.annotation.StringRes
import androidx.core.net.toUri
import org.adaway.R

/**
 * The packages of Android TV and Google TV that answer for the apps a TV lacks, such as the file
 * picker, only to tell "You don't have an app that can do this", or nothing at all.
 */
private val TV_STUBS_PACKAGES = setOf("com.android.tv.frameworkpackagestubs", "com.google.android.tv.frameworkpackagestubs")

/**
 * Opens [intent], telling the user with [unavailable] when no app of the device can, as a TV
 * without a file picker.
 */
fun Context.startActivityOrTell(intent: Intent, @StringRes unavailable: Int = R.string.activity_unavailable) {
    if (!open(intent) { startActivity(intent) }) tell(unavailable)
}

/** Opens [url] in a browser, telling the user when the device has none, as most TVs. */
fun Context.openWebPage(url: String) = startActivityOrTell(Intent(Intent.ACTION_VIEW, url.toUri()), R.string.no_browser)

/** Opens the Android page of the app, where its permissions and network access are set. */
fun Context.openAppDetails() =
    startActivityOrTell(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))

/** As [startActivityOrTell], through a launcher of the screen. */
fun <I> ActivityResultLauncher<I>.launchOrTell(input: I, context: Context) =
    launchOr(input, context) { context.tell(R.string.activity_unavailable) }

/** Opens the screen of the launcher, or runs [fallback] when no app of the device can. */
fun <I> ActivityResultLauncher<I>.launchOr(input: I, context: Context, fallback: () -> Unit) {
    if (!context.open(contract.createIntent(context, input)) { launch(input) }) fallback()
}

/** Runs [start] when an app of the device, other than the stubs of Android TV, can open [intent]. */
private fun Context.open(intent: Intent, start: () -> Unit): Boolean {
    val handled = packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        .any { it.activityInfo.packageName !in TV_STUBS_PACKAGES }
    if (!handled) return false
    return try {
        start()
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

private fun Context.tell(@StringRes message: Int) {
    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
