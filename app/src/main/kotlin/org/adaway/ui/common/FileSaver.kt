package org.adaway.ui.common

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import org.adaway.system.FileExport
import org.adaway.system.launchOr
import java.io.OutputStream

/** Saves a file where the user picks; [savedTo] is where the last one went, until [dismiss]. */
@Stable
class FileSaver internal constructor(private val start: (String) -> Unit, private val saved: MutableState<String?>) {
    val savedTo: String? get() = saved.value

    /** Asks where to save the file, proposing [name]. */
    fun save(name: String) = start(name)

    fun dismiss() {
        saved.value = null
    }
}

/**
 * Saves with the file picker of Android, or, without it, as on some TVs, in the Downloads folder.
 * [write] writes the file; [failed] tells a failure, with the name of the file.
 */
@Composable
fun rememberFileSaver(mimeType: String, @StringRes failed: Int, write: suspend (OutputStream) -> Unit): FileSaver {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val currentWrite by rememberUpdatedState(write)
    val export = remember(context) { FileExport(context) }
    val saved = rememberSaveable { mutableStateOf<String?>(null) }
    // The name proposed, kept while the storage permission is asked.
    var pendingName by rememberSaveable { mutableStateOf<String?>(null) }
    val fail = { name: String -> Toast.makeText(context, resources.getString(failed, name), Toast.LENGTH_LONG).show() }
    val toDownloads = { name: String ->
        scope.launch { export.writeToDownloads(name, mimeType, currentWrite)?.let { saved.value = it } ?: fail(name) }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(mimeType)) { uri ->
        if (uri != null) {
            scope.launch {
                val name = export.displayName(uri)
                if (export.write(uri, currentWrite)) saved.value = name else fail(name)
            }
        }
    }
    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val name = pendingName ?: return@rememberLauncherForActivityResult
        pendingName = null
        if (granted) toDownloads(name) else fail(name)
    }
    return remember(context) {
        FileSaver(
            start = { name ->
                picker.launchOr(name, context) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        toDownloads(name)
                    } else {
                        pendingName = name
                        storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    }
                }
            },
            saved = saved,
        )
    }
}

/** Tells where the file went, in a dialog that stays until read: the path can be long. */
@Composable
fun SavedFileDialog(saver: FileSaver, title: String, @StringRes message: Int) {
    val path = saver.savedTo ?: return
    AdAwayAlertDialog(
        onDismissRequest = saver::dismiss,
        title = title,
        message = stringResource(message, path),
        confirmButton = DialogButton(stringResource(android.R.string.ok), onClick = saver::dismiss),
    )
}
