package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.events.EventPublisher
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.model.FileUploadLog
import com.r3.ncr.api.service.FileUploadLogService
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.api.utils.ImpexUtil
import org.apache.commons.io.FilenameUtils
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.io.InputStreamResource
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.util.StringUtils
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import java.io.File
import java.io.FileInputStream
import java.nio.file.Files
import java.nio.file.Paths
import java.security.Principal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.*

@RestController
@RequestMapping("/impex")
open class ImportExportController(
    private val fileUploadLogService: FileUploadLogService,
    private val publisher: EventPublisher,
    private val cachingService: CachingService
) {

    val logger: Logger = LoggerFactory.getLogger(ImportExportController::class.java)

    @Value("\${uploads-dir}")
    private val downloadDir = "uploads"

    @PostMapping("/import/customers")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    open fun uploadCustomerBatchFile(
        principal: Principal?,
        @RequestParam("file") file: MultipartFile
    ): ResponseEntity<Any> {
        logger.info("Customer import endpoint called. User has requested to upload file: $file.name")
        return try {
            executeImport(principal, FileType.customer, file)
        } catch (e: Exception) {
            e.printStackTrace()
            return ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.formatMessage()),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping("/import/contracts")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    open fun uploadContractBatchFile(
        principal: Principal?,
        @RequestParam("file") file: MultipartFile
    ): ResponseEntity<Any> {
        logger.info("Contract import endpoint called. User has requested to upload file: $file.name")
        return try {
            executeImport(principal, FileType.contract, file)
        } catch (e: Exception) {
            e.printStackTrace()
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    e.formatMessage()
                ),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping("/import/assets")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    open fun uploadAssetBatchFile(
        principal: Principal?,
        @RequestParam("file") file: MultipartFile
    ): ResponseEntity<Any> {
        logger.info("Asset import endpoint called. User has requested to upload file: $file.name")
        return try {
            executeImport(principal, FileType.asset, file)
        } catch (e: Exception) {
            e.printStackTrace()
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    e.formatMessage()
                ),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping("/import/sites")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    open fun uploadSiteBatchFile(
        principal: Principal?,
        @RequestParam("file") file: MultipartFile
    ): ResponseEntity<Any> {
        logger.info("Site import endpoint called. User has requested to upload file: $file.name")
        return try {
            executeImport(principal, FileType.site, file)
        } catch (e: Exception) {
            e.printStackTrace()
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    e.formatMessage()
                ),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping("/import/customer-site-import")
    open fun uploadCustomerSiteImportBatchFile(
        principal: Principal?,
        @RequestParam("file") file: MultipartFile
    ): ResponseEntity<Any> {
        logger.info("CDM import EndPoint Called. User has requested to upload file: $file.name")
        return try {
            executeImport(principal, FileType.customer_site, file)
        } catch (e: Exception) {
            e.printStackTrace()
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    e.formatMessage()
                ),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping("/import/asset-install-base")
    open fun uploadAssetInstallBaseExtractFile(
        principal: Principal?,
        @RequestParam("file") file: MultipartFile
    ): ResponseEntity<Any> {
        logger.info("InstallBase import endpoint called. User has requested to upload file: $file.name")
        return try {
            executeImport(principal, FileType.asset_ib_extract, file)
        } catch (e: Exception) {
            e.printStackTrace()
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    e.message + " " + e.cause?.cause
                ),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping("/import/asset-geotag-scan")
    open fun uploadGeotagBatchFile(
        principal: Principal?,
        @RequestParam("file") file: MultipartFile
    ): ResponseEntity<Any> {
        logger.info("Asset Geotag scan import endpoint called. User has requested to upload file: $file.name")
        return try {
            executeImport(principal, FileType.asset_geotag_scan, file)
        } catch (e: Exception) {
            e.printStackTrace()
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    e.formatMessage()
                ),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping("/import/mcn-data-extract")
    open fun uploadMcnDataExtractBatchFile(
        principal: Principal?,
        @RequestParam("file") file: MultipartFile
    ): ResponseEntity<Any> {
        logger.info("MCN-Data-Extract import endpoint called. User has requested to upload file: $file.name")
        return try {
            executeImport(principal, FileType.service_contract, file)
        } catch (e: Exception) {
            e.printStackTrace()
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    e.formatMessage()
                ),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping("/import/asset-class-service-mapping")
    open fun uploadAssetClassServiceMappingFile(
        principal: Principal?,
        @RequestParam("file") file: MultipartFile
    ): ResponseEntity<Any> {
        logger.info("AssetClass-Service Mapping import endpoint called. User has requested to upload file: $file.name")
        return try {
            executeImport(principal, FileType.AssetClassServiceMap, file)
        } catch (e: Exception) {
            e.printStackTrace()
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    e.formatMessage()
                ),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/import/logs")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun listUploadLog(
        @RequestParam paramMap: MutableMap<String, String>,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting Upload log list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size, Sort.by(Sort.Order(Sort.Direction.DESC, "uploadedAt")))
            val logPage = fileUploadLogService.listFile(paramMap, pageable)

            val headers = HttpHeaders()
            headers.add("X-Total-Count", logPage.totalElements.toString())
            headers.add("X-PAGE-Count", logPage.totalPages.toString())
            ResponseEntity(logPage.content.map { it.toFileUploadLogDto() }.toMutableList(), headers, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    e.formatMessage()
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/import/logs/{logId}")
    fun getUploadLogDetailById(@PathVariable logId: String): ResponseEntity<Any?> {
        logger.info("Get the upload log detail for LogId: $logId")
        return try {
            val fileUploadLog = fileUploadLogService.getById(logId)
            ResponseEntity(fileUploadLog.toFileUploadLogDto(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    e.formatMessage()
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/import/logs/{logId}/srcfile")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun downloadIngestedSourceFile(@PathVariable logId: String): ResponseEntity<Any?> {
        logger.info("Downloading Ingested Source File for LogId: $logId")
        return try {
            val fileUploadLog = fileUploadLogService.getById(logId)
            val fileStorageLocation = Paths.get(fileUploadLog.fileLocation).toAbsolutePath().normalize()
            val targetLocation = fileStorageLocation.resolve(fileUploadLog.srcFile)
            val resource = InputStreamResource(FileInputStream(targetLocation.toFile()))

            ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=${fileUploadLog.srcFile}")
                .contentType(MediaType.parseMediaType("application/csv"))
                .body(resource)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    e.formatMessage()
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/complete-extract")
    fun downloadCompleteExtract(): ResponseEntity<Any?> {
        logger.info("Downloading Complete Extract ")
        return try {
            /*val fileUploadLog = fileUploadLogService.getById(logId)
            val fileStorageLocation = Paths.get(fileUploadLog.fileLocation).toAbsolutePath().normalize()
            val targetLocation = fileStorageLocation.resolve(fileUploadLog.summaryFile)
            val resource = InputStreamResource(FileInputStream(targetLocation.toFile()))*/

            ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=test.zip")
                .contentType(MediaType.parseMediaType("application/octet-stream"))
                .body(null)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    e.formatMessage()
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/import/logs/{logId}/summaryfile")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun downloadSummaryFile(@PathVariable logId: String): ResponseEntity<Any?> {
        logger.info("Downloading Summary File for LogId: $logId")
        return try {
            val fileUploadLog = fileUploadLogService.getById(logId)
            val fileStorageLocation = Paths.get(fileUploadLog.fileLocation).toAbsolutePath().normalize()
            val targetLocation = fileStorageLocation.resolve(fileUploadLog.summaryFile)
            val resource = InputStreamResource(FileInputStream(targetLocation.toFile()))

            ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=${fileUploadLog.summaryFile}")
                .contentType(MediaType.parseMediaType("application/csv"))
                .body(resource)

        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    e.formatMessage()
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    private fun executeImport(principal: Principal?, importType: FileType, file: MultipartFile): ResponseEntity<Any> {

        if ("text/csv" != file.contentType) {
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.FILE_UPLOAD_BAD_CONTENT_TYPE,
                    "Only csv[text/csv] files allowed but received ${file.contentType}"
                ),
                HttpStatus.BAD_REQUEST
            )
        }

        val fileStorageLocation = Paths.get(
            "$downloadDir/$importType/"
                    + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))
        )
            .toAbsolutePath().normalize()

        val fileName = StringUtils.cleanPath(file.originalFilename!!).let {
            if (it.length > 55) {
                it.substring(0, 55)
            }else it
        }

        val newFileName =
            FilenameUtils.getBaseName(fileName) + "-" + System.currentTimeMillis() + "." + FilenameUtils.getExtension(fileName)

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
        val persistImportFile = File(targetLocation.toString())
        file.transferTo(persistImportFile)

        val summaryFileName =
            FilenameUtils.getBaseName(persistImportFile.name) + "_Summary" + "." + FilenameUtils.getExtension(
                persistImportFile.name
            )
        val summaryFilePath = FilenameUtils.concat(persistImportFile.parent, summaryFileName)
        File(summaryFilePath).createNewFile()

        val saveFile = fileUploadLogService.saveFile(
            FileUploadLog(
                fileLocation = fileStorageLocation.toString(),
                srcFile = newFileName,
                srcCheckSum = ImpexUtil.getCheckSum(persistImportFile.inputStream()),
                fileType = importType,
                summaryFile = summaryFileName,
                summaryCheckSum = "",
                uploadedBy = principal?.name ?: "unknown",
                progressStatus = FileUploadStatus.FilePersisted
            )
        )
        publisher.publishImportEvent(saveFile.id.toString(), importType)
        cachingService.purgeAllCache()
        return ResponseEntity(
            ImportExecutionResponse(
                status = FileUploadStatus.FilePersisted,
                logId = saveFile.id,
                description = "Under-Process"
            ), HttpStatus.OK
        )
    }

}