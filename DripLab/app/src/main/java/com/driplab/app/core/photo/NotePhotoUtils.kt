package com.driplab.app.core.photo

import android.content.Context
import androidx.core.content.FileProvider
import java.io.File

object NotePhotoUtils {
    const val MAX_PHOTOS = 5

    fun parsePhotoPaths(photoPath: String, photoPaths: String): List<String> {
        val result = mutableListOf<String>()
        photoPaths.split('\n').map { it.trim() }.filter { it.isNotEmpty() }.forEach { path ->
            if (!result.contains(path)) result.add(path)
        }
        if (photoPath.isNotBlank() && !result.contains(photoPath)) {
            result.add(0, photoPath)
        }
        return result
    }

    fun encodePhotoPaths(paths: List<String>): String =
        paths.filter { it.isNotBlank() }.distinct().joinToString("\n")

    fun primaryPhotoPath(paths: List<String>): String = paths.firstOrNull().orEmpty()

    fun allPhotosForDeletion(photoPath: String, photoPaths: String): List<String> =
        parsePhotoPaths(photoPath, photoPaths).filter { it.isNotBlank() }

    fun deletePhotoFiles(photoPath: String, photoPaths: String) {
        allPhotosForDeletion(photoPath, photoPaths).forEach { path ->
            runCatching { File(path).delete() }
        }
    }

    fun createCameraFile(context: Context, prefix: String): File {
        val dir = File(context.filesDir, "brew_photos").apply { mkdirs() }
        return File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
    }

    fun cameraUri(context: Context, file: File) =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
