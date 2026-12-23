package com.judokit.android.examples.data.settings

import android.content.ContentResolver
import android.content.SharedPreferences
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.google.gson.JsonParseException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException

/** The outcome of importing a settings JSON. */
sealed interface ImportSettingsResult {
    data object Success : ImportSettingsResult

    /** The input wasn't valid JSON. */
    data class InvalidJson(
        val detail: String?,
    ) : ImportSettingsResult

    /** The JSON was valid but couldn't be applied, e.g. its root isn't an object. */
    data class Failed(
        val detail: String?,
    ) : ImportSettingsResult

    /** The settings file couldn't be read, or the encoded settings couldn't be decoded. */
    data class ReadFailed(
        val detail: String?,
    ) : ImportSettingsResult
}

/** The example app's settings: the values every Judo configuration is built from. */
interface SettingsRepository {
    /** Every setting as JSON, grouped by section, in the format [importSettings] reads. */
    fun exportSettings(): String

    /** Applies the settings in [json] on top of the current ones. */
    fun importSettings(json: String): ImportSettingsResult

    /** Applies the settings in the JSON file at [uri], read on the I/O dispatcher. */
    suspend fun importSettings(uri: Uri): ImportSettingsResult

    /** Applies settings passed base64-encoded, e.g. in a launch intent extra. */
    fun importEncodedSettings(base64: String): ImportSettingsResult
}

// UI tests read the import outcome from logcat under this tag.
private const val IMPORT_SETTINGS_LOG_TAG = "SettingsImport"

class SharedPreferencesSettingsRepository(
    private val preferences: SharedPreferences,
    private val contentResolver: ContentResolver,
    private val ioDispatcher: CoroutineDispatcher,
) : SettingsRepository {
    override fun exportSettings(): String = SettingsImporter.export(preferences)

    override fun importSettings(json: String): ImportSettingsResult =
        try {
            SettingsImporter.import(preferences, json)
            Log.i(IMPORT_SETTINGS_LOG_TAG, "Settings imported")
            ImportSettingsResult.Success
        } catch (e: JsonParseException) {
            Log.w(IMPORT_SETTINGS_LOG_TAG, "Settings import failed: invalid JSON", e)
            ImportSettingsResult.InvalidJson(e.localizedMessage)
        } catch (e: IllegalArgumentException) {
            Log.w(IMPORT_SETTINGS_LOG_TAG, "Settings import failed", e)
            ImportSettingsResult.Failed(e.localizedMessage)
        }

    override suspend fun importSettings(uri: Uri): ImportSettingsResult =
        try {
            val json = withContext(ioDispatcher) { contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() } }
            if (json == null) ImportSettingsResult.ReadFailed(null) else importSettings(json)
        } catch (e: IOException) {
            ImportSettingsResult.ReadFailed(e.localizedMessage)
        } catch (e: SecurityException) {
            ImportSettingsResult.ReadFailed(e.localizedMessage)
        }

    override fun importEncodedSettings(base64: String): ImportSettingsResult {
        val json =
            try {
                String(Base64.decode(base64, Base64.DEFAULT), Charsets.UTF_8)
            } catch (e: IllegalArgumentException) {
                Log.w(IMPORT_SETTINGS_LOG_TAG, "Settings import failed: invalid base64", e)
                return ImportSettingsResult.ReadFailed(e.localizedMessage)
            }
        return importSettings(json)
    }
}
