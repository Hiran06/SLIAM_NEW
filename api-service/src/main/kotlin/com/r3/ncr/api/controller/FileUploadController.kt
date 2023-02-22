package com.r3.ncr.api.controller

import com.google.common.io.ByteStreams.toByteArray
import com.r3.ncr.api.dto.ErrorCodes
import com.r3.ncr.api.dto.ErrorResponse
import java.nio.file.Files
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.security.Principal
import java.util.UUID
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.util.StringUtils
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile

@RestController("/uploadFile")
open class FileUploadController {
    val logger: Logger = LoggerFactory.getLogger(FileUploadController::class.java)

    @Value("\${uploads-dir}")
    private val downloadDir = "uploads"

    @PostMapping("/uploadFile/{fileType}")
    //@PreAuthorize("hasAuthority('ncr-admin')")
    open fun uploadFile(
        principal: Principal?,
        @RequestParam("file") file: MultipartFile): ResponseEntity<Any> {
        logger.info("User has requested to upload file.")
        try {
            if (file.contentType != "text/csv") {
                return ResponseEntity(
                    ErrorResponse(ErrorCodes.FILE_UPLOAD_BAD_CONTENT_TYPE, "Only csv files allowed"),
                    HttpStatus.BAD_REQUEST
                )
            }

            val fileStorageLocation = Paths.get("$downloadDir/csv").toAbsolutePath().normalize()

            val fileName = StringUtils.cleanPath(file.originalFilename!!)
            val fileChecksum = MessageDigest.getInstance("MD5").digest(toByteArray(file.inputStream))
            val fileID = UUID.randomUUID().toString()
            val newFileName = "$fileID.csv"

            Files.createDirectories(fileStorageLocation)

            // Check if the file's name contains invalid characters
            if (fileName.contains("..")) {
                return ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.FILE_UPLOAD_BAD_FILE_NAME,
                        "Filename contains invalid path sequence $fileName"
                    ),
                    HttpStatus.BAD_REQUEST
                )
            }

            // Copy file to the target location (Replacing existing file with the same name)
            val targetLocation = fileStorageLocation.resolve(newFileName)
            /*val fileSave =
                fileService.saveFile(
                    FileStorage(
                        fileID,
                        fileChecksum.toString(),
                        LocalDate.now(),
                        LocalDate.now(),
                        fileName,
                        targetLocation.toString(),
                        reportType,
                        Status.NonStarted,
                        principal.getName(),
                        approval
                    )
                )*/

            Files.copy(file.inputStream, targetLocation, StandardCopyOption.REPLACE_EXISTING)
            return ResponseEntity("SUCCESS", HttpStatus.OK)
        } catch (e: Exception) {
            e.printStackTrace()
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    e.message
                ),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

}