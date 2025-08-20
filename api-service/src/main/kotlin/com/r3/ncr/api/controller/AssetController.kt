package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.enums.CustomerIDToMCNMap
import com.r3.ncr.api.exception.ExceptionMessages.Companion.ASSET_FETCH_FAILED
import com.r3.ncr.api.exception.ExceptionMessages.Companion.ASSET_HISTORY_FETCH_FAILED
import com.r3.ncr.api.exception.ExceptionMessages.Companion.AUTOMATION_RULE_FAILED
import com.r3.ncr.api.exception.ExceptionMessages.Companion.CUSTOMER_MAP_FETCH_FAILED
import com.r3.ncr.api.exception.ExceptionMessages.Companion.INTERNAL_ERROR
import com.r3.ncr.api.exception.ExceptionMessages.Companion.RECORD_NOT_FOUND
import com.r3.ncr.api.exception.ExceptionMessages.Companion.TRY_AGAIN
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.HEADER_PAGINATION_PAGE_COUNT
import com.r3.ncr.api.extensions.HEADER_PAGINATION_TOTAL_COUNT
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.model.ServiceTagUpdates
import com.r3.ncr.api.model.SiteNameUpdates
import com.r3.ncr.api.model.enum.SortOrder
import com.r3.ncr.api.service.AssetAuditService
import com.r3.ncr.api.service.AssetService
import com.r3.ncr.api.service.ContractService
import com.r3.ncr.api.service.UserInfoService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.core.io.ByteArrayResource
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

