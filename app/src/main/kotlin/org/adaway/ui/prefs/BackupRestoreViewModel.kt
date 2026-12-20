package org.adaway.ui.prefs

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.adaway.AppContainer
import org.adaway.backup.RestoreMode
import org.adaway.system.FileExport
import org.adaway.ui.common.ConfigurationApplier
import org.json.JSONException
import java.io.IOException
import java.io.OutputStream

class BackupRestoreViewModel(private val container: AppContainer) : ViewModel() {
    private val contentResolver = container.applicationContext.contentResolver

    val applier = ConfigurationApplier(container, viewModelScope)

    suspend fun export(output: OutputStream) = container.backupFile.export(output)

    /** Returns whether it worked. The lists restored are then applied, as nothing else asks for it. */
    suspend fun restore(uri: Uri, mode: RestoreMode): Boolean {
        val restored = try {
            withContext(Dispatchers.IO) { contentResolver.openInputStream(uri)?.use { container.backupFile.restore(it, mode) } } != null
        } catch (_: IOException) {
            false
        } catch (_: JSONException) {
            false
        } catch (_: SecurityException) {
            false
        }
        if (restored) applier.apply()
        return restored
    }

    companion object {
        const val JSON_MIME_TYPE = "application/json"

        fun backupFileName(): String = FileExport.datedName("adaway-backup", "json")
    }
}
