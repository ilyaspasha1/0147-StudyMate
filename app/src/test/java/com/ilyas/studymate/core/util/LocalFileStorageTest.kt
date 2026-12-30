package com.ilyas.studymate.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets

class LocalFileStorageTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun savesReadsResolvesAndDeletesFileInsideResourcesDir() {
        val rootDir = tempFolder.newFolder("resources")
        val storage = LocalFileStorage(rootDirectory = rootDir)
        val content = "Lecture 1 - MVVM & Jetpack Compose"

        val saved = storage.saveFile(
            preferredFileName = "lecture_1.txt",
            inputStream = ByteArrayInputStream(content.toByteArray(StandardCharsets.UTF_8)),
        )
        assertTrue(saved.exists())
        assertTrue(saved.parentFile?.canonicalFile == rootDir.canonicalFile)

        val resolved = storage.resolveExistingFile(saved.name)
        assertNotNull(resolved)
        assertEquals(saved.canonicalPath, resolved?.canonicalPath)

        val readBack = storage.openInputStream(resolved!!)?.use {
            it.readBytes().toString(StandardCharsets.UTF_8)
        }
        assertEquals(content, readBack)

        assertTrue(storage.deleteFile(resolved))
        assertFalse(resolved.exists())
        assertNull(storage.resolveExistingFile(saved.name))
    }

    @Test
    fun sanitizesUnsafeNamesAndBlocksPathTraversal() {
        val rootDir = tempFolder.newFolder("resources")
        val outsideFile = tempFolder.newFile("secret.txt").apply {
            writeText("outside")
        }
        val storage = LocalFileStorage(rootDirectory = rootDir)

        val sanitized = storage.sanitizeFileName("../../evil dir/my notes (1).pdf")
        assertFalse(sanitized.contains("/"))
        assertFalse(sanitized.contains("\\"))
        assertFalse(sanitized.contains(".."))
        assertTrue(sanitized.endsWith(".pdf"))

        assertEquals("resource_file", storage.sanitizeFileName("..."))
        assertNull(storage.resolveExistingFile("../secret.txt"))
        assertNull(storage.resolveExistingFile(outsideFile.absolutePath))
        assertNull(storage.openInputStream(outsideFile))
        assertFalse(storage.deleteFile(outsideFile))
        assertTrue(outsideFile.exists())
    }

    @Test
    fun handlesMissingFilesWithoutCrashing() {
        val rootDir = tempFolder.newFolder("resources")
        val storage = LocalFileStorage(rootDirectory = rootDir)
        val missing = rootDir.resolve("does_not_exist.pdf")

        assertNull(storage.resolveExistingFile("does_not_exist.pdf"))
        assertNull(storage.resolveExistingFile("   "))
        assertNull(storage.openInputStream(missing))
        assertFalse(storage.deleteFile(missing))
    }
}
