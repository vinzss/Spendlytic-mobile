package com.spendlytic.mobile.core.security

import android.content.Context
import java.io.File

/**
 * Removes sensitive temporary exports (PDF/CSV) and OCR receipt images from cacheDir
 * on logout or when files exceed their short retention window.
 */
object CacheCleaner {
    private const val MAX_TEMP_AGE_MS = 15L * 60L * 1000L // 15 minutes

    fun clearAllSensitiveCaches(context: Context) {
        deleteDirectoryContents(File(context.cacheDir, "exports"))
        deleteDirectoryContents(File(context.cacheDir, "receipts"))
    }

    fun pruneExpiredExports(context: Context) {
        val now = System.currentTimeMillis()
        val dirs = listOf(File(context.cacheDir, "exports"), File(context.cacheDir, "receipts"))
        dirs.forEach { dir ->
            if (dir.isDirectory) {
                dir.listFiles()?.forEach { file ->
                    if (now - file.lastModified() > MAX_TEMP_AGE_MS) {
                        runCatching { file.delete() }
                    }
                }
            }
        }
    }

    private fun deleteDirectoryContents(dir: File) {
        if (!dir.isDirectory) return
        dir.listFiles()?.forEach { child ->
            runCatching { child.deleteRecursively() }
        }
    }
}
