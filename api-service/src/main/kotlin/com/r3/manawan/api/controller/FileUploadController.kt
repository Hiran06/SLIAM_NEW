package com.r3.manawan.api.controller

import com.google.common.io.ByteStreams.toByteArray
import com.r3.manawan.api.events.Publisher
import com.r3.manawan.api.extensions.getName
import com.r3.manawan.api.extensions.getOrganisation
import com.r3.manawan.api.model.Approval
import com.r3.manawan.api.model.FileStorage
import com.r3.manawan.api.model.enum.ApprovalStatus
import com.r3.manawan.api.model.enum.FileType
import com.r3.manawan.api.model.enum.Status
import com.r3.manawan.api.service.ApprovalService
import com.r3.manawan.api.service.FileService
import com.r3.manawan.api.service.OffLedgerService
import com.r3.manawan.api.service.OriginatorService
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.security.Principal
import java.time.LocalDate
import java.util.UUID
import javax.servlet.http.HttpServletRequest
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.util.StringUtils
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile

@RestController
open class FileController(
    private val offLedgerService: OffLedgerService,
    private val publisher: Publisher,
    private val fileService: FileService,
    private val approvalService: ApprovalService,
    private val originatorService: OriginatorService
) {
    val logger: Logger = LoggerFactory.getLogger(FileController::class.java)

    @Value("\${uploads-dir}")
    private val downloadDir = "uploads"

    @PostMapping("/uploadFile/{fileType}")
    @PreAuthorize("hasAuthority('manawan-asset-originator')")
    open fun uploadFile(
        principal: Principal?,
        @RequestParam("file") file: MultipartFile,
        @PathVariable fileType: String
    ): ResponseEntity<Any> {
        logger.info("User ${principal.getName()} has requested to upload file of type ${fileType}.")
        val reportType: FileType
        val approval: ApprovalStatus
        try {
            val originatorId = originatorService.getOriginatorByName(getOrganisation(principal)).id!!

            if (file.contentType != "text/csv") {
                return ResponseEntity(
                    ErrorResponse(ErrorCodes.FILE_UPLOAD_BAD_CONTENT_TYPE, "Only csv files allowed"),
                    HttpStatus.BAD_REQUEST
                )
            }

            if (fileType.toLowerCase() != "tokens" && fileType.toLowerCase() != "reports") {
                return ResponseEntity(
                    ErrorResponse(ErrorCodes.FILE_UPLOAD_BAD_FILE_TYPE, "Bad file type"),
                    HttpStatus.BAD_REQUEST
                )
            } else if (fileType.toLowerCase() == "tokens") {
                reportType = FileType.WeeklyCreationReport
                approval = ApprovalStatus.NotApproved

            } else {
                reportType = FileType.MonthlyUpdateReport
                approval = ApprovalStatus.Approved
            }

            val fileStorageLocation = Paths.get("$downloadDir/${fileType.toLowerCase()}").toAbsolutePath().normalize()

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
            val fileSave =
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
                )

            Files.copy(file.inputStream, targetLocation, StandardCopyOption.REPLACE_EXISTING)
            if (fileType.toLowerCase() == "tokens") {
                offLedgerService.saveTokensFromFile(targetLocation.toString(), fileSave, originatorId)
            }
            if (fileType.toLowerCase() == "reports") {
                offLedgerService.monthlyTokenUpdateReport(targetLocation.toString(), fileSave, originatorId)
                publisher.publishEvent(fileSave.id.toString(), reportType)
            }
            return ResponseEntity(fileSave.id!!, HttpStatus.OK)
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

    @GetMapping("/files")
    @PreAuthorize("hasAuthority('manawan-asset-originator')")
    open fun getFileList(@RequestParam approvalStatus: ApprovalStatus?): ResponseEntity<Any> {
        try {
            val files = approvalStatus?.let {
                fileService.listFile().filter { it.approvalStatus.equals(approvalStatus) }
            }
                ?: fileService.listFile()
            return ResponseEntity(files, HttpStatus.OK)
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

    @GetMapping("/files/unapproved")
    @PreAuthorize("hasAuthority('manawan-asset-originator')")
    open fun getUnapprovedFileList(): ResponseEntity<Any> {
        try {
            val files = fileService.listFile().filter { it.approval == null}
            return ResponseEntity(files, HttpStatus.OK)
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

    @GetMapping("/downloadFile/{fileId}")
    @PreAuthorize("hasAuthority('manawan-asset-originator')")
    open fun downloadFile(@PathVariable fileId: String, request: HttpServletRequest): ResponseEntity<Any>  {
        try {
            val file = fileService.getById(fileId)
            if (file.fileType == FileType.WeeklyCreationReport) {
                offLedgerService.updateFileWithLedgerId(file.fileLocation)
            }
            val resource = fileService.loadFileAsResource(fileId) ?:
                return ResponseEntity(ErrorResponse(
                    ErrorCodes.FILE_DOWNLOAD_UNKNOWN_FILE, fileId
                ), HttpStatus.NOT_FOUND)

            val originalName = fileService.getById(fileId).fileName
            val contentType = resource.let {
                try {
                    request.servletContext.getMimeType(resource.file.absolutePath)
                } catch (ex: IOException) {
                    ex.printStackTrace()
                    "text/csv"
                }
            } ?: "text/csv"
            return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"$originalName\"")
                .body(resource)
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

    @PostMapping("/approveFile/{fileId}")
    @PreAuthorize("hasAuthority('manawan-asset-originator')")
    open fun approveFile(
        principal: Principal?,
        @PathVariable fileId: String): ResponseEntity<Any> {
        return try {
            logger.info("Approving file $fileId")
            val file = fileService.getById(fileId)
            logger.info(file.fileType.toString())
            if (file.uploadedBy == principal.getName())
                return ResponseEntity(
                    ErrorResponse(ErrorCodes.APPROVER_CANNOT_BE_RESOURCE_CREATOR, "Approver cannot be the resource creator"),
                    HttpStatus.BAD_REQUEST
                )

            val approvalDb = approvalService.saveApproval(
                Approval(
                    id = null,
                    approvedBy = principal.getName(),
                    approvedDate = LocalDate.now()
                )
            )
            fileService.approveBasisTokens(fileId, approvalDb)
            publisher.publishEvent(file.id.toString(), file.fileType)
            ResponseEntity(HttpStatus.OK)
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