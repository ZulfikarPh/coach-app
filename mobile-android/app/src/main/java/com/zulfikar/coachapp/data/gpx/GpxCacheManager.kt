package com.zulfikar.coachapp.data.gpx

import android.content.Context
import android.net.Uri
import java.io.File

object GpxCacheManager {
    private const val DIR_NAME = "gpx_cache"
    private const val ACTIVE_FILE = "active_route.gpx"
    private const val GOAL_FILE = "goal_route.gpx"
    private const val PREF_NAME = "gpx_cache_prefs"
    private const val KEY_ACTIVE_NAME = "active_gpx_name"
    private const val KEY_GOAL_NAME = "goal_gpx_name"

    private fun cacheDir(context: Context): File {
        return File(context.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }
    }

    private fun saveTo(context: Context, uri: Uri, displayName: String?, fileName: String, prefKey: String): Uri? {
        return try {
            val dest = File(cacheDir(context), fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            if (!displayName.isNullOrBlank()) {
                context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(prefKey, displayName)
                    .apply()
            }
            Uri.fromFile(dest)
        } catch (_: Exception) {
            null
        }
    }

    private fun loadFrom(context: Context, fileName: String, prefKey: String): GpxRouteData? {
        val file = File(cacheDir(context), fileName)
        if (!file.exists() || file.length() == 0L) return null
        val savedName = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(prefKey, null)
        return GpxParser.parseFromUri(context, Uri.fromFile(file), savedName).getOrNull()
    }

    private fun clearFrom(context: Context, fileName: String, prefKey: String) {
        try {
            File(cacheDir(context), fileName).delete()
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(prefKey)
                .apply()
        } catch (_: Exception) {
        }
    }

    // Khusus GPX Bebas (Non-Goal)
    fun saveActiveGpx(context: Context, uri: Uri, displayName: String?): Uri? =
        saveTo(context, uri, displayName, ACTIVE_FILE, KEY_ACTIVE_NAME)

    fun loadActiveGpx(context: Context): GpxRouteData? =
        loadFrom(context, ACTIVE_FILE, KEY_ACTIVE_NAME)

    fun clearActiveGpx(context: Context) =
        clearFrom(context, ACTIVE_FILE, KEY_ACTIVE_NAME)

    // Khusus GPX Goal Utama
    fun saveGoalGpx(context: Context, uri: Uri, displayName: String?): Uri? =
        saveTo(context, uri, displayName, GOAL_FILE, KEY_GOAL_NAME)

    fun loadGoalGpx(context: Context): GpxRouteData? =
        loadFrom(context, GOAL_FILE, KEY_GOAL_NAME)

    fun clearGoalGpx(context: Context) =
        clearFrom(context, GOAL_FILE, KEY_GOAL_NAME)
}