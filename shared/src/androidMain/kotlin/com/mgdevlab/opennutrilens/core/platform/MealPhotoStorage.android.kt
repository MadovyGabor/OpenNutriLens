package com.mgdevlab.opennutrilens.core.platform

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class AndroidMealPhotoStorage(
    private val context: Context,
) : MealPhotoStorage {
    override suspend fun deleteIfExists(relativePath: String) {
        val trimmed = relativePath.trim()
        if (trimmed.isEmpty()) return
        withContext(Dispatchers.IO) {
            val baseDir = context.filesDir.canonicalFile
            val target = File(baseDir, trimmed).canonicalFile
            if (target.path.startsWith(baseDir.path + File.separator) && target.exists()) {
                target.delete()
            }
        }
    }
}
