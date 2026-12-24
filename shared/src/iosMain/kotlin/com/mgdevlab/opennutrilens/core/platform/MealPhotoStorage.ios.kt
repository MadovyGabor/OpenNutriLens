package com.mgdevlab.opennutrilens.core.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask

class IosMealPhotoStorage : MealPhotoStorage {
    @OptIn(ExperimentalForeignApi::class)
    override suspend fun deleteIfExists(relativePath: String) {
        val trimmed = relativePath.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("/") || trimmed.contains("..")) return
        withContext(Dispatchers.Default) {
            val fileManager = NSFileManager.defaultManager
            val docsUrl = fileManager.URLForDirectory(
                directory = NSDocumentDirectory,
                inDomain = NSUserDomainMask,
                appropriateForURL = null,
                create = false,
                error = null,
            ) ?: return@withContext
            val targetUrl: NSURL = docsUrl.URLByAppendingPathComponent(trimmed) ?: return@withContext
            val path = targetUrl.path ?: return@withContext
            if (fileManager.fileExistsAtPath(path)) {
                fileManager.removeItemAtURL(targetUrl, error = null)
            }
        }
    }

    override suspend fun readBytes(relativePath: String): ByteArray? = null

    @OptIn(ExperimentalForeignApi::class)
    override fun resolveDisplayModel(relativePath: String): Any? {
        val trimmed = relativePath.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("/") || trimmed.contains("..")) return null
        val fileManager = NSFileManager.defaultManager
        val docsUrl = fileManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = false,
            error = null,
        ) ?: return null
        return docsUrl.URLByAppendingPathComponent(trimmed)?.path
    }
}
