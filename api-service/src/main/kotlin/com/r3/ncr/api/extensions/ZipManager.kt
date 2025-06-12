package com.r3.ncr.api.extensions

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.file.Path
import java.nio.file.Paths
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

@Component
class ZipManager {
    companion object {
        /**
         * Size of the buffer to read/write data
         */
        private const val BUFFER_SIZE = 4096
    }

    @Value("\${uploads-dir}")
    private val safeDir = "uploads"

    fun zip(files: List<File>, zipFile: File) {
        validateFileLocation(zipFile.path)
        ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { output ->
            files.forEach { file ->
                if (file.length() > 1) {
                    FileInputStream(file).use { input ->
                        BufferedInputStream(input).use { origin ->
                            val entry = ZipEntry(file.name)
                            output.putNextEntry(entry)
                            origin.copyTo(output, BUFFER_SIZE)
                        }
                    }
                }
            }
        }
    }

    /**
     * @param zipFilePath
     * @param destDirectory
     * @throws IOException
     */
    @Throws(IOException::class)
    fun unzip(zipFilePath: File, destDirectory: String) {
        File(destDirectory).run {
            if (!exists()) {
                mkdirs()
            }
        }
        validateFileLocation(zipFilePath.path)
        ZipFile(zipFilePath).use { zip ->
            zip.entries().asSequence().forEach { entry ->
                zip.getInputStream(entry).use { input ->
                    val filePath = Paths.get(destDirectory, entry.name).toAbsolutePath().normalize()
                    if (!entry.isDirectory) {
                        // if the entry is a file, extracts it
                        extractFile(input, filePath)
                    } else {
                        // if the entry is a directory, make the directory
                        val dir = File(filePath.toUri())
                        dir.mkdir()
                    }
                }
            }
        }
    }

    /**
     * Extracts a zip entry (file entry)
     * @param inputStream
     * @param destinationFilePath
     * @throws IOException
     */
    @Throws(IOException::class)
    private fun extractFile(inputStream: InputStream, destinationFilePath: Path) {
        BufferedOutputStream(FileOutputStream(destinationFilePath.toFile())).use { bos ->
            val bytesIn = ByteArray(Companion.BUFFER_SIZE)
            var read: Int
            while (inputStream.read(bytesIn).also { read = it } != -1) {
                bos.write(bytesIn, 0, read)
            }
        }
    }

    private fun validateFileLocation(filePath: String){
        val baseDir = File(safeDir).canonicalFile
        if (!filePath.startsWith(baseDir.path)) {
            throw SecurityException("Invalid file path access attempt: $filePath")
        }
    }

}