@RestController
@RequestMapping("/assets")
class AssetController(
    private val assetService: AssetService,
    private val contractService: ContractService,
    private val assetAuditService: AssetAuditService,
    //private var userService: KeycloakManagementService,
    private var userInfoService: UserInfoService
) {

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
        @RequestParam(defaultValue = "asc") sortOrder: String
    ): ResponseEntity<Any?> {
        logger.info("Getting customer asset list")
        return try {
            val loggedInUserDetails = getLoggedInUserDetails()
            paramMap["customerNbr"] =
                if (loggedInUserDetails["mcn"] != null) loggedInUserDetails["mcn"] as String else ""
            paramMap["sortBy"] = sortBy
            paramMap["sortOrder"] = sortOrder
            val roles = loggedInUserDetails["roles"] as List<*>
            val isAdmin = roles.contains("ncr-admin") || loggedInUserDetails["emailId"] == defaultNCRCustomerId
            val headers = HttpHeaders()

            val pageable: Pageable =
                PageRequest.of(page, size, Sort.unsorted())
            val customerAssetPage = assetService.listCustomerAssets(paramMap, pageable, isAdmin, loggedInUserDetails["name"] as String)

            if (customerAssetPage.totalElements == 0L) {
                ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.RECORD_NOT_FOUND_ERROR, RECORD_NOT_FOUND
                    ), HttpStatus.NOT_FOUND
                )
            } else {

                val serviceTagUpdates = assetService.findServiceTagUpdatesForAssets(
                    customerAssetPage.content.mapNotNull { it.id },
                    ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync
                )
                val siteNameUpdates = assetService.findSiteNameUpdatesForAssets(
                    customerAssetPage.content.mapNotNull { it.id },
                    SiteNameUpdates.SiteNameUpdateStatus.PendingSync.name
                )

                headers.add(HEADER_PAGINATION_TOTAL_COUNT, customerAssetPage.totalElements.toString())
                headers.add(HEADER_PAGINATION_PAGE_COUNT, customerAssetPage.totalPages.toString())

                ResponseEntity(customerAssetPage.content.map {
                    it.toCustomerAssetDto(
                        serviceTagUpdates,
                        siteNameUpdates
                    )
                }, headers, HttpStatus.OK)
            }

        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, "$ASSET_FETCH_FAILED $TRY_AGAIN"),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    private fun getSortObjectForCustomerAssetList(sortBy: String, sortOrder: String): Sort {
        val siteTableColumns = arrayOf("address", "city", "state", "siteName", "ncrSiteId")
        val customerTableColumns = arrayOf("customerNbr")
        val sortByCol = if (siteTableColumns.contains(sortBy)) {
            if (sortBy == "address")  "site.addressLine1"
            else if(sortBy == "siteName") "site.name"
            else "site.$sortBy"
        } else if (customerTableColumns.contains(sortBy))
            "customer.$sortBy"
        else
            sortBy
        return if (sortOrder == SortOrder.ASCENDING.value) {
            Sort.by(sortByCol).ascending()
        } else {
            Sort.by(sortByCol).descending()
        }
    }

    @GetMapping("/export")
    fun exportCustomerAssetList(
        @RequestParam paramMap: MutableMap<String, String>,
        @RequestParam(defaultValue = "serialNbr") sortBy: String,
        @RequestParam(defaultValue = "asc") sortOrder: String
    ): ResponseEntity<Any?> {
        logger.info("exporting customer asset list to csv")
        return try {
            val loggedInUserDetails = getLoggedInUserDetails()
            paramMap["customerNbr"] = if(loggedInUserDetails["mcn"] != null) loggedInUserDetails["mcn"] as String else ""
            paramMap["sortBy"] = sortBy
            paramMap["sortOrder"] = sortOrder
            val roles = loggedInUserDetails["roles"] as List<*>
            val isAdmin = roles.contains("ncr-admin") || loggedInUserDetails["emailId"] == defaultNCRCustomerId
            val cMapExport =
                    assetService.exportCustomerAssets(paramMap, getSortObjectForCustomerAssetList(sortBy, sortOrder), isAdmin, loggedInUserDetails["name"] as String)
                val resource = ByteArrayResource(cMapExport.toByteArray())
                ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=CustomerAssetList.csv")
                    .contentType(MediaType.parseMediaType("application/csv"))
                    .body(resource)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    private fun getLoggedInUserDetails(): MutableMap<String, Any?> {
        var userLoginInfo =
            userInfoService.userInfo(SecurityContextHolder.getContext().authentication as JwtAuthenticationToken)
        val customerLoginId = userLoginInfo["emailId"]  as String
        userLoginInfo = userLoginInfo.toMutableMap()
        userLoginInfo.put("mcn", (CustomerIDToMCNMap.entries.firstOrNull { (it.emailId == customerLoginId) }?.mcn))
        return userLoginInfo
    }

    @GetMapping("/servicetag/validate")
    fun validateServiceTag(
        @RequestParam assetId: String,
        @RequestParam updatedServiceTag: String
    ): ResponseEntity<Any?> {
        logger.info("Validating service tag update request")
        return try {
            val loggedInUserDetails = getLoggedInUserDetails()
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
    fun updateServiceTagRequest(@RequestBody serviceTagUpdateRequest: ServiceTagUpdateRequestDto): ResponseEntity<Any?> {
        logger.info("Updating service tag for assetId: ${serviceTagUpdateRequest.assetId}")
        return try {
            val loggedInUserDetails = getLoggedInUserDetails()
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
        @RequestParam(defaultValue = "asc") sortOrder: String
    ): ResponseEntity<Any?> {
        logger.info("exporting service tag updates list to csv")
        return try {
            val cMapExport =
                assetService.exportServiceTagUpdatesList(paramMap, getSortObjectForServiceTagUpdates(sortBy, sortOrder))
            val resource = ByteArrayResource(cMapExport.toByteArray())
            ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=ServiceTagUpdates.csv")
                .contentType(MediaType.parseMediaType("application/csv"))
                .body(resource)

        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    private fun getSortObjectForServiceTagUpdates(sortBy: String, sortOrder: String): Sort {
            val assetTableColumns = arrayOf("productId", "serialNumber")
            val customerTableColumns = arrayOf("customerNbr", "customerName")
            val sortByCol = if (assetTableColumns.contains(sortBy)) {
                "asset.$sortBy"
            } else if (customerTableColumns.contains(sortBy))
                "customer.$sortBy"
            else
                sortBy
            return if (sortOrder == SortOrder.ASCENDING.value) {
                Sort.by(sortByCol).ascending()
            } else {
                Sort.by(sortByCol).descending()
            }
    }

    @GetMapping("/siteName/validate")
    fun validateSiteNameRequest(
        @RequestParam assetId: String,
        @RequestParam updatedSiteName: String
    ): ResponseEntity<Any?> {
        logger.info("Validating siteName update request")
        return try {
            val loggedInUserDetails = getLoggedInUserDetails()
            var customerNbr: String? = if(loggedInUserDetails["mcn"] != null) loggedInUserDetails["mcn"] as String else ""
            val roles = loggedInUserDetails["roles"] as List<String>
            if(customerNbr == "" && roles.contains("ncr-admin") || loggedInUserDetails["emailId"] == defaultNCRCustomerId) {
                customerNbr = assetService.findCustomerNumberForAsset(assetId)
            }
            val response = assetService.validateSiteNameUpdateRequest(assetId, customerNbr, updatedSiteName)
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
    fun updateSiteNameRequest(@RequestBody siteNameUpdateRequest: SiteNameUpdateRequestDto): ResponseEntity<Any?> {
        logger.info("Updating siteName for assetId: ${siteNameUpdateRequest.assetId}")
        return try {
            val loggedInUserDetails = getLoggedInUserDetails()
            var customerNbr: String? = if(loggedInUserDetails["mcn"] != null) loggedInUserDetails["mcn"] as String else ""
            val roles = loggedInUserDetails["roles"] as List<String>
            if(customerNbr == "" && roles.contains("ncr-admin") || loggedInUserDetails["emailId"] == defaultNCRCustomerId) {
                customerNbr = assetService.findCustomerNumberForAsset(siteNameUpdateRequest.assetId)
            }
            val loggedInUser = loggedInUserDetails["name"] as String
            val updated = assetService.updateSiteName(
                siteNameUpdateRequest,
                loggedInUser,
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
        @RequestParam(defaultValue = "asc") sortOrder: String
    ): ResponseEntity<Any?> {
        logger.info("exporting site name updates list to csv")
        return try {
            val cMapExport =
                assetService.exportSiteNameUpdatesList(paramMap, getSortObjectForSiteNameUpdates(sortBy, sortOrder))
            val resource = ByteArrayResource(cMapExport.toByteArray())
            ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=SiteNameUpdates.csv")
                .contentType(MediaType.parseMediaType("application/csv"))
                .body(resource)

        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    private fun getSortObjectForSiteNameUpdates(sortBy: String, sortOrder: String): Sort {
        val customerTableColumns = arrayOf("customerNbr", "customerName")
        val siteTableColumns = arrayOf("address", "city", "state", "ncrSiteId")
        val sortByCol = if (siteTableColumns.contains(sortBy)) {
            "site.$sortBy"
        } else if (customerTableColumns.contains(sortBy))
            "customer.$sortBy"
        else
            sortBy
        return if (sortOrder == SortOrder.ASCENDING.value) {
            Sort.by(sortByCol).ascending()
        } else {
            Sort.by(sortByCol).descending()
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