package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.ErrorCodes
import com.r3.ncr.api.dto.ErrorResponse
import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.dto.toFileUploadLogDto
import com.r3.ncr.api.enums.*
import com.r3.ncr.api.events.EventPublisher
import com.r3.ncr.api.exception.DataIntegrityException
import com.r3.ncr.api.exception.ExceptionMessages.Companion.EXTRACT_IN_PROGRESS
import com.r3.ncr.api.exception.ExceptionMessages.Companion.FILE_LOCATION_NOT_FOUND
import com.r3.ncr.api.exception.ExceptionMessages.Companion.FILE__NOT_FOUND
import com.r3.ncr.api.exception.ExceptionMessages.Companion.INTERNAL_ERROR
import com.r3.ncr.api.exception.ExceptionMessages.Companion.UPLOAD_IN_PROGRESS
import com.r3.ncr.api.exception.ParameterValidationException
import com.r3.ncr.api.exception.SystemBusyException
import com.r3.ncr.api.extensions.*
import com.r3.ncr.api.model.FileUploadLog
import com.r3.ncr.api.repository.FileUploadLogRepository
import com.r3.ncr.api.service.FileUploadLogService
import com.r3.ncr.api.service.import.ImportFieldValidation.CustomerNbrValidation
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
import java.io.FileNotFoundException
import java.nio.file.Files
import java.nio.file.Paths
import java.security.Principal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.r3.ncr.api.model.FileStorageLocation
import com.r3.ncr.api.repository.FileStorageLocationRepository


data class RequestExtractRequest(val fileType: ExportFileType, val customerNbr: String)

