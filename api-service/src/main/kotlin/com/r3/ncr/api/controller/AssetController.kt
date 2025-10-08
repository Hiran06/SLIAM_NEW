package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.enums.FileImpexAction
import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.DataIntegrityException
import com.r3.ncr.api.exception.ExceptionMessages.Companion.ASSET_FETCH_FAILED
import com.r3.ncr.api.exception.ExceptionMessages.Companion.ASSET_HISTORY_FETCH_FAILED
import com.r3.ncr.api.exception.ExceptionMessages.Companion.AUTOMATION_RULE_FAILED
import com.r3.ncr.api.exception.ExceptionMessages.Companion.CUSTOMER_MAP_FETCH_FAILED
import com.r3.ncr.api.exception.ExceptionMessages.Companion.FILE_LOCATION_NOT_FOUND
import com.r3.ncr.api.exception.ExceptionMessages.Companion.FILE__NOT_FOUND
import com.r3.ncr.api.exception.ExceptionMessages.Companion.INTERNAL_ERROR
import com.r3.ncr.api.exception.ExceptionMessages.Companion.RECORD_NOT_FOUND
import com.r3.ncr.api.exception.ExceptionMessages.Companion.TRY_AGAIN
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.HEADER_PAGINATION_PAGE_COUNT
import com.r3.ncr.api.extensions.HEADER_PAGINATION_TOTAL_COUNT
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.loginId
import com.r3.ncr.api.model.FileUploadLog
import com.r3.ncr.api.service.*
import jakarta.servlet.http.HttpServletResponse
import jakarta.servlet.http.HttpSession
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
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.web.bind.annotation.*
import java.io.*
import java.nio.file.Files
import java.nio.file.Paths
import java.security.Principal
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@RestController
@RequestMapping("/assets")
class AssetController(
    private val assetService: AssetService,
    private val contractService: ContractService,
    private val assetAuditService: AssetAuditService,
    //private var userService: KeycloakManagementService,
    private var userInfoService: UserInfoService,
    private val fileUploadLogService: FileUploadLogService,
    private val asyncAssetService: AsyncAssetService
) {

    @Value("\${uploads-dir}")
    private val downloadDir = "uploads"

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(AssetController::class.java)
        private val defaultNCRCustomerId = "ncr-customer@r3ncrorg.onmicrosoft.com"
    }

    @GetMapping
    fun getAllActiveAsset(
        @RequestParam paramMap: MutableMap<String, String>,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting active asset list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)

            /*if (isCustomerUser()) {
                paramMap["customerNbr"] = userService.getAuthenticCustomerNbr()!!
            }*/
            val assetPage = assetService.listAsset(paramMap, pageable)

            val headers = HttpHeaders()
            headers.add(HEADER_PAGINATION_TOTAL_COUNT, assetPage.totalElements.toString())
            headers.add(HEADER_PAGINATION_PAGE_COUNT, assetPage.totalPages.toString())
            ResponseEntity(assetPage.content.map {
                val contractDtos = it.contractAssets.map { ca ->
                    val contract = contractService.getContractFromOffLedgerById(ca.contractId!!)
                    ContractDto(
                        id = contract!!.id,
                        contractNbr = contract.contractNbr,
                        contractModifier = contract.contractModifier,
                        category = contract.category,
                        status = contract.status
                    )
                }
                it.toAssetDto().copy(contracts = contractDtos)
            }, headers, HttpStatus.OK)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, "$ASSET_FETCH_FAILED $TRY_AGAIN"),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/{assetId}")
    fun getAssetById(@PathVariable assetId: String): ResponseEntity<Any?> {
        logger.info("getting asset by id $assetId")
        return try {
            val asset = assetService.getAssetById(assetId)
            ResponseEntity(asset, HttpStatus.OK)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, "$ASSET_FETCH_FAILED $TRY_AGAIN"),
                HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/{assetId}/history")
    fun listAssetActivityHistory(
        @PathVariable assetId: String,
        @RequestParam filterMap: MutableMap<String, String>,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "10") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting asset history list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)
            val assetHistoryPage = assetService.listHistoryByAssetIdAndFilter(assetId, filterMap, pageable)

            val headers = HttpHeaders()
            headers.add(HEADER_PAGINATION_TOTAL_COUNT, assetHistoryPage.totalElements.toString())
            headers.add(HEADER_PAGINATION_PAGE_COUNT, assetHistoryPage.totalPages.toString())
            ResponseEntity(assetHistoryPage.content, headers, HttpStatus.OK)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, "$ASSET_HISTORY_FETCH_FAILED $TRY_AGAIN"),
                HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/perform-audit")
    fun performAudit(): ResponseEntity<Any?> {
        logger.info("perform Audit of all the Asset")
        return try {
            ResponseEntity(assetAuditService.auditAssets(), HttpStatus.OK)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, "$AUTOMATION_RULE_FAILED $TRY_AGAIN"),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PatchMapping("/{assetId}/manage-update-frozen/{frozenStatus}")
    fun manageUpdateFrozenFlag(
        @PathVariable assetId: String?,
        @PathVariable frozenStatus: Boolean?
    ): ResponseEntity<Any?> {
        logger.info("manageUpdateFrozenFlag: AssetId- $assetId frozenStatus- $frozenStatus")
        return try {
            if (!assetId.isNullOrBlank() && frozenStatus != null) {
                ResponseEntity(assetService.manageUpdateFrozenFlag(assetId, frozenStatus), HttpStatus.OK)
            } else {
                ResponseEntity(
                    ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, "Either AssetId or Frozen Status not provided"),
                    HttpStatus.NOT_FOUND
                )
            }
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, INTERNAL_ERROR), HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/asset-class-services-map")
    fun getAssetClassServices(
        @RequestParam paramMap: MutableMap<String, String>,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "100") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting active customer map for asset")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)

            /*if (isCustomerUser()) {
                paramMap["customerNbr"] = userService.getAuthenticCustomerNbr()!!
            }*/
            paramMap["isdeleted"] = "false"
            val assetClassServices = assetService.listAssetClassServices(paramMap, pageable)

            ResponseEntity(assetClassServices, HttpStatus.OK)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, "$CUSTOMER_MAP_FETCH_FAILED $TRY_AGAIN"),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/customer-asset-list")
    fun getCustomerAssetList(
        @RequestParam paramMap: MutableMap<String, String>,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int,
        @RequestParam(defaultValue = "serialNbr") sortBy: String,
        @RequestParam(defaultValue = "asc") sortOrder: String,
        httpSession: HttpSession
    ): ResponseEntity<Any?> {
        logger.info("Getting customer asset list")
        return try {
            val startTimeStamp = LocalDateTime.now()
            val loggedInUserDetails = getLoggedInUserDetails(httpSession)

            if(!isAdmin(loggedInUserDetails)) {
                val mcns = if (loggedInUserDetails["mcns"] != null) {
                    val mcnsList = loggedInUserDetails["mcns"] as List<String>
                    mcnsList.joinToString(",")
                } else ""
                if(isNCRUser(loggedInUserDetails) && mcns != ""){
                    paramMap["mcns"] = mcns
                }else{
                    paramMap["mcns"] = mcns
                }
            }

            paramMap["sortBy"] = sortBy
            paramMap["sortOrder"] = sortOrder
            val headers = HttpHeaders()

            val pageable: Pageable =
                PageRequest.of(page, size, Sort.unsorted())
            val customerAssetPage = assetService.listCustomerAssets(paramMap, pageable)

            if (customerAssetPage.totalElements == 0L) {
                ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.RECORD_NOT_FOUND_ERROR, RECORD_NOT_FOUND
                    ), HttpStatus.NOT_FOUND
                )
            } else {
                headers.add(HEADER_PAGINATION_TOTAL_COUNT, customerAssetPage.totalElements.toString())
                headers.add(HEADER_PAGINATION_PAGE_COUNT, customerAssetPage.totalPages.toString())

                val totalTimeTaken = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
                logger.info("Total time taken $totalTimeTaken)")

                ResponseEntity(customerAssetPage.content, headers, HttpStatus.OK)
            }

        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, "$ASSET_FETCH_FAILED $TRY_AGAIN"),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/export")
    fun exportCustomerAssetList(
        principal: Principal,
        @RequestParam paramMap: MutableMap<String, String>,
        httpSession: HttpSession
    ): ResponseEntity<Any?> {
        logger.info("exporting customer asset list to csv")
        return try {
            val loggedInUserDetails = getLoggedInUserDetails(httpSession)

            if(!isAdmin(loggedInUserDetails)) {
                val mcns = if (loggedInUserDetails["mcns"] != null) {
                    val mcnsList = loggedInUserDetails["mcns"] as List<String>
                    mcnsList.joinToString(",")
                } else ""
                if(isNCRUser(loggedInUserDetails) && mcns != ""){
                    paramMap["mcns"] = mcns
                }else{
                    paramMap["mcns"] = mcns
                }
            }

            val pathSep = File.separator
            val importType = FileType.customer_asset_list_export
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
            asyncAssetService.startAssetListExport(saveFile.id.toString(), paramMap)

            return ResponseEntity(
                ImportExecutionResponse(
                    status = saveFile.progressStatus!!,
                    logId = saveFile.id,
                    description = "Under-Process"
                ), HttpStatus.OK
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

    @GetMapping("/export/{fileId}")
    fun getCustomerAssetExportStatusById(@PathVariable fileId: String): ResponseEntity<Any?> {
        logger.info("Get the upload log detail for fileId: $fileId")
        return try {
            val fileUploadLog = fileUploadLogService.getById(fileId)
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

    @GetMapping("/export/download/{fileId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun downloadIngestedSourceFile(@PathVariable fileId: String): ResponseEntity<Any?> {
        logger.info("Downloading Ingested Source File for fileId: $fileId")
        return try {
            val fileUploadLog = fileUploadLogService.getById(fileId)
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

    private fun validateFileLocation(filePath: String){
        val baseDir = File(downloadDir).canonicalFile
        if (!filePath.startsWith(baseDir.path)) {
            throw SecurityException("Invalid file path access attempt: $filePath")
        }
    }

    private fun getLoggedInUserDetails(httpSession: HttpSession): Map<String, Any?> {
        val sessionData = httpSession.getAttribute("loggedInUserDetails")

        val userDetailsMap = if(sessionData !=null){
            sessionData as MutableMap<String, Any?>
        }else{
            val userInfoMap = userInfoService.userInfo(SecurityContextHolder.getContext().authentication as JwtAuthenticationToken)
            httpSession.setAttribute("loggedInUserDetails", userInfoMap)
            userInfoMap
        }
        return userDetailsMap
    }

    private fun isAdmin(userDetails: Map<String, Any?>): Boolean {
        return (userDetails["roles"] as List<String>).contains("ncr-admin")
    }

    private fun isNCRUser(userDetails: Map<String, Any?>): Boolean {
        return (userDetails["roles"] as List<String>).contains("ncr-user")
    }

    @GetMapping("/servicetag/validate")
    fun validateServiceTag(
        @RequestParam assetId: String,
        @RequestParam updatedServiceTag: String,
        httpSession: HttpSession
    ): ResponseEntity<Any?> {
        logger.info("Validating service tag update request")
        return try {
            val loggedInUserDetails = getLoggedInUserDetails(httpSession)
            var customerNbr: String? = if(loggedInUserDetails["mcn"] != null) loggedInUserDetails["mcn"] as String else ""
            val roles = loggedInUserDetails["roles"] as List<String>
            if(customerNbr == "" && roles.contains("ncr-admin") || loggedInUserDetails["emailId"] == defaultNCRCustomerId) {
                customerNbr = assetService.findCustomerNumberForAsset(assetId)
            }
            val response = assetService.validateServiceTagUpdateRequest(assetId, customerNbr, updatedServiceTag)
            ResponseEntity(response, HttpStatus.OK)
        } catch (re: RecordValidationFailedException){
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR,
                    re.message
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

    @PostMapping("/servicetag/update")
    fun updateServiceTagRequest(
        @RequestBody serviceTagUpdateRequest: ServiceTagUpdateRequestDto,
        httpSession: HttpSession
    ): ResponseEntity<Any?> {
        logger.info("Updating service tag for assetId: ${serviceTagUpdateRequest.assetId}")
        return try {
            val loggedInUserDetails = getLoggedInUserDetails(httpSession)
            var customerNbr: String? = if(loggedInUserDetails["mcn"] != null) loggedInUserDetails["mcn"] as String else ""
            val roles = loggedInUserDetails["roles"] as List<String>
            if(customerNbr == "" && roles.contains("ncr-admin") || loggedInUserDetails["emailId"] == defaultNCRCustomerId) {
                customerNbr = assetService.findCustomerNumberForAsset(serviceTagUpdateRequest.assetId)
            }
            val updated = assetService.updateServiceTag(
                serviceTagUpdateRequest.assetId,
                serviceTagUpdateRequest.newServiceTagValue,
                serviceTagUpdateRequest.note,
                loggedInUserDetails["name"] as String,
                customerNbr
            )
            ResponseEntity(updated, HttpStatus.OK)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/servicetag/control-panel")
    fun getServiceTagUpdatesForControlPanel(
        @RequestParam paramMap: MutableMap<String, String>,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int,
        @RequestParam(defaultValue = "updateRequestTimestamp") sortBy: String,
        @RequestParam(defaultValue = "asc") sortOrder: String
    ): ResponseEntity<Any?> {
        logger.info("Getting service tag updates list for control panel")
        return try {
            paramMap["sortOrder"] = sortOrder
            paramMap["sortBy"] = sortBy
            paramMap["sortOrder"] = sortOrder

            val headers = HttpHeaders()
            val pageable: Pageable =
                PageRequest.of(page, size, Sort.unsorted())
            val serviceTagUpdatesPage = assetService.listServiceTagUpdates(paramMap, pageable)

            headers.add(HEADER_PAGINATION_TOTAL_COUNT, serviceTagUpdatesPage.totalElements.toString())
            headers.add(HEADER_PAGINATION_PAGE_COUNT, serviceTagUpdatesPage.totalPages.toString())

            val responseDtoList = serviceTagUpdatesPage.content.map { it.toServiceTagUpdateDto()}

            ResponseEntity(responseDtoList, headers, HttpStatus.OK)

        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, "$ASSET_FETCH_FAILED $TRY_AGAIN"),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/servicetag/control-panel/export")
    fun exportServiceTagUpdatesForControlPanel(
        @RequestParam paramMap: MutableMap<String, String>,
        @RequestParam(defaultValue = "updateRequestTimestamp") sortBy: String,
        @RequestParam(defaultValue = "asc") sortOrder: String,
        response: HttpServletResponse
    ): ResponseEntity<Any?> {
        logger.info("exporting service tag updates list to csv")
        return try {
            response.contentType = "text/csv"
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=ServiceTagUpdates.csv")
            BufferedWriter(OutputStreamWriter(response.outputStream)).use { writer ->
                assetService.exportServiceTagUpdatesList(paramMap, writer)
                writer.flush()
            }

            ResponseEntity.ok().build()

        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/siteName/validate")
    fun validateSiteNameRequest(
        @RequestParam assetId: String,
        @RequestParam updatedSiteName: String
    ): ResponseEntity<Any?> {
        logger.info("Validating siteName update request")
        return try {
            val response = assetService.validateSiteNameUpdateRequest(assetId, updatedSiteName)
            ResponseEntity(response, HttpStatus.OK)
        } catch (re: RecordValidationFailedException){
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR,
                    re.message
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


    @PostMapping("/siteName/update")
    fun updateSiteNameRequest(
        @RequestBody siteNameUpdateRequest: SiteNameUpdateRequestDto,
        httpSession: HttpSession
    ): ResponseEntity<Any?> {
        logger.info("Updating siteName for assetId: ${siteNameUpdateRequest.assetId}")
        return try {
            val loggedInUserDetails = getLoggedInUserDetails(httpSession)
            val updated = assetService.updateSiteName(
                siteNameUpdateRequest,
                loggedInUserDetails["name"] as String
            )
            ResponseEntity(updated, HttpStatus.OK)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/siteName/control-panel")
    fun getSiteNameUpdatesForControlPanel(
        @RequestParam paramMap: MutableMap<String, String>,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int,
        @RequestParam(defaultValue = "updateRequestTimestamp") sortBy: String,
        @RequestParam(defaultValue = "asc") sortOrder: String
    ): ResponseEntity<Any?> {
        logger.info("Getting site name updates list for control panel")
        return try {
            paramMap["sortOrder"] = sortOrder
            paramMap["sortBy"] = sortBy
            paramMap["sortOrder"] = sortOrder

            val headers = HttpHeaders()
            val pageable: Pageable =
                PageRequest.of(page, size, Sort.unsorted())
            val siteNameUpdatesPage = assetService.listSiteNameUpdates(paramMap, pageable)

            headers.add(HEADER_PAGINATION_TOTAL_COUNT, siteNameUpdatesPage.totalElements.toString())
            headers.add(HEADER_PAGINATION_PAGE_COUNT, siteNameUpdatesPage.totalPages.toString())

            val responseDtoList = siteNameUpdatesPage.content.map { it.toSiteNameUpdatesDto()}

            ResponseEntity(responseDtoList, headers, HttpStatus.OK)


        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, "$ASSET_FETCH_FAILED $TRY_AGAIN"),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/siteName/control-panel/export")
    fun exportSiteNameUpdatesForControlPanel(
        @RequestParam paramMap: MutableMap<String, String>,
        @RequestParam(defaultValue = "updateRequestTimestamp") sortBy: String,
        @RequestParam(defaultValue = "asc") sortOrder: String,
        response: HttpServletResponse
    ): ResponseEntity<Any?> {
        logger.info("exporting site name updates list to csv")
        return try {
            response.contentType = "text/csv"
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=SiteNameUpdates.csv")
            BufferedWriter(OutputStreamWriter(response.outputStream)).use { writer ->
                assetService.exportSiteNameUpdatesList(paramMap, writer)
                writer.flush()
            }
            ResponseEntity.ok().build()
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/control-panel/status-counts")
    fun findStatusCountsForControlPanel(
        @RequestParam updateType: String
    ): ResponseEntity<Any?> {
        logger.info("Getting status count values for $updateType")
        return try {
            val response = assetService.findStatusCountsForControlPanel(updateType)
            ResponseEntity(response, HttpStatus.OK)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
                ), HttpStatus.BAD_REQUEST
            )
        }
    }}