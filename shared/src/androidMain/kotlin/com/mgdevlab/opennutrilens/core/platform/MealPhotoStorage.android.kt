package com.mgdevlab.opennutrilens.core.platform

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class AndroidMealPhotoStorage(
    private val context: Context,
) : MealPhotoStorage {
    override suspend fun deleteIfExists(relativePath: String) {
        withContext(Dispatchers.IO) {
            val target = resolveSafeFile(relativePath) ?: return@withContext
            if (target.exists()) {
                target.delete()
            }
        }
    }

    override suspend fun readBytes(relativePath: String): ByteArray? = withContext(Dispatchers.IO) {
        val target = resolveSafeFile(relativePath) ?: return@withContext null
        if (!target.exists() || !target.isFile) return@withContext null
        runCatching { target.readBytes() }.getOrNull()
    }

    override fun resolveDisplayModel(relativePath: String): Any? {
        val target = resolveSafeFile(relativePath) ?: return null
        return target.takeIf { it.exists() && it.isFile }
    }

    private fun resolveSafeFile(relativePath: String): File? {
        val trimmed = relativePath.trim()
        if (trimmed.isEmpty()) return null
        val baseDir = context.filesDir.canonicalFile
        val target = File(baseDir, trimmed).canonicalFile
        return target.takeIf { it.path.startsWith(baseDir.path + File.separator) }
    }
}