@RestController
@RequestMapping("/impex")
open class ImportExportController(
    private val fileUploadLogService: FileUploadLogService,
    private val fileUploadLogRepository: FileUploadLogRepository,
    private val publisher: EventPublisher,
    private val fileStorageLocationRepository: FileStorageLocationRepository
) {

    val logger: Logger = LoggerFactory.getLogger(ImportExportController::class.java)

    @Value("\${uploads-dir}")
    private val downloadDir = "uploads"

    companion object {
        private const val SUMMARY_RESPONSE_TYPE = "summary"
    }

    @PostMapping("/import/customer-site-import")
    open fun uploadCustomerSiteImportBatchFile(
        principal: Principal,
        @RequestParam("file") file: MultipartFile
    ): ResponseEntity<Any> {
        logger.info("CDM import EndPoint Called. User has requested to upload file: $file.name")
        return try {
            executeImport(principal, FileType.customer_site, file)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            return ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, INTERNAL_ERROR),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping("/import/asset-install-base")
    open fun uploadAssetInstallBaseExtractFile(
        principal: Principal,
        @RequestParam("file") file: MultipartFile
    ): ResponseEntity<Any> {
        logger.info("InstallBase import endpoint called. User has requested to upload file: $file.name")
        return try {
            executeImport(principal, FileType.asset_ib_extract, file)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    INTERNAL_ERROR
                ),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping("/import/asset-geotag-scan")
    open fun uploadGeotagBatchFile(
        principal: Principal,
        @RequestParam("file") file: MultipartFile
    ): ResponseEntity<Any> {
        logger.info("Asset Geotag scan import endpoint called. User has requested to upload file: $file.name")
        return try {
            executeImport(principal, FileType.asset_geotag_scan, file)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    INTERNAL_ERROR
                ),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping("/import/mcn-data-extract")
    open fun uploadMcnDataExtractBatchFile(
        principal: Principal,
        @RequestParam("file") file: MultipartFile
    ): ResponseEntity<Any> {
        logger.info("MCN-Data-Extract import endpoint called. User has requested to upload file: $file.name")
        return try {
            executeImport(principal, FileType.service_contract, file)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    INTERNAL_ERROR
                ),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping("/import/asset-class-service-mapping")
    open fun uploadAssetClassServiceMappingFile(
        principal: Principal,
        @RequestParam("file") file: MultipartFile,
        @RequestParam("isFullUpload") isFullUpload: Boolean =false
    ): ResponseEntity<Any> {
        logger.info("AssetClass-Service Mapping import endpoint called. User has requested to upload file: $file.name, isFullUpload:$isFullUpload")
        return try {
            val paramMap: MutableMap<String, Any> = mutableMapOf(
                "isFullUpload" to isFullUpload
            )
            executeImport(principal, FileType.AssetClassServiceMap, file,paramMap)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    INTERNAL_ERROR
                ),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping("/import/service-coverage")
    open fun uploadServiceCoverageFile(
        principal: Principal,
        @RequestParam("file") file: MultipartFile
    ): ResponseEntity<Any> {
        logger.info("Service Coverage import endpoint called. User has requested to upload file: $file.name")
        return try {
            executeImport(principal, FileType.ServiceCoverage, file)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    INTERNAL_ERROR
                ),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping("/import/service-type")
    open fun uploadServiceTypeFile(
        principal: Principal,
        @RequestParam("file") file: MultipartFile
    ): ResponseEntity<Any> {
        logger.info("Service Type import endpoint called. User has requested to upload file: $file.name")
        return try {
            executeImport(principal, FileType.ServiceType, file)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    INTERNAL_ERROR
                ),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping("/import/pid-master")
    open fun uploadPidMasterFile(
        principal: Principal,
        @RequestParam("file") file: MultipartFile
    ): ResponseEntity<Any> {
        logger.info("Service Type import endpoint called. User has requested to upload file: $file.name")
        return try {
            executeImport(principal, FileType.PIDMaster, file)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    INTERNAL_ERROR
                ),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/import/process-import")
    open fun processAllPersistedImportBatchFile(
        principal: Principal
    ): ResponseEntity<Any> {
        logger.info("Processing for all the imported & persisted files started")
        return try {

            val inProgressCount =  fileUploadLogRepository.countByProgressStatusAndAction(FileUploadStatus.InProgress, FileImpexAction.DOWNLOAD)
            if(inProgressCount > 0){
                throw SystemBusyException()
            }

            publisher.publishProcessPersistedImportEvent()
            Thread.sleep(1000)
            val persistedCount = fileUploadLogRepository.countByProgressStatusAndAction(FileUploadStatus.FilePersisted, FileImpexAction.UPLOAD)
            val engineProcessingStatus = if (persistedCount == 0) {
                val inProcessCount = fileUploadLogRepository.countByProgressStatusAndAction(FileUploadStatus.InProgress, FileImpexAction.UPLOAD)
                if (inProcessCount == 0) {
                    ImportEngineProcessingStatus.NoBatchJobToProcess
                } else ImportEngineProcessingStatus.BatchJobInProcess
            } else ImportEngineProcessingStatus.BatchJobInPipeline
            ResponseEntity(engineProcessingStatus, HttpStatus.OK)
        } catch (se: SystemBusyException){
            logger.error(se.formatMessage())
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.SYSTEM_BUSY,
                    EXTRACT_IN_PROGRESS
                ),
                HttpStatus.TOO_MANY_REQUESTS
            )
        }
        catch (e: Exception) {
            logger.error(e.formatMessage())
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    INTERNAL_ERROR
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
            val pageable: Pageable = PageRequest.of(page, size)
            if (paramMap["responseType"] == SUMMARY_RESPONSE_TYPE) {
                val latestUploads = fileUploadLogService.getLatestUploadsForEachFileType()
                ResponseEntity(latestUploads.map { it.toFileUploadLogDto() }, HttpStatus.OK)
            }else {
                val logPage = fileUploadLogService.listFile(paramMap, pageable)

                val headers = HttpHeaders()
                headers.add(HEADER_PAGINATION_TOTAL_COUNT, logPage.totalElements.toString())
                headers.add(HEADER_PAGINATION_PAGE_COUNT, logPage.totalPages.toString())
                ResponseEntity(logPage.content.map { it.toFileUploadLogDto() }.toMutableList(), headers, HttpStatus.OK)
            }
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    INTERNAL_ERROR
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
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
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
            if(!fileUploadLog.fileLocation.isNullOrEmpty()){
                validateFileLocation(fileUploadLog.fileLocation)
                val fileStorageLocation = Paths.get(fileUploadLog.fileLocation).toAbsolutePath().normalize()
                val targetLocation = fileStorageLocation.resolve(fileUploadLog.srcFile)
                val resource = InputStreamResource(FileInputStream(targetLocation.toFile()))

                if(!targetLocation.toFile().exists()){
                    throw FileNotFoundException()
                }

                ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=${fileUploadLog.srcFile}")
                    .contentType(MediaType.parseMediaType("application/csv"))
                    .body(resource)
            } else throw DataIntegrityException()
        } catch (e: DataIntegrityException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.FILE_LOCATION_NOT_FOUND, FILE_LOCATION_NOT_FOUND
                ), HttpStatus.BAD_REQUEST
            )
        } catch (e: FileNotFoundException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.FILE_DOES_NOT_EXIST, FILE__NOT_FOUND
                ), HttpStatus.BAD_REQUEST
            )
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @PostMapping("/export/complete-extract")
    fun downloadCompleteExtract(
        principal: Principal,
        @RequestBody request: RequestExtractRequest): ResponseEntity<Any> {
        logger.info("Downloading Complete Extract ")
        return try {
            val mcns = if(request.fileType == ExportFileType.MAC_FILES) validateMCNs(request.customerNbr) else emptyList()
            val extractFileType = if(request.fileType == ExportFileType.MAC_FILES) FileType.complete_extract else FileType.non_mac_complete_extract
            executeExport(principal, extractFileType, mcns)
        } catch (se: SystemBusyException){
            logger.error(se.formatMessage())
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.SYSTEM_BUSY,
                    UPLOAD_IN_PROGRESS
                ),
                HttpStatus.TOO_MANY_REQUESTS
            )
        } catch (pe: ParameterValidationException){
            logger.error(pe.formatMessage())
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR,
                    pe.message
                ),
                HttpStatus.TOO_MANY_REQUESTS
            )
        }catch (e: Exception) {
            logger.error(e.formatMessage())
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    INTERNAL_ERROR
                ),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    private fun validateMCNs(mcnString: String): List<String>{
        val mcns = if(mcnString.isBlank()){
            throw ParameterValidationException("MCNs is mandatory")
        }else{
            val cns = mcnString.splitToList(",").map { it.trim() }
            cns.map {
                val validity = it.validate(
                    fieldName = "Customer Nbr",
                    mandatory = true,
                    maxLen = CustomerNbrValidation.maxLength,
                    minLen = CustomerNbrValidation.minLength,
                    rules = CustomerNbrValidation.rules
                )
                if(!validity.isValid){
                    throw ParameterValidationException(validity.message)
                }
            }
            if(cns.size > 300){
                throw ParameterValidationException("Maximum of 300 MCNs allowed")
            }
            cns
        }
        return mcns
    }

    @GetMapping("/export/unknown-site-geo-scan-report")
    fun downloadNewScanSiteReport(principal: Principal): ResponseEntity<Any> {
        logger.info("Downloading New scan Site Report")
        return try {
            executeExport(principal, FileType.new_scan_site_report, emptyList())
        } catch (se: SystemBusyException){
            logger.error(se.formatMessage())
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.SYSTEM_BUSY,
                    UPLOAD_IN_PROGRESS
                ),
                HttpStatus.TOO_MANY_REQUESTS
            )
        }
        catch (e: Exception) {
            logger.error(e.formatMessage())
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR,
                    INTERNAL_ERROR
                ),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/import/logs/{logId}/summaryfile")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun downloadSummaryFile(@PathVariable logId: String): ResponseEntity<Any?> {
        logger.info("Downloading Summary File for LogId: $logId")
        return try {
            val fileUploadLog = fileUploadLogService.getById(logId)
            if(!fileUploadLog.fileLocation.isNullOrEmpty()){
                val fileStorageLocation = Paths.get(fileUploadLog.fileLocation).toAbsolutePath().normalize()
                val targetLocation = fileStorageLocation.resolve(fileUploadLog.summaryFile)
                val resource = InputStreamResource(FileInputStream(targetLocation.toFile()))

                if(!targetLocation.toFile().exists()){
                    throw FileNotFoundException("File doesn't exist")
                }

                ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=${fileUploadLog.summaryFile}")
                    .contentType(MediaType.parseMediaType("application/csv"))
                    .body(resource)
            } else throw DataIntegrityException()
        } catch (e: DataIntegrityException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.FILE_LOCATION_NOT_FOUND, FILE_LOCATION_NOT_FOUND
                ), HttpStatus.BAD_REQUEST
            )
        } catch (e: FileNotFoundException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.FILE_DOES_NOT_EXIST, FILE__NOT_FOUND
                ), HttpStatus.BAD_REQUEST
            )
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/manual/download")
    fun downloadUserManual(@RequestParam fileId: String): ResponseEntity<Any?> {
        logger.info("Downloading user manual for FileId: $fileId")
        return try {
            val fileStorageLocation = fileStorageLocationRepository.findByFileIdAndStatus(fileId, "ACTIVE")
                .orElseThrow { DataIntegrityException() }

            logger.info("Manual download request for fileId: {}, filename: {}, fileLocation: {}",
                fileId, fileStorageLocation.filename, fileStorageLocation.fileLocation)

            val safeFileName = StringUtils.cleanPath(fileStorageLocation.filename)
            if (safeFileName.isBlank() || safeFileName.contains("..")) {
                throw SecurityException("Invalid file name")
            }

            val baseLocation = Paths.get(fileStorageLocation.fileLocation).toAbsolutePath().normalize()
            val targetLocation = baseLocation.resolve(safeFileName).normalize()

            if (!targetLocation.startsWith(baseLocation)) {
                throw SecurityException("Invalid file access attempt")
            }
            if (!Files.exists(targetLocation)) {
                throw FileNotFoundException("File doesn't exist")
            }

            val extension = FilenameUtils.getExtension(safeFileName).lowercase()
            val contentType = when (extension) {
                "doc" -> MediaType.parseMediaType("application/msword")
                "docx" -> MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                "pdf" -> MediaType.APPLICATION_PDF
                else -> MediaType.APPLICATION_OCTET_STREAM
            }

            val resource = InputStreamResource(FileInputStream(targetLocation.toFile()))

            ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=$safeFileName")
                .contentType(contentType)
                .body(resource)
        } catch (e: DataIntegrityException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.FILE_LOCATION_NOT_FOUND, FILE_LOCATION_NOT_FOUND
                ), HttpStatus.BAD_REQUEST
            )
        } catch (e: FileNotFoundException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.FILE_DOES_NOT_EXIST, FILE__NOT_FOUND
                ), HttpStatus.BAD_REQUEST
            )
        } catch (e: SecurityException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, "Invalid file access"
                ), HttpStatus.BAD_REQUEST
            )
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    private fun executeImport(principal: Principal, importType: FileType, file: MultipartFile): ResponseEntity<Any> {
        return executeImport(principal,importType,file,mutableMapOf())
    }
    private fun executeImport(principal: Principal, importType: FileType, file: MultipartFile,paramMap: MutableMap<String, Any>): ResponseEntity<Any> {
        // Check both content type and file extension
        val allowedContentTypes = setOf("text/csv", "application/csv")
        val fileExtension = FilenameUtils.getExtension(file.originalFilename ?: "")

        if (file.contentType !in allowedContentTypes || fileExtension.lowercase() != "csv") {
            return ResponseEntity(
                ErrorResponse(
                    ErrorCodes.FILE_UPLOAD_BAD_CONTENT_TYPE,
                    "Only CSV files are allowed. Received file with extension: .$fileExtension"
                ),
                HttpStatus.BAD_REQUEST
            )
        }

        val today = LocalDateTime.now()
        val fileStorageLocation = listOf(
            importType,
            today.year,
            today.month,
            today.dayOfMonth
        ).fold(Paths.get(downloadDir)) { p, e -> p.resolve(e.toString()) }.toAbsolutePath().normalize()

        Files.createDirectories(fileStorageLocation)

        val fileName = StringUtils.cleanPath(file.originalFilename!!).let {
            if (it.length > 40) {
                it.substring(0, 40)
            } else it
        }

        val newFileName =
            FilenameUtils.getBaseName(fileName) + "-" + today.atZone(ZoneId.systemDefault()).toInstant()
                .toEpochMilli() + "." + FilenameUtils.getExtension(
                file.originalFilename
            )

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
        validateFileLocation(persistImportFile.path)
        file.transferTo(persistImportFile)

        val summaryFileName =
            FilenameUtils.getBaseName(persistImportFile.name) + "_Summary" + "." + FilenameUtils.getExtension(
                persistImportFile.name
            )
        val summaryFilePath = FilenameUtils.concat(persistImportFile.parent, summaryFileName)
        File(summaryFilePath).createNewFile()

        val isFullUpload = if (paramMap.isNotEmpty()) {
            paramMap["isFullUpload"] as? Boolean ?: false
        }else {
            false
        }
        logger.info("FileType : $importType, isFullUpload:$isFullUpload")
        val saveFile = fileUploadLogService.saveFile(
            FileUploadLog(
                fileLocation = fileStorageLocation.toString(),
                srcFile = newFileName,
                srcCheckSum = persistImportFile.inputStream().use { it.checkSum() },
                fileType = importType,
                summaryFile = summaryFileName,
                uploadedBy = principal.loginId(),
                progressStatus = FileUploadStatus.FilePersisted,
                action = FileImpexAction.UPLOAD,
                isFullUpload = isFullUpload
            )
        )
        logger.info("File[$importType] persisted successfully. LogId: " + saveFile.id)

        return ResponseEntity(
            ImportExecutionResponse(
                status = FileUploadStatus.FilePersisted,
                logId = saveFile.id,
                description = "Under-Process"
            ), HttpStatus.OK
        )
    }

    private fun executeExport(principal: Principal, importType: FileType, mcns: List<String>): ResponseEntity<Any> {
        val inProgressCount =  fileUploadLogRepository.countByProgressStatusAndAction(FileUploadStatus.InProgress, FileImpexAction.UPLOAD)
        if(inProgressCount > 0){
            throw SystemBusyException(UPLOAD_IN_PROGRESS)
        }

        val pathSep = File.separator
        val fileStorageLocation = Paths.get(
            "$downloadDir$pathSep$importType$pathSep"
                    + LocalDate.now()
                .format(DateTimeFormatter.ofPattern("yyyy" + pathSep + "MM" + pathSep + "dd")) + pathSep + System.currentTimeMillis()
        )
            .toAbsolutePath().normalize()
        Files.createDirectories(fileStorageLocation)

        // Copy file to the target location (Replacing existing file with the same name)

        val saveFile = fileUploadLogService.saveFile(
            FileUploadLog(
                fileLocation = fileStorageLocation.toString(),
                fileType = importType,
                uploadedBy = principal.loginId(),
                progressStatus = FileUploadStatus.InProgress,
                action = FileImpexAction.DOWNLOAD
            )
        )
        publisher.publishExportEvent(saveFile.id.toString(), importType, mcns)

        return ResponseEntity(
            ImportExecutionResponse(
                status = saveFile.progressStatus!!,
                logId = saveFile.id,
                description = "Under-Process"
            ), HttpStatus.OK
        )
    }

    private fun validateFileLocation(filePath: String){
        val baseDir = File(downloadDir).canonicalFile
        if (!filePath.startsWith(baseDir.path)) {
            throw SecurityException("Invalid file path access attempt: $filePath")
        }
    }

}