package com.example.fitnesstracker.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class BackgroundConfig(
    val imagePath: String? = null,
    val scale: Float = 1f,
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f
)

class AppearancePreferences(private val context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _background = MutableStateFlow(readBackground())
    val background: StateFlow<BackgroundConfig> = _background.asStateFlow()

    private fun readBackground(): BackgroundConfig {
        val path = prefs.getString(KEY_IMAGE_PATH, null)
        val validPath = path?.takeIf { File(it).exists() }
        return BackgroundConfig(
            imagePath = validPath,
            scale = prefs.getFloat(KEY_SCALE, 1f).coerceIn(1f, 5f),
            offsetXFraction = prefs.getFloat(KEY_OFFSET_X, 0f),
            offsetYFraction = prefs.getFloat(KEY_OFFSET_Y, 0f)
        )
    }

    fun copyPickedImageToInternal(sourceUri: Uri): String? = runCatching {
        val target = File(context.applicationContext.filesDir, "custom_bg_${System.currentTimeMillis()}.jpg")
        context.applicationContext.contentResolver.openInputStream(sourceUri)?.use { input ->
            target.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return null
        target.absolutePath
    }.getOrNull()

    fun saveBackground(
        imagePath: String,
        scale: Float,
        offsetXFraction: Float,
        offsetYFraction: Float
    ) {
        val oldPath = _background.value.imagePath
        if (oldPath != null && oldPath != imagePath) {
            runCatching { File(oldPath).delete() }
        }
        val cleanScale = scale.coerceIn(1f, 5f)
        prefs.edit()
            .putString(KEY_IMAGE_PATH, imagePath)
            .putFloat(KEY_SCALE, cleanScale)
            .putFloat(KEY_OFFSET_X, offsetXFraction)
            .putFloat(KEY_OFFSET_Y, offsetYFraction)
            .apply()
        _background.value = BackgroundConfig(
            imagePath = imagePath,
            scale = cleanScale,
            offsetXFraction = offsetXFraction,
            offsetYFraction = offsetYFraction
        )
    }

    fun deleteTempImage(imagePath: String) {
        if (_background.value.imagePath != imagePath) {
            runCatching { File(imagePath).delete() }
        }
    }

    fun clearBackground() {
        _background.value.imagePath?.let { path ->
            runCatching { File(path).delete() }
        }
        prefs.edit()
            .remove(KEY_IMAGE_PATH)
            .remove(KEY_SCALE)
            .remove(KEY_OFFSET_X)
            .remove(KEY_OFFSET_Y)
            .apply()
        _background.value = BackgroundConfig()
    }

    companion object {
        private const val PREFS_NAME = "fitness_tracker_appearance"
        private const val KEY_IMAGE_PATH = "bg_image_path"
        private const val KEY_SCALE = "bg_scale"
        private const val KEY_OFFSET_X = "bg_offset_x"
        private const val KEY_OFFSET_Y = "bg_offset_y"
    }
}
