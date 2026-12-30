package com.ilyas.studymate.core.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.util.UUID

/**
 * Manages app-private storage for academic resource files (SRS 3.6 / 4.2) with path traversal
 * protection and FileProvider URI generation for safe external viewing.
 */
class LocalFileStorage(
    private val rootDirectory: File,
    private val fileProviderAuthority: String? = null,
) {
    constructor(context: Context) : this(
        rootDirectory = File(context.applicationContext.filesDir, RESOURCES_SUBDIR),
        fileProviderAuthority = "${context.applicationContext.packageName}$FILE_PROVIDER_AUTHORITY_SUFFIX",
    )

    fun sanitizeFileName(rawName: String): String {
        val baseName = rawName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace("..", "_")
            .replace(DISALLOWED_NAME_CHARS, "_")
            .trim('.', '_', ' ')
        val safeName = if (baseName.isEmpty()) DEFAULT_FILE_NAME else baseName
        return safeName.take(MAX_FILE_NAME_LENGTH)
    }

    fun saveFile(preferredFileName: String, inputStream: InputStream): File {
        ensureRootDirectory()
        val storedName = "${UUID.randomUUID()}_${sanitizeFileName(preferredFileName)}"
        val destination = File(rootDirectory, storedName)
        require(isInsideRoot(destination)) {
            "Resolved destination escapes the app resource directory."
        }
        inputStream.use { source ->
            destination.outputStream().use { target ->
                source.copyTo(target)
            }
        }
        return destination
    }

    fun resolveExistingFile(relativeNameOrPath: String): File? {
        if (relativeNameOrPath.isBlank()) return null
        val inputFile = File(relativeNameOrPath)
        val candidate = if (inputFile.isAbsolute) inputFile else File(rootDirectory, relativeNameOrPath)
        return if (isInsideRoot(candidate) && candidate.exists() && candidate.isFile) {
            candidate
        } else {
            null
        }
    }

    fun openInputStream(file: File): InputStream? {
        if (!isInsideRoot(file) || !file.exists() || !file.isFile) {
            return null
        }
        return FileInputStream(file)
    }

    fun deleteFile(file: File): Boolean {
        if (!isInsideRoot(file)) return false
        return file.exists() && file.delete()
    }

    fun getShareableUri(context: Context, file: File): Uri {
        val authority = checkNotNull(fileProviderAuthority) {
            "FileProvider authority is not configured for this LocalFileStorage instance."
        }
        require(isInsideRoot(file) && file.exists() && file.isFile) {
            "File must exist inside the app resource directory."
        }
        return FileProvider.getUriForFile(context, authority, file)
    }

    private fun ensureRootDirectory() {
        if (!rootDirectory.exists()) {
            check(rootDirectory.mkdirs() || rootDirectory.exists()) {
                "Failed to create resource storage directory."
            }
        }
    }

    private fun isInsideRoot(candidate: File): Boolean {
        val rootPath = rootDirectory.canonicalFile.path
        val candidatePath = candidate.canonicalFile.path
        return candidatePath == rootPath || candidatePath.startsWith(rootPath + File.separator)
    }

    companion object {
        const val RESOURCES_SUBDIR = "resources"
        const val FILE_PROVIDER_AUTHORITY_SUFFIX = ".fileprovider"
        private const val DEFAULT_FILE_NAME = "resource_file"
        private const val MAX_FILE_NAME_LENGTH = 120
        private val DISALLOWED_NAME_CHARS = Regex("[^A-Za-z0-9._-]")
    }
}
