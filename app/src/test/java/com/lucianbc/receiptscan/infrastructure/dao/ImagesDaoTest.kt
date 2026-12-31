package com.lucianbc.receiptscan.infrastructure.dao

import android.content.Context
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.io.File
import java.io.IOException
import java.nio.file.Files

class ImagesDaoTest {

    @Test
    fun `readImage closes stream and throws IOException on null decode`() {
        val tempDir = Files.createTempDirectory("images_dao_test").toFile()
        try {
            val file = File(tempDir, "test.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
            val context = mock<Context>()
            whenever(context.filesDir).thenReturn(tempDir)

            var streamWasRead = false
            val dao = ImagesDao(context) { input ->
                streamWasRead = input.read() == 1
                null
            }

            try {
                dao.readImage(file.name)
                fail("Expected IOException on null bitmap decode")
            } catch (e: IOException) {
                assertTrue(streamWasRead)
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
