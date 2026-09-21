package com.r3.ncr.api.service

import com.r3.ncr.api.client.dto.AssetDataWrapper
import com.r3.ncr.api.client.dto.ScanInfo
import com.r3.ncr.api.client.dto.toAssetData
import com.r3.ncr.api.client.dto.toAssetHistoryDto
import com.r3.ncr.api.client.dto.toContractDto
import com.r3.ncr.api.dto.*
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.isNullOrEmpty
import com.r3.ncr.api.extensions.validate
import com.r3.ncr.api.model.*
import com.r3.ncr.api.model.enum.AccountSiteStatus
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import com.r3.ncr.api.model.enum.ManualUpdateStatus
import com.r3.ncr.api.utils.CSVBuilder
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.asset.AssetIssueUpdateFlow
import com.r3.ncr.cordapp.flows.asset.AssetMoveFlow
import com.r3.ncr.cordapp.flows.query.AssetQueryFlows
import com.r3.ncr.cordapp.flows.query.ContractQueryFlows
import com.r3.ncr.cordapp.flows.toBooleanVal
import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.states.contract.ContractState
import com.r3.ncr.cordapp.util.Parties
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import jakarta.persistence.Tuple
import jakarta.transaction.Transactional
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.messaging.FlowHandle
import net.corda.core.node.services.Vault
import net.corda.core.node.services.vault.PageSpecification
import net.corda.core.utilities.getOrThrow
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.*
import java.io.BufferedWriter
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.*

interface AssetService {

    fun getAssetById(assetId: String): AssetDto

    fun getAssetByFromLedger(itemInstance: String): AssetState

    fun listAsset(paramMap: Map<String, String>, pageable: Pageable): Page<Asset>

    fun onLedgerAssetCreateUpdate(assetMap: Map<String, AssetDataWrapper>, isScanned: Boolean = false)

    fun onLedgerAssetUpdateForMove(assetsList: List<List<AssetData>>, assetMap: Map<String, Asset>)

    fun listHistoryByAssetIdAndFilter(
        assetId: String, filterMap: Map<String, String>, pageable: Pageable
    ): Page<AssetHistoryDto>

    fun manageUpdateFrozenFlag(assetId: String, frozenStatus: Boolean)

    fun listAssetClassServices(paramMap: MutableMap<String, String>, pageable: Pageable): List<AssetClassServiceMap>

    fun getConsolidatedServicesByAssetItemInstances(itemInstances: List<String>): List<String>

    fun refreshContractAssetAndServices(contractId: String, itemInstances: Set<String>, updatedBy: String)

    fun listCustomerAssets(paramMap: MutableMap<String, String>, pageable: Pageable): Page<CustomerAssetDto?>

    fun exportCustomerAssets(
        paramMap: MutableMap<String, String>,
        baseFileLocation: String?,
        fileIdentifier: String
    ): File

    fun validateServiceTagUpdateRequest(assetId: String, customerNbr: String?, updatedServiceTag: String): ServiceTagValidateResponseDto

    fun updateServiceTag(
        assetId: String, newServiceTagValue: String, note: String?, loggedInUser: String, roles: List<String>?, customerNbr: String?
    )

    fun findServiceTagUpdatesForAssets(assetIds: List<String>, status: ServiceTagUpdates.ServiceTagUpdateStatus): List<ServiceTagUpdates>

    fun findByCustomerNbr(customerNbr: String): List<Asset>

    fun listServiceTagUpdates(paramMap: MutableMap<String, String>, pageable: Pageable): Page<ServiceTagUpdates>

    fun exportServiceTagUpdatesList(paramMap: MutableMap<String, String>, writer: BufferedWriter)


    fun validateSiteNameUpdateRequest(assetId: String, updatedSiteName: String): SiteNameValidateResponseDto

    fun updateSiteName(siteNameUpdateRequestDto: SiteNameUpdateRequestDto, loggedInUser: String)

    fun findSiteNameUpdatesForSites(siteIds: List<String?>, status: String): List<SiteNameUpdates>

    fun listSiteNameUpdates(paramMap: MutableMap<String, String>, pageable: Pageable): Page<SiteNameUpdates>

    fun exportSiteNameUpdatesList(
        paramMap: MutableMap<String, String>,
        writer: BufferedWriter
    )

    fun findStatusCountsForControlPanel(updateType: String): Map<String, Long>

    fun findCustomerNumberForAsset(assetId: String): String?

    fun findAssetIdsForBlankServiceTagButNoUpdate(): List<String>
}

data class LocationUpdateData(
    val autoMoved: Boolean? = null,
    val newSite: Site,
    val modifiedBy: String,
    val scanTimeStamp: LocalDate,
    val scanLatitude: String,
    val scanLongitude: String,
    val locationVerificationStatus: AssetLocationVerificationStatus = AssetLocationVerificationStatus.UnVerified
)

open class AssetServiceImpl(
    private val assetRepository: AssetRepository,
    private val contractRepository: ContractRepository,
    private val entitlementRepository: EntitlementRepository,
    private val siteRepository: SiteRepository,
    private val assetClassServiceMapRepository: AssetClassServiceMapRepository,
    private val ncrRpcConnection: CordaRPCConnection,
    private val customerRpcConnection: CordaRPCConnection,
    private val suggestedEntitlementRepository: SuggestedEntitlementRepository,
    private val serviceTagUpdatesRepository: ServiceTagUpdatesRepository,
    private val siteNameUpdatesRepository: SiteNameUpdatesRepository,
    private val serviceTypeRepository: ServiceTypeRepository,
    private val assetScanDataRepository: AssetScanDataRepository,
    private val assetMoveChunkSize: Int
) : AssetService {
    @PersistenceContext
    private lateinit var entityManager: EntityManager

    companion object {
        val logger: Logger = LoggerFactory.getLogger(AssetServiceImpl::class.java)
    }

    // Requests in these statuses are closed; every other status counts as an open request.
    private val CLOSED_MANUAL_UPDATE_STATUSES_SQL =
        listOf(ManualUpdateStatus.Completed, ManualUpdateStatus.Canceled)
            .joinToString(",") { "'${it.name}'" }
    private fun getNodeRpcConnection(isCustomerInitiated: Boolean = false): CordaRPCConnection {
        return if (isCustomerInitiated) {
            customerRpcConnection
        } else {
            ncrRpcConnection
        }
    }

    override fun getAssetById(assetId: String): AssetDto {
        val asset = assetRepository.findById(assetId).orElseThrow {
            DataIntegrityViolationException("Asset doesn't exists for Asset Id: $assetId")
        }
            val activeServices = entitlementRepository.findServicesByAssetId(assetId)
            val suggestedServices = suggestedEntitlementRepository.findSuggestedServicesByAssetId(assetId)
                .filter { it.activeInView }
            val serviceTypes = serviceTypeRepository.findByServiceNbrs(
                activeServices.mapNotNull { it.serviceNbr }.toList() + suggestedServices.mapNotNull { it.serviceNbr }.toList()
            ).associateBy { it.serviceNbr }

            val contractId = suggestedServices.mapNotNull {
                it.contractId
            }
            val contractsById = contractRepository.findAllByContractIds(contractId)?.associateBy {
                it.id
            }?.toMutableMap()

            val combinedServices = mutableSetOf<CombinedServiceDto>()
            suggestedServices.map {
                val serviceType = serviceTypes[it.serviceNbr]
                combinedServices.add(
                    CombinedServiceDto(
                        serviceType = serviceType?.serviceType,
                        serviceDescription = serviceType?.serviceDescription,
                        serviceNbr = it.serviceNbr,
                        sublineNbr = it.subLineNbr,
                        contractModifier = contractsById?.get(it.contractId)?.contractModifier,
                        contractNbr = contractsById?.get(it.contractId)?.contractNbr,
                        serviceStatus = it.serviceStatus?.name,
                        recommendedAction = it.recommendedAction.name
                    )
                )
            }
            activeServices.map {
                val serviceType = serviceTypes[it.serviceNbr]

                combinedServices.add(
                    CombinedServiceDto(
                        serviceType = serviceType?.serviceType,
                        serviceDescription = serviceType?.serviceDescription,
                        serviceNbr = it.serviceNbr,
                        sublineNbr = it.subLineNbr,
                        contractModifier = it.contractId?.contractModifier,
                        contractNbr = it.contractId?.contractNbr,
                        serviceStatus = it.serviceStatus?.name,
                        recommendedAction = null
                    )
                )
            }

            val contracts = contractRepository.findContractForAsset(assetId)

            val assetDto = asset.toAssetDto()
            return assetDto.copy(
                allServices = combinedServices.toList(),
                contracts = contracts.map { it.toContractDto() }
            )
    }

    override fun getAssetByFromLedger(itemInstance: String): AssetState {
        val nodeRpcConnection = getNodeRpcConnection()
        val flow: FlowHandle<FlowResult<AssetState?>> = nodeRpcConnection.proxy.startFlowDynamic(
            AssetQueryFlows.GetAssetByItemInstance::class.java, itemInstance
        )

        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code && flowResult.result != null) {
            flowResult.result!!
        } else {
            throw DataIntegrityViolationException(
                "Reason: Code- " + flowResult.code + " Message- " + flowResult.msg, flowResult.e
            )
        }
    }

    override fun listAsset(paramMap: Map<String, String>, pageable: Pageable): Page<Asset> {
        val m_paramMap = paramMap.toMutableMap()
        m_paramMap["isactive"] = "true"
        return assetRepository.findAll(CriteriaSpecBuilderUtil.buildAssetSpecification(m_paramMap), pageable)
    }

    /**
     * Issue or Update Asset onLedger
     *
     * @param assetMap
     * @param isScanned
     */
    override fun onLedgerAssetCreateUpdate(assetMap: Map<String, AssetDataWrapper>, isScanned: Boolean) {
        logger.debug("Inside onLedgerAssetCreateUpdate()...isScanned=$isScanned")
        val startTimeStamp = LocalDateTime.now()

        val flow: FlowHandle<FlowResult<List<SingleAssetFlowResponse>>> =
            ncrRpcConnection.proxy.startFlowDynamic(
                AssetIssueUpdateFlow.Initiator::class.java,
                assetMap.values.map { wrapAssetData(it) }
            )

        val flowResult = flow.returnValue.get()
        logger.info("onLedgerAssetCreateUpdate Flow Completed")

        val assetResponseList = flowResult.result
        if (!assetResponseList.isNullOrEmpty()) {
            val updatedOffLedgerAssets =
                assetResponseList?.let { processFlowResponses(it, assetMap, isScanned, flowResult) }
            assetRepository.saveAll(updatedOffLedgerAssets)

            val executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
            logger.debug("onLedgerAssetCreateUpdate() successful, took $executionTime ms")
        } else {
            logger.error("Something went wrong: ${flowResult.msg}")
        }
    }

    override fun onLedgerAssetUpdateForMove(assetsList: List<List<AssetData>>, assetMap: Map<String, Asset>){
        logger.info("Inside onLedgerAssetUpdateForMove()")
        require(assetMoveChunkSize > 0) { "asset-move-chunk-size must be greater than 0" }
        val startTimeStamp = LocalDateTime.now()
        val flow: FlowHandle<FlowResult<List<SingleAssetMoveFlowResponse>>> =
            ncrRpcConnection.proxy.startFlowDynamic(
                AssetMoveFlow.Initiator::class.java,
                assetsList,
                assetMoveChunkSize
            )

        val flowResult = flow.returnValue.get()
        logger.info("onLedgerAssetUpdateForMove Flow Completed")

        val assetResponseList = flowResult.result
        if (!assetResponseList.isNullOrEmpty()) {
            val updatedOffLedgerAssets =
                assetResponseList?.let { processMoveFlowResponse(it, flowResult, assetMap) }
            assetRepository.saveAll(updatedOffLedgerAssets)

            val executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
            logger.debug("onLedgerAssetUpdateForMove() successful, took $executionTime ms")
        } else {
            logger.error("Something went wrong on onLedgerAssetUpdateForMove: ${flowResult.msg}")
        }
    }

    private fun wrapAssetData(assetDataWrapper: AssetDataWrapper): AssetData {
        return assetDataWrapper.asset.toAssetData(
            isServiceUpdate = assetDataWrapper.isServiceUpdate,
            isContractUpdate = assetDataWrapper.isContractUpdate,
            serviceTagUpdateReqId = assetDataWrapper.serviceTagUpdateRequestId,
            nullifySrRef = assetDataWrapper.nullifySrRef,
            nullifyServiceTagUpdateRequestId = assetDataWrapper.nullifyServiceTagUpdateRequestId
        )
    }

    private fun processMoveFlowResponse(
        assetResponseList: List<SingleAssetMoveFlowResponse>,
        flowResult: FlowResult<List<SingleAssetMoveFlowResponse>>,
        assetMap: Map<String, Asset>
    ): List<Asset>{
        val updatedOffLedgerAssets = mutableListOf<Asset>()
        assetResponseList.forEach { response ->

            when (response.status?.code) {
                StatusCode.SUCCESS.code -> {
                    logger.info("Move Flow successful for Asset ItemInstanceNbr: ${response.itemInstanceNbr}")
                    updatedOffLedgerAssets.add(prepareOffLedgerAssetForMove(response, assetMap[response.itemInstanceNbr]!!))
                }

                StatusCode.NOTHING_TO_UPDATE.code -> {
                    logger.info("Flow aborted No Update: ${flowResult.msg}")
                    updatedOffLedgerAssets.add(prepareOffLedgerAssetForMove(response, assetMap[response.itemInstanceNbr]!!))
                }

                else -> {
                    logger.error("Move Error Asset: ${flowResult.msg} ItemInstanceNbr: ${response.itemInstanceNbr}")
                }
            }
        }
        return updatedOffLedgerAssets
    }

    private fun processFlowResponses(
        assetResponseList: List<SingleAssetFlowResponse>,
        assetMap: Map<String, AssetDataWrapper>,
        isScanned: Boolean,
        flowResult: FlowResult<List<SingleAssetFlowResponse>>
    ): List<Asset> {
        val updatedOffLedgerAssets = mutableListOf<Asset>()

        assetResponseList.forEach { response ->
            val assetDataWrap = assetMap[response.itemInstanceNbr]
            val asset = assetDataWrap?.asset

            when (response.status?.code) {
                StatusCode.SUCCESS.code -> {
                    logger.debug("Flow successful for Asset ItemInstanceNbr: ${response.itemInstanceNbr}")
                    asset?.let { updatedOffLedgerAssets.add(prepareOffLedgerAsset(response, it, isScanned)) }
                }

                StatusCode.NOTHING_TO_UPDATE.code -> {
                    logger.debug("Flow aborted: ${flowResult.msg}")
                    asset?.let { updatedOffLedgerAssets.add(prepareOffLedgerAsset(response, it, isScanned)) }
                }

                else -> {
                    logger.error("Error for Asset: ${flowResult.msg} ItemInstanceNbr: ${response.itemInstanceNbr}")
                }
            }
        }
        return updatedOffLedgerAssets
    }

    private fun prepareOffLedgerAssetForMove(
        assetResponse: SingleAssetMoveFlowResponse, offLedgerAsset: Asset
    ): Asset {
        val asset = offLedgerAsset.copy(
            id = assetResponse.assetId.toString(),
            ledgerId = assetResponse.ledgerId!!.toString(),
            updatedAt = LocalDateTime.now(),
            scanProcessed = false,
            scanLatitude = assetResponse.scanLatitude,
            scanLongitude = assetResponse.scanLongitude,
            lastScannedTimeStamp = assetResponse.lastScannedTimeStamp,
        )
        return assetResponse.assetStatus?.let {
            asset.copy(
                status = assetResponse.assetStatus
            )
        } ?: asset
    }

    private fun prepareOffLedgerAsset(
        assetResponse: SingleAssetFlowResponse, offLedgerAsset: Asset, isScanned: Boolean
    ): Asset {
        val asset = offLedgerAsset.copy(
            id = assetResponse.assetId.toString(),
            ledgerId = assetResponse.ledgerId!!.toString(),
            updatedAt = LocalDateTime.now(),
            scanProcessed = !isScanned,
            isactive = offLedgerAsset.ibStatus != IBStatus.D,
            isdeleted = offLedgerAsset.ibStatus == IBStatus.D,
        )
        val tAsset = if (offLedgerAsset.locationVerificationStatus == AssetLocationVerificationStatus.Verified) {
            asset.copy(scanLatitude = null, scanLongitude = null)
        } else {
            asset
        }
        return assetResponse.assetStatus?.let {
            tAsset.copy(
                status = assetResponse.assetStatus
            )
        } ?: tAsset
    }

    override fun listHistoryByAssetIdAndFilter(
        assetId: String, filterMap: Map<String, String>, pageable: Pageable
    ): Page<AssetHistoryDto> {
        val asset = assetRepository.findById(assetId).orElseThrow {
            DataIntegrityViolationException("Asset doesn't exists for Asset Id: $assetId")
        }
        val flow: FlowHandle<FlowResult<Vault.Page<AssetState>>> = ncrRpcConnection.proxy.startFlowDynamic(
            AssetQueryFlows.ListActivityHistoryByAsset::class.java,
            asset.itemInstance,
            filterMap,
            PageSpecification(pageNumber = pageable.pageNumber + 1, pageSize = pageable.pageSize)
        )
        // Wait for the flow to complete
        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code) {
            val results = flowResult.result?.states?.map { assetState ->

                val siteDto = if(!assetState.state.data.suggestedSite.isNullOrBlank()){
                    siteRepository.findByNcrSiteId(assetState.state.data.suggestedSite!!)?.toSiteDto()
                }else if (!assetState.state.data.siteId.isNullOrBlank()) {
                    siteRepository.findByNcrSiteId(assetState.state.data.siteId!!)?.toSiteDto()
                } else null

                val prevSiteDto = if (!assetState.state.data.previousSiteNbr.isNullOrBlank()) {
                    siteRepository.findByNcrSiteId(assetState.state.data.previousSiteNbr!!)?.toSiteDto()
                } else null

                val srRefs = assetState.state.data.srRef?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }
                val scanInfos = if(!srRefs.isNullOrEmpty()){
                    assetScanDataRepository.findBySrRef(srRefs!!).map { scanData ->
                        ScanInfo(
                            srNumber = scanData.srNbr,
                            taskNumber = scanData.taskNbr,
                            scanLatitude = scanData.latitude.toString(),
                            scanLongitude = scanData.longitude.toString(),
                            lastScannedTimeStamp = scanData.endDate
                        )
                    }
                }else{null}
                assetState.state.data.toAssetHistoryDto(
                    assetState.ref.let { it.txhash.toString() + "-" + it.index }, siteDto, prevSiteDto, scanInfos
                )
            } ?: emptyList()
            PageImpl<AssetHistoryDto>(results, pageable, flowResult.result?.totalStatesAvailable ?: 0L)
        } else {
            throw DataIntegrityViolationException(
                "Reason: Code- " + flowResult.code + " Message- " + flowResult.msg, flowResult.e!!
            )
        }
    }

    override fun manageUpdateFrozenFlag(assetId: String, frozenStatus: Boolean) {
        assetRepository.updateFrozenStatus(assetId, frozenStatus)
    }

    override fun listAssetClassServices(
        paramMap: MutableMap<String, String>,
        pageable: Pageable
    ): List<AssetClassServiceMap> {
        val productId =
            if (paramMap["productId"].isNullOrEmpty()) {
                ""
            } else {
                val count = assetClassServiceMapRepository.countByCustomerNbrAndAssetClassAndProductIdAndIsdeletedFalse(
                    paramMap["customerNbr"]!!, paramMap["assetClass"]!!, paramMap["productId"]!!
                )
                if (count == 0) {
                    ""
                } else {
                    paramMap["productId"]
                }
            }
        paramMap["productId"] = productId!!;

        return assetClassServiceMapRepository.findByCustomerNbrAndAssetClassAndProductIdAndIsdeletedFalse(
            paramMap["customerNbr"]!!,
            paramMap["assetClass"]!!,
            paramMap["productId"]!!
        )
    }

    override fun getConsolidatedServicesByAssetItemInstances(itemInstances: List<String>): List<String> {
        val flow: FlowHandle<FlowResult<List<String>>> = ncrRpcConnection.proxy.startFlowDynamic(
            AssetQueryFlows.ConsolidateServiceByAssetItemInstances::class.java, itemInstances
        )
        // Wait for the flow to complete
        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code) {
            flowResult.result ?: emptyList()
        } else emptyList()
    }

    override fun refreshContractAssetAndServices(contractId: String, itemInstances: Set<String>, updatedBy: String) {
        val assets =
            assetRepository.findIdByItemInstancesNotInAndContract(itemInstances, contractId)
        if (!assets.isNullOrEmpty()) {
            val assetMap: MutableMap<String, AssetDataWrapper> = mutableMapOf()

            assets.forEach { asset ->
                assetMap[asset.itemInstance!!] = AssetDataWrapper(
                    asset = asset.copy(
                        autoUpdated = false,
                        updatedBy = updatedBy,
                        updatedAt = LocalDateTime.now()
                    ),
                    isServiceUpdate = true,
                    isContractUpdate = true
                )

                if (assetMap.size % 100 == 0) {
                    onLedgerAssetCreateUpdate(assetMap)
                    assetMap.clear()
                }
            }
            onLedgerAssetCreateUpdate(assetMap)
        }
    }

    override fun listCustomerAssets(
        paramMap: MutableMap<String, String>, pageable: Pageable
    ): Page<CustomerAssetDto?> {
        val filterColumns = prepareFilterColumnsListForCustomerAssetList()
        val whereParts = mutableListOf<String>()
        val paramBindings = mutableMapOf<String, Any?>()

        val whereClause = buildWhereClauseForCustomerAssetList(paramMap, whereParts, filterColumns, paramBindings)
        val baseSql = getBaseSqlForCustomerAssetList(whereClause)
        val outerWhereClause = buildOuterWhereClauseForCustomerAssetList(paramMap, paramBindings)

        val orderByClause = buildOrderByForCustomerAssetList(paramMap["sortBy"], paramMap["sortOrder"])
        val result = createNativeQueryForListAndCount(paramBindings, baseSql, outerWhereClause, orderByClause, pageable.pageNumber, pageable.pageSize)
        @Suppress("UNCHECKED_CAST")
        return convertSqlResultToDtoForCustomerAssetList(result["data"] as List<Tuple>, result["totalCount"] as Long, pageable.pageNumber, pageable.pageSize)
    }

    /**
     * Builds the WHERE clause applied on the derived table `sub`.
     * Only filters on columns computed in the inner SELECT (CASE expressions) belong here,
     * because a SELECT alias cannot be referenced in the WHERE of the same query level.
     * Condition order is fixed: entitlement first, then pending customer requested update.
     */
    private fun buildOuterWhereClauseForCustomerAssetList(
        paramMap: MutableMap<String, String>,
        paramBindings: MutableMap<String, Any?>
    ): String {
        val outerConditions = mutableListOf<String>()

        addFilterForEntitlementStatus(paramMap, outerConditions, paramBindings)
        addFilterForPendingCustomerRequestedUpdate(paramMap, outerConditions, paramBindings)

        return if (outerConditions.isNotEmpty()) "where ${outerConditions.joinToString(" AND ")}" else ""
    }

    /** Service Contracts column filter on computed sub.entitlement_status - logic unchanged. */
    private fun addFilterForEntitlementStatus(
        paramMap: MutableMap<String, String>,
        outerConditions: MutableList<String>,
        paramBindings: MutableMap<String, Any?>
    ) {
        paramMap["entitlement"]?.let {
            outerConditions += "sub.entitlement_status=:entitlement_status"
            paramBindings["entitlement_status"] = paramMap["entitlement"]
        }
    }

    /** Pending Customer Requested Update column filter on computed sub.pending_customer_requested_update. */
    private fun addFilterForPendingCustomerRequestedUpdate(
        paramMap: MutableMap<String, String>,
        outerConditions: MutableList<String>,
        paramBindings: MutableMap<String, Any?>
    ) {
        parsePendingCustomerRequestedUpdateFilter(paramMap["pendingCustomerRequestedUpdate"])?.let { pending ->
            outerConditions += "sub.pending_customer_requested_update = :pendingCustomerRequestedUpdate"
            paramBindings["pendingCustomerRequestedUpdate"] = pending
        }
    }


    /** true = has open request(s), false = blank, anything else = no filter applied. */
    private fun parsePendingCustomerRequestedUpdateFilter(raw: String?): Boolean? =
        when (raw?.trim()?.lowercase()) {
            "true", "yes", "pending" -> true
            "false", "no", "blank" -> false
            else -> null
        }

    private fun buildOrderByForCustomerAssetList(sortBy: String?, sortOrder: String?): String {
        val sortByColumns = mapOf(
            "serviceTag" to "sub.effective_tag",
            "siteName" to "sub.effective_name",
            "serialNbr" to "sub.serial_nbr",
            "productId" to "sub.product_id",
            "address" to "sub.address_line1",
            "addressLine2" to "sub.address_line2",
            "city" to "sub.city",
            "state" to "sub.state",
            "ncrSiteId" to "sub.ncr_site_id",
            "customerNbr" to "sub.customer_nbr"
        )

        val safeSortOrder = when (sortOrder?.uppercase()) {
            "ASC", "DESC" -> sortOrder.uppercase()
            else -> "ASC"
        }

        return when(sortBy) {
            "installedTs" -> {
                val caseExpr = "CASE WHEN sub.installed_ts IS NULL THEN 0 else 1 END"
                "$caseExpr $safeSortOrder, sub.installed_ts $safeSortOrder"
            }
            else -> {
                val col = sortByColumns[sortBy] ?: "sub.updated_at"
                "$col $safeSortOrder"
            }
        }
    }

    private fun getBaseSqlForCustomerAssetList(whereClause: String): String {
        val baseSql = """
            SELECT * FROM (
            SELECT DISTINCT a.id, a.site_id, s.address_line1, s.address_line2, s.city, s.state, s.ncr_site_id , s.name,
            snu.new_site_name , a.serial_nbr , a.product_id , a.installed_ts , a.service_tag , stu.new_service_tag , c.customer_nbr ,
            CASE
                WHEN entitlements_summary.has_proposed = 1 THEN 'Review Entitlements'
                WHEN entitlements_summary.has_active = 1 THEN 'Entitled'
                ELSE 'Not Entitled'
            END AS entitlement_status, a.updated_at,
            LOWER(COALESCE(snu.new_site_name, s.name)) AS effective_name,
            LOWER(COALESCE(stu.new_service_tag, a.service_tag)) AS effective_tag,
            CASE
                WHEN COALESCE(open_requests_summary.open_request_count, 0) > 0 THEN true
                ELSE false
            END AS pending_customer_requested_update
            FROM assets a
            JOIN sites s ON a.site_id = s.id
            JOIN customers c ON a.customer_id = c.id
            LEFT JOIN site_name_updates snu
                ON snu.site_id = s.id AND snu.status = 'PendingSync'
            LEFT JOIN service_tag_updates stu
                ON stu.asset_id = a.id AND stu.status = 'PendingSync'
            LEFT JOIN (
                SELECT
                    asset_id,
                    MAX(CASE WHEN service_status = 'ACTIVE' THEN 1 ELSE 0 END) AS has_active,
                    MAX(CASE WHEN service_status = 'PROPOSED' THEN 1 ELSE 0 END) AS has_proposed
                FROM (
                    SELECT asset_id, service_status
                    FROM services
                    WHERE service_nbr NOT IN ('9999-SERV-0001', 'IB-ONLY')
                    union ALL
                    SELECT asset_id, service_status
                    FROM suggested_entitlements
                    WHERE service_status = 'PROPOSED'
                      AND recommended_action = 'ADD'
                      AND is_active = true
                      AND active_in_view = true
                      AND service_nbr NOT IN ('9999-SERV-0001', 'IB-ONLY')
                      )all_entitlements
                GROUP BY asset_id
            ) entitlements_summary
            ON entitlements_summary.asset_id = a.id
            LEFT JOIN (
                SELECT asset_id, COUNT(*) AS open_request_count
                FROM manual_update_requests
                WHERE status NOT IN ($CLOSED_MANUAL_UPDATE_STATUSES_SQL)
                  AND asset_id IS NOT NULL
                GROUP BY asset_id
            ) open_requests_summary
            ON open_requests_summary.asset_id = a.id
            $whereClause
            ) AS sub
        """.trimIndent()
        return baseSql
    }

    private fun prepareFilterColumnsListForCustomerAssetList(): Map<String, Pair<String, String>> {
        return mapOf(
            "serialNbr" to Pair("a.serial_nbr", "LIKE"),
            "productId" to Pair("a.product_id", "LIKE"),
            "siteId" to Pair("s.id", "LIKE"),
            "city" to Pair("s.city", "LIKE"),
            "state" to Pair("s.state", "LIKE"),
            "address" to Pair("s.address_line1", "LIKE"),
            "addressLine2" to Pair("s.address_line2", "LIKE"),
            "ncrSiteId" to Pair("s.ncr_site_id", "LIKE"),
            "customerId" to Pair("c.id", "LIKE"),
            "customerNbr" to Pair("c.customer_nbr", "LIKE"),
            "mcns" to Pair("c.customer_nbr", "IN")
        )
    }

    private fun buildWhereClauseForCustomerAssetList(paramMap: MutableMap<String, String>, whereParts: MutableList<String>,filterColumns: Map<String, Pair<String, String>>, paramBindings: MutableMap<String, Any?> ): String {
        whereParts += "a.ib_status <> 'D'"

        paramMap["siteName"]?.let {
            whereParts += "(coalesce(:siteName, '') = '' OR \n" +
                    "                     LOWER(snu.new_site_name) LIKE :siteName1 OR \n" +
                    "                     (LOWER(s.name) LIKE :siteName2 AND snu.id IS NULL))"
            paramBindings["siteName"] = paramMap["siteName"]?.lowercase() ?: ""
            paramBindings["siteName1"] = "%${paramMap["siteName"]?.lowercase() ?: ""}%"
            paramBindings["siteName2"] = "%${paramMap["siteName"]?.lowercase() ?: ""}%"
        }

        paramMap["serviceTag"]?.let {
            whereParts += "(coalesce(:serviceTag, '') = '' OR \n" +
                    "                     LOWER(stu.new_service_tag) LIKE :serviceTag1 OR \n" +
                    "                     (LOWER(a.service_tag) LIKE :serviceTag2 AND stu.id IS NULL))"
            paramBindings["serviceTag"] = paramMap["serviceTag"]?.lowercase() ?: ""
            paramBindings["serviceTag1"] = "%${paramMap["serviceTag"]?.lowercase() ?: ""}%"
            paramBindings["serviceTag2"] = "%${paramMap["serviceTag"]?.lowercase() ?: ""}%"
        }

        paramMap["hasServiceTag"]?.toBooleanVal().let {
            if (it == false) {
                whereParts += "(LOWER(stu.new_service_tag) = LOWER('NULL') or ((a.service_tag IS NULL OR a.service_tag = '' OR a.service_tag = 'NULL') AND stu.id IS NULL))"
            }
        }

        paramMap["installedTs"]?.let {
            whereParts += "TO_CHAR(a.installed_ts, 'MM/DD/YYYY') LIKE :installedTs"
            paramBindings["installedTs"] = "%${paramMap["installedTs"]?.lowercase() ?: ""}%"
        }

        paramMap.forEach { (key, value) ->
            if(filterColumns.containsKey(key)) {
                val (column, operation) = filterColumns[key]!!
                when(operation) {
                    "IN" -> {
                        val values = value.split(",").joinToString(",") { "'$it'" }
                        whereParts += "$column in ($values)"
                    }
                    "=" -> {
                        whereParts += "$column = :$key"
                        paramBindings[key] = value
                    }
                    "LIKE" -> {
                        whereParts += "LOWER($column) LIKE LOWER(:$key)"
                        paramBindings[key] = "%$value%"
                    }
                    "BLANK" -> {
                        whereParts += "($column IS NULL OR $column = '')"
                    }
                }
            }
        }

        return if(whereParts.isNotEmpty()) "WHERE ${whereParts.joinToString(" AND ")}" else ""

    }

    private fun convertSqlResultToDtoForCustomerAssetList(result: List<Tuple>, totalCount: Long, pageNumber: Int, pageSize: Int): PageImpl<CustomerAssetDto?> {
        val serviceTagUpdates = findServiceTagUpdatesForAssets(
            result.mapNotNull { it.get("id", String::class.java) },
            ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync
        )
        val siteIds = buildSet {
            for (item in result) {
                item.get("id", String::class.java).let { add(item.get("site_id", String::class.java)) }
            }
        }.toList()
        val siteNameUpdates = findSiteNameUpdatesForSites(
            siteIds,
            SiteNameUpdates.SiteNameUpdateStatus.PendingSync.name
        )
        val dtos = result.map { row -> CustomerAssetDto.mapCustomerAssetRowToDto(row, serviceTagUpdates, siteNameUpdates) }
        return PageImpl(dtos, PageRequest.of(pageNumber, pageSize, Sort.unsorted()), totalCount)
    }

    @Transactional
    fun createNativeQueryForListAndCount(
        paramBindings: MutableMap<String, Any?>,
        baseSql: String,
        outerWhereClause: String,
        orderByClause: String,
        pageNumber: Int,
        pageSize: Int
    ): Map<String, Any> {
        val countQuerySql = "SELECT COUNT(*) FROM ($baseSql $outerWhereClause) AS count_subQuery"
        val countQuery = entityManager.createNativeQuery(countQuerySql)
        paramBindings.forEach { (key, value) -> countQuery.setParameter(key, value) }
        val totalCount = countQuery.singleResult as Long

        val fullSql = "$baseSql $outerWhereClause ORDER BY $orderByClause LIMIT :limit OFFSET :offset"

        paramBindings["limit"] = pageSize
        paramBindings["offset"] = pageNumber * pageSize

        logger.debug("Full SQL: $fullSql")
        val dataQuery = entityManager.createNativeQuery(fullSql, Tuple::class.java)
        paramBindings.forEach { (key, value) -> dataQuery.setParameter(key, value) }

        @Suppress("UNCHECKED_CAST")
        return mapOf("data" to dataQuery.resultList as List<Tuple>,
            "totalCount" to totalCount)
    }

    @Transactional
    override fun exportCustomerAssets(
        paramMap: MutableMap<String, String>,
        baseFileLocation: String?,
        fileIdentifier: String
    ): File {
        val startTimeStamp = LocalDateTime.now()
        val customerAssetFile = File(baseFileLocation, "CustomerAssetList-$fileIdentifier.csv")
        customerAssetFile.createNewFile()

        customerAssetFile.bufferedWriter().use { writer ->
            CSVBuilder.writeHeaders(customerAssetCSVColumns, writer)
            val batchSize = 1000
            var offset = 0
            do {
                val filterColumns = prepareFilterColumnsListForCustomerAssetList()
                val whereParts = mutableListOf<String>()
                val paramBindings = mutableMapOf<String, Any?>()

                val whereClause = buildWhereClauseForCustomerAssetList(paramMap, whereParts, filterColumns, paramBindings)
                val baseSql = getBaseSqlForCustomerAssetList(whereClause)
                val outerWhereClause = buildOuterWhereClauseForCustomerAssetList(paramMap, paramBindings)
                val orderByClause = buildOrderByForCustomerAssetList(paramMap["sortBy"], paramMap["sortOrder"])
                val result = createNativeQueryForListAndCount(paramBindings, baseSql, outerWhereClause, orderByClause, offset, batchSize)
                @Suppress("UNCHECKED_CAST")
                val assets = convertSqlResultToDtoForCustomerAssetList(result["data"] as List<Tuple>, result["totalCount"] as Long, offset, batchSize)
                CSVBuilder.writeData(assets.content.toList(), customerAssetCSVColumns, writer)
                offset ++
            } while (offset < assets.totalPages)
            writer.flush()
        }
        val totalTimeTaken = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
        logger.info("Total time taken $totalTimeTaken)")
        return customerAssetFile
    }

    override fun validateServiceTagUpdateRequest(
        assetId: String,
        customerNbr: String?,
        updatedServiceTag: String
    ): ServiceTagValidateResponseDto {
        val responseMessageList = mutableListOf<String>()
        val responseMessage = updatedServiceTag.validate(fieldName = "serviceTag", maxLen = 30).message
        if (responseMessage.isNotBlank()) {
            throw RecordValidationFailedException(responseMessage)
        } else {
            val alreadyExistingUpdateRequest = serviceTagUpdatesRepository.findByAssetIdAndStatus(
                assetId,
                ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync
            )
            if (alreadyExistingUpdateRequest != null) {
                responseMessageList.add(
                    "${alreadyExistingUpdateRequest.updateRequestedBy} has already requested a change on ${
                        alreadyExistingUpdateRequest.updateRequestTimestamp.format(
                            DateTimeFormatter.ofPattern("dd/MM/yyyy-hh:mm:ss")
                        )
                    }, please confirm if you want to override the changes?"
                )
            }
            if (updatedServiceTag.trim().uppercase() != "NULL" && updatedServiceTag.trim() != "") {
                val existingRecordsWithSameValue =
                    assetRepository.findExistingAssetsWithServiceTagWithNoUpdateForCustomer(
                        updatedServiceTag,
                        customerNbr
                    )

                val serialNumbers = mutableListOf<String>()
                if (existingRecordsWithSameValue.isNotEmpty())
                    serialNumbers.addAll(existingRecordsWithSameValue.map { it.serialNbr.toString() })

                val existingUpdateRequestsWithSameValue =
                    serviceTagUpdatesRepository.findExistingUpdateRequestsForCustomer(
                        updatedServiceTag, customerNbr,
                        ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync.name
                    )
                if (existingUpdateRequestsWithSameValue.isNotEmpty())
                    serialNumbers.addAll(existingUpdateRequestsWithSameValue.map { it.asset?.serialNbr.toString() })

                if (serialNumbers.isNotEmpty())
                    responseMessageList.add(
                        "Service Tag already in use by ${
                            serialNumbers.toSet().joinToString(",") { it }
                        }"
                    )
            }
            if (responseMessageList.isEmpty()) {
                logger.debug("Updated value $updatedServiceTag does not exist in the system")
                responseMessageList.add("Service Tag value validated successfully")
            }
            return ServiceTagValidateResponseDto(responseMessageList)
        }
    }

    override fun updateServiceTag(
        assetId: String,
        newServiceTagValue: String,
        note: String?,
        loggedInUser: String,
        roles: List<String>?,
        customerNbr: String?
    ) {
        if(roles != null && (roles.contains("ncr-admin") || roles.contains("ncr-user"))){
            if(note.isNullOrBlank()){
                throw DataIntegrityViolationException("Note is Mandatory")
            }
        }
        val asset = assetRepository.findById(assetId).get()
        val newServiceTagUpdate = ServiceTagUpdates(
            id = UUID.randomUUID().toString(),
            asset = asset,
            oldServiceTag = asset.serviceTag ?: "NULL",
            newServiceTag = if (newServiceTagValue.trim() == "" || newServiceTagValue.trim().uppercase() == "NULL") "NULL" else newServiceTagValue,
            updateRequestTimestamp = LocalDateTime.now(),
            updateCompleteTimestamp = null,
            status = ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync,
            updateRequestedBy = loggedInUser,
            updateCompletedBy = null,
            note = note,
            overwrittenBy = null
        )
        val existingServiceTagUpdates = serviceTagUpdatesRepository.findByAssetIdAndStatus(
            assetId,
            ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync
        )
        if (existingServiceTagUpdates != null) {
            existingServiceTagUpdates.status = ServiceTagUpdates.ServiceTagUpdateStatus.Overwritten
            existingServiceTagUpdates.updateCompletedBy = loggedInUser
            existingServiceTagUpdates.updateCompleteTimestamp = LocalDateTime.now()
            existingServiceTagUpdates.overwrittenBy = newServiceTagUpdate.id
            newServiceTagUpdate.oldServiceTag = existingServiceTagUpdates.newServiceTag
            serviceTagUpdatesRepository.save(existingServiceTagUpdates)
        }
        if (newServiceTagValue.trim().uppercase() != "NULL" && newServiceTagValue.trim() != "") {
            val existingRecordsWithSameValue =
                assetRepository.findExistingAssetsWithServiceTagWithNoUpdateForCustomer(newServiceTagValue, customerNbr)
            if (existingRecordsWithSameValue.isNotEmpty()) {
                val serviceTagListForExistingAssets = mutableListOf<ServiceTagUpdates>()
                for (existingRecord in existingRecordsWithSameValue) {
                    val serviceTagForExistingAsset = ServiceTagUpdates(
                        id = UUID.randomUUID().toString(),
                        asset = existingRecord,
                        oldServiceTag = existingRecord.serviceTag ?: "NULL",
                        newServiceTag = "NULL",
                        updateRequestTimestamp = LocalDateTime.now(),
                        updateCompleteTimestamp = null,
                        status = ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync,
                        updateRequestedBy = loggedInUser,
                        updateCompletedBy = null,
                        note = note,
                        overwrittenBy = null
                    )
                    serviceTagListForExistingAssets.add(serviceTagForExistingAsset)
                }
                serviceTagUpdatesRepository.saveAll(serviceTagListForExistingAssets)
            }
            val existingUpdateRequestsWithSameValue = serviceTagUpdatesRepository.findExistingUpdateRequestsForCustomer(
                newServiceTagValue, customerNbr,
                ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync.name
            )
            if (existingUpdateRequestsWithSameValue.isNotEmpty()) {
                for (existingRecord in existingUpdateRequestsWithSameValue) {
                    existingRecord.status = ServiceTagUpdates.ServiceTagUpdateStatus.Overwritten
                    existingRecord.updateCompletedBy = loggedInUser
                    existingRecord.updateCompleteTimestamp = LocalDateTime.now()
                    existingRecord.overwrittenBy = newServiceTagUpdate.id
                    serviceTagUpdatesRepository.save(existingRecord)

                    val serviceTagForExistingUpdateRequest = ServiceTagUpdates(
                        id = UUID.randomUUID().toString(),
                        asset = existingRecord.asset,
                        oldServiceTag = existingRecord.newServiceTag,
                        newServiceTag = "NULL",
                        updateRequestTimestamp = LocalDateTime.now(),
                        updateCompleteTimestamp = null,
                        status = ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync,
                        updateRequestedBy = loggedInUser,
                        updateCompletedBy = null,
                        note = note,
                        overwrittenBy = null
                    )

                    serviceTagUpdatesRepository.save(serviceTagForExistingUpdateRequest)
                }
            }
        }
        //save new request entry
        serviceTagUpdatesRepository.save(newServiceTagUpdate)
    }

    override fun findServiceTagUpdatesForAssets(
        assetIds: List<String>,
        status: ServiceTagUpdates.ServiceTagUpdateStatus
    ): List<ServiceTagUpdates> {
        return serviceTagUpdatesRepository.findByAssetIdInAndStatus(assetIds, status)
    }

    override fun findByCustomerNbr(customerNbr: String): List<Asset> {
        return assetRepository.findByCustomerId(customerNbr)
    }

    override fun listServiceTagUpdates(
        paramMap: MutableMap<String, String>,
        pageable: Pageable
    ): Page<ServiceTagUpdates> {
        return serviceTagUpdatesRepository.findAll(CriteriaSpecBuilderUtil.buildServiceTagUpdatesSpecification(paramMap), pageable)
    }

    @Transactional
    override fun exportServiceTagUpdatesList(
        paramMap: MutableMap<String, String>,
        writer: BufferedWriter
    ) {
        val mapList =
            serviceTagUpdatesRepository.findAll(CriteriaSpecBuilderUtil.buildServiceTagUpdatesSpecification(paramMap))

        CSVBuilder.writeHeaders(serviceTagUpdateCSVColumns, writer)

        CSVBuilder.writeData(
            mapList.map { it.toServiceTagUpdateDto() },
            serviceTagUpdateCSVColumns,
            writer
        )
    }

    override fun validateSiteNameUpdateRequest(assetId: String, updatedSiteName: String): SiteNameValidateResponseDto {
        val responseMessageList = mutableListOf<String>()
        val responseMessage = updatedSiteName.validate(fieldName = "siteName", mandatory = true, minLen = 1, maxLen = 170).message
        if (responseMessage.isNotBlank())
            throw RecordValidationFailedException(responseMessage)
        else {
            val asset = assetRepository.findById(assetId).orElseThrow {
                DataIntegrityViolationException("Asset doesn't exists for Asset Id: $assetId")
            }

            if(asset.site?.accountSiteStatusCode == AccountSiteStatus.I) {
                logger.debug("AccountSiteStatus Inactive for siteId: ${asset.site.id}")
                throw RecordValidationFailedException("Unable to update this value as this site is inactive")
            }

            val alreadyExistingUpdateRequest = siteNameUpdatesRepository.findBySiteIdAndStatus(
                asset.site?.id,
                SiteNameUpdates.SiteNameUpdateStatus.PendingSync
            )
            if (alreadyExistingUpdateRequest != null) {
                responseMessageList.add("${alreadyExistingUpdateRequest.updateRequestedBy} has already requested a change on ${alreadyExistingUpdateRequest.updateRequestTimestamp.format(DateTimeFormatter.ofPattern("dd/MM/yyyy-hh:mm:ss"))}, please confirm if you want to override the changes?")
            } else {
                logger.debug("No existing update request found for siteId: ${asset.site?.id}")
                responseMessageList.add("Site Name value validated successfully")
            }
            val numberOfAssetsAffected = assetRepository.findBySiteId(asset?.site?.id).count()
            if(numberOfAssetsAffected == 1)
                responseMessageList.add("$numberOfAssetsAffected Asset linked with this Site Id will be updated")
            else if(numberOfAssetsAffected > 1)
                responseMessageList.add("$numberOfAssetsAffected Assets linked with this Site Id will be updated")

            return SiteNameValidateResponseDto(responseMessageList)
        }
    }


    override fun updateSiteName(
        siteNameUpdateRequestDto: SiteNameUpdateRequestDto,
        loggedInUser: String
    ) {
        val asset = assetRepository.findById(siteNameUpdateRequestDto.assetId).orElseThrow {
            DataIntegrityViolationException("Asset doesn't exist for Asset Id: ${siteNameUpdateRequestDto.assetId}")
        }

        val newSiteNameUpdate = SiteNameUpdates(
            id = UUID.randomUUID().toString(),
            asset = asset,
            site = asset.site,
            oldSiteName = asset.site?.name ?: "NULL",
            newSiteName = if (siteNameUpdateRequestDto.newSiteNameValue == "") "NULL" else siteNameUpdateRequestDto.newSiteNameValue,
            updateRequestTimestamp = LocalDateTime.now(),
            updateCompleteTimestamp = null,
            status = SiteNameUpdates.SiteNameUpdateStatus.PendingSync,
            updateRequestedBy = loggedInUser,
            updateCompletedBy = null,
            note = siteNameUpdateRequestDto.note,
            overwrittenBy = null
        )
        val existingSiteNameUpdates = siteNameUpdatesRepository.findBySiteIdAndStatus(
            asset.site?.id,
            SiteNameUpdates.SiteNameUpdateStatus.PendingSync
        )
        if (existingSiteNameUpdates != null) {
            existingSiteNameUpdates.status = SiteNameUpdates.SiteNameUpdateStatus.Overwritten
            existingSiteNameUpdates.updateCompletedBy = loggedInUser
            existingSiteNameUpdates.updateCompleteTimestamp = LocalDateTime.now()
            existingSiteNameUpdates.overwrittenBy = newSiteNameUpdate.id
            newSiteNameUpdate.oldSiteName = existingSiteNameUpdates.newSiteName
            siteNameUpdatesRepository.save(existingSiteNameUpdates)
        }
        //save new request entry
        siteNameUpdatesRepository.save(newSiteNameUpdate)
    }

    override fun findSiteNameUpdatesForSites(
        siteIds: List<String?>,
        status: String
    ): List<SiteNameUpdates> {
        return siteNameUpdatesRepository.findSiteNameUpdatesForSites(siteIds, status)
    }

    override fun listSiteNameUpdates(
        paramMap: MutableMap<String, String>,
        pageable: Pageable
    ): Page<SiteNameUpdates> {
        return siteNameUpdatesRepository.findAll(CriteriaSpecBuilderUtil.buildSiteNameUpdatesSpecification(paramMap), pageable)
    }

    @Transactional
    override fun exportSiteNameUpdatesList(
        paramMap: MutableMap<String, String>,
        writer: BufferedWriter
    ) {
        val mapList =  siteNameUpdatesRepository.findAll(CriteriaSpecBuilderUtil.buildSiteNameUpdatesSpecification(paramMap))
        CSVBuilder.writeHeaders(siteNameUpdateCSVColumns, writer)
        CSVBuilder.writeData(
            mapList.map { it.toSiteNameUpdatesDto() },
            siteNameUpdateCSVColumns,
            writer
        )
    }

    override fun findStatusCountsForControlPanel(updateType: String): Map<String, Long> {
        val counts: MutableMap<String, Long>
        when(updateType.uppercase()) {
            "SERVICETAG" -> {
                val statusCountsForServiceTagUpdates = serviceTagUpdatesRepository.findCountForAllStatusForServiceTagUpdates().associate { row ->
                    ServiceTagUpdates.ServiceTagUpdateStatus.valueOf(row[0].toString()) to (row[1] as Number).toLong()
                }
                val recentlyUpdatedCount = serviceTagUpdatesRepository.findRecentlyUpdatedCoount(Instant.now().minus(14, ChronoUnit.DAYS))
                counts = ServiceTagUpdates.ServiceTagUpdateStatus.entries.associate{ it -> it.name to (statusCountsForServiceTagUpdates[it] ?: 0L) } as MutableMap<String, Long>
                counts.put("All", counts.values.sum())
                counts.put("RecentlyUpdated", recentlyUpdatedCount)
            }
            "SITENAME" -> {
                val statusCountsForSiteNameUpdates = siteNameUpdatesRepository.findCountForAllStatusForSiteNameUpdates().associate { row ->
                    SiteNameUpdates.SiteNameUpdateStatus.valueOf(row[0].toString()) to (row[1] as Number).toLong()
                }
                val recentlyUpdatedCount = siteNameUpdatesRepository.findRecentlyUpdatedCoount(Instant.now().minus(14, ChronoUnit.DAYS))
                counts = SiteNameUpdates.SiteNameUpdateStatus.entries.associate{ it -> it.name to (statusCountsForSiteNameUpdates[it] ?: 0L) } as MutableMap<String, Long>
                counts.put("All", counts.values.sum())
                counts.put("RecentlyUpdated", recentlyUpdatedCount)
            }
            else -> throw IllegalArgumentException("Invalid status type: $updateType")
        }
        return counts


    }

    override fun findCustomerNumberForAsset(assetId: String): String? {
        val asset = assetRepository.findById(assetId).orElseThrow {
            DataIntegrityViolationException("Asset doesn't exists for Asset Id: $assetId")
        }
        return asset.customer?.customerNbr
    }

    override fun findAssetIdsForBlankServiceTagButNoUpdate(): List<String> {
        return assetRepository.findAssetIdsForBlankServiceTagButNoUpdate()
    }

}

open class StubAssetService(
    private val assetRepository: AssetRepository,
    private val siteRepository: SiteRepository,
    private val contractRepository: ContractRepository,
    private val assetClassServiceMapRepository: AssetClassServiceMapRepository,
    private val serviceTagUpdatesRepository: ServiceTagUpdatesRepository,
    private val siteNameUpdatesRepository: SiteNameUpdatesRepository
) : AssetService {

    @PersistenceContext
    private lateinit var entityManager: EntityManager

    companion object {
        val logger: Logger = LoggerFactory.getLogger(StubAssetService::class.java)
    }

    private val assetHistoryMap: MutableMap<UUID, MutableList<AssetHistoryDto>> = HashMap()

    private fun addToHistory(assetId: UUID, assetHistoryDto: AssetHistoryDto) {
        val historyList = assetHistoryMap[assetId] ?: mutableListOf()
        historyList.add(assetHistoryDto)
        assetHistoryMap[assetId] = historyList
    }

    private fun getLastHistory(assetId: UUID): AssetHistoryDto? {
        return assetHistoryMap[assetId]?.last()
    }

    private fun isValidCustomerSite(siteId: String, customerId: String): Boolean {
        val site = siteRepository.findById(siteId).orElseThrow {
            error("site Id:${siteId} does not exist")
        }
        if (site != null && site.customer?.id != customerId) {
            throw DataIntegrityViolationException("Site does not belongs to Customer  $customerId")
        }
        return true
    }

    override fun getAssetById(assetId: String): AssetDto {
        val asset = assetRepository.findById(assetId).get()
//        val contractDtos = asset.contractAssets.map {
//            val contract = contractRepository.findByContractId(it.contractId!!)
//            ContractDto(
//                id = it.contractId,
//                contractNbr = contract!!.contractNbr,
//                contractModifier = contract.contractModifier,
//                category = contract.category,
//                status = contract.status
//            )
//        }
        return asset.toAssetDto() //.copy(contracts = contractDtos)
    }

    override fun getAssetByFromLedger(itemInstance: String): AssetState {
        TODO("Not yet implemented")
    }

    override fun listAsset(paramMap: Map<String, String>, pageable: Pageable): Page<Asset> {
        return assetRepository.findAll(CriteriaSpecBuilderUtil.buildAssetSpecification(paramMap), pageable)
    }

    override fun onLedgerAssetCreateUpdate(assetMap: Map<String, AssetDataWrapper>, isScanned: Boolean) {
        assetMap.values.forEach { assetDateWrapper ->
            val modifiedAsset =
                if (assetDateWrapper.asset.locationVerificationStatus == AssetLocationVerificationStatus.Verified)
                    assetDateWrapper.asset.copy(scanLatitude = null, scanLongitude = null) else assetDateWrapper.asset

//            val contractUniqueIds = modifiedAsset.contractAssets.map { ca ->
//                val c = contractRepository.findByContractId(ca.contractId!!)
//                ContractUniqueId(
//                    contractNbr = c!!.contractNbr!!,
//                    contractModifier = c.contractModifier!!
//                )
//            }
            val assetData = modifiedAsset.toAssetData(
                isServiceUpdate = assetDateWrapper.isServiceUpdate, isContractUpdate = assetDateWrapper.isContractUpdate
            ) //.copy(contracts = contractUniqueIds)

            val status =
                if (modifiedAsset.status == AssetStatus.Initialized && modifiedAsset.ledgerId?.isNotBlank() == true) {
                    AssetStatus.Updated
                } else {
                    AssetStatus.Initialized
                }

            val site = assetData.siteId?.let { siteRepository.findByNcrSiteId(assetData.siteId!!)?.toSiteDto() }
            val customer = modifiedAsset.customer?.toCustomerDto()

            val assetId = modifiedAsset.id ?: UUID.randomUUID().toString()
            val oldAssetHistoryDto = getLastHistory(UUID.fromString(assetId))

            val assetHistoryDto = if (oldAssetHistoryDto != null) {
                val locationUpdated =
                    oldAssetHistoryDto.site?.id != assetData.siteId || oldAssetHistoryDto.locationVerificationStatus != assetData.locationVerificationStatus

                val ownerUpdated = assetData.customerId != oldAssetHistoryDto.customer?.id
                val otherUpdated = assetData.softwareKeyId != oldAssetHistoryDto.softwareKeyId

                var assetHistoryDto = oldAssetHistoryDto.copy(
                    historyStateId = UUID.randomUUID().toString(),
                   // services = if (serviceUpdated) modifiedAsset.entitlements.map { it.serviceNbr!! } else emptyList(),
                    actionOwner = Parties.NCR.getX500Name().toString(),
                    status = status,
                    updatedAt = LocalDateTime.now(),
                    atDestination = assetData.atDestination,
                    softwareKeyId = assetData.softwareKeyId,
                    ownerUpdated = ownerUpdated,
                    otherUpdated = otherUpdated,
                    evolvedBy = assetData.evolvedBy)

                if (ownerUpdated) {
                    val updatedServices = if (assetData.isServiceUpdate) assetData.services.distinct() else emptyList()
                    val contracts = if (assetData.isContractUpdate) assetData.contracts.distinct() else emptyList()

                    assetHistoryDto = assetHistoryDto.copy(
                        customer = CustomerDto(customerNbr = assetData.customerId),
                        site = site,
                        previousCustomerNbr = assetHistoryDto.customer?.customerNbr,
                        previousSite = assetHistoryDto.site,
                        services = updatedServices,
                        addedServices = emptyList(),
                        removedServices = emptyList(),
                        contracts = contracts
                    )
                } else {
                    if (locationUpdated) {
                        assetHistoryDto = assetHistoryDto.copy(
                            lastScannedTimeStamp = assetData.lastScannedTimeStamp,
                            scanLatitude = assetData.scanLatitude,
                            scanLongitude = assetData.scanLongitude,
                            locationVerificationStatus = assetData.locationVerificationStatus
                        )

                        assetHistoryDto = if (assetData.autoMoved) {
                            assetHistoryDto.copy(
                                autoMoved = true,
                                previousSite = oldAssetHistoryDto.site,
                                site = Site(ncrSiteId = assetData.siteId).toSiteDto()
                            )
                        } else {
                            assetHistoryDto.copy(
                                autoMoved = false
                            )
                        }
                    }
                }

                assetHistoryDto
            } else {
                val previousSiteDto = modifiedAsset.previousSiteNbr?.let { siteNbr ->
                    siteRepository.findByNcrSiteId(siteNbr)?.toSiteDto()
                }

                AssetHistoryDto(
                    historyStateId = UUID.randomUUID().toString(),
                    services = assetData.services,
                    actionOwner = Parties.NCR.getX500Name().toString(),
                    status = status,
                    updatedAt = LocalDateTime.now(),
                    contracts = assetData.contracts,
                    atDestination = assetData.atDestination,
                    site = site,
                    previousSite = previousSiteDto,
                    customer = customer,
                    softwareKeyId = assetData.softwareKeyId,
                    locationUpdated = false,
                    contractUpdated = false,
                    serviceUpdated = false,
                    ownerUpdated = false,
                    autoMoved = assetData.autoMoved,
                    evolvedBy = assetData.evolvedBy,
                    lastScannedTimeStamp = assetData.lastScannedTimeStamp
                )
            }

            addToHistory(UUID.fromString(assetId), assetHistoryDto)
            assetRepository.save(modifiedAsset.copy(id = assetId, status = status, scanProcessed = !isScanned))
            if (modifiedAsset.ledgerId.isNullOrBlank()) {
                assetRepository.setLedgerId(assetId, UUID.randomUUID().toString())
            }
        }
    }

    override fun onLedgerAssetUpdateForMove(assetsList: List<List<AssetData>>, assetMap: Map<String, Asset>) {
        TODO("Not yet implemented")
    }

    override fun listHistoryByAssetIdAndFilter(
        assetId: String, filterMap: Map<String, String>, pageable: Pageable
    ): Page<AssetHistoryDto> {
        var historicalStates = (assetHistoryMap[UUID.fromString(assetId)] ?: listOf<AssetHistoryDto>()).reversed()

        val customerId = filterMap["customerId"]
        if (!customerId.isNullOrBlank()) {
            historicalStates = historicalStates.filter { it.customer?.id == customerId }.toList()
        }

        val status = filterMap["status"]
        if (!status.isNullOrBlank()) {
            historicalStates = historicalStates.filter { it.status == AssetStatus.valueOf(status) }.toList()
        }

        val serviceProviderId = filterMap["serviceProviderId"]
        if (!serviceProviderId.isNullOrBlank()) {
            historicalStates = historicalStates.filter { it.serviceProviderId == serviceProviderId }.toList()
        }

        val softwareKeyId = filterMap["softwareKeyId"]
        if (!softwareKeyId.isNullOrBlank()) {
            historicalStates = historicalStates.filter { it.softwareKeyId == softwareKeyId }.toList()
        }

        val siteId = filterMap["siteId"]
        if (!siteId.isNullOrBlank()) {
            historicalStates = historicalStates.filter { it.site?.id == siteId }.toList()
        }

        val atDestination = filterMap["atDestination"]
        if (!atDestination.isNullOrBlank()) {
            historicalStates = historicalStates.filter { it.atDestination == atDestination.toBooleanVal() }.toList()
        }

        val retired = filterMap["retired"]
        if (!retired.isNullOrBlank()) {
            historicalStates = historicalStates.filter { it.retired == retired.toBooleanVal() }.toList()
        }

        val contractUpdated = filterMap["contractUpdated"]
        if (!contractUpdated.isNullOrBlank()) {
            historicalStates =
                historicalStates.filter { it.contractUpdated == contractUpdated.toBooleanVal() }.toList()
        }

        val serviceUpdated = filterMap["serviceUpdated"]
        if (!serviceUpdated.isNullOrBlank()) {
            historicalStates = historicalStates.filter { it.serviceUpdated == serviceUpdated.toBooleanVal() }.toList()
        }

        val ownerUpdated = filterMap["ownerUpdated"]
        if (!ownerUpdated.isNullOrBlank()) {
            historicalStates = historicalStates.filter { it.ownerUpdated == ownerUpdated.toBooleanVal() }.toList()
        }

        val locationUpdated = filterMap["locationUpdated"]
        if (!locationUpdated.isNullOrBlank()) {
            historicalStates =
                historicalStates.filter { it.locationUpdated == locationUpdated.toBooleanVal() }.toList()
        }

        val totalItems: Int = historicalStates.count()
        val fromIndex: Int = pageable.pageNumber * pageable.pageSize
        var toIndex: Int = fromIndex + pageable.pageSize
        val pageElements = if (fromIndex <= totalItems) {
            if (toIndex > totalItems) {
                toIndex = totalItems
            }
            historicalStates.subList(fromIndex, toIndex)
        } else {
            Collections.emptyList()
        }
        return PageImpl<AssetHistoryDto>(pageElements, pageable, pageElements.count().toLong())
    }

    override fun manageUpdateFrozenFlag(assetId: String, frozenStatus: Boolean) {
        val asset = assetRepository.findById(assetId).orElseThrow {
            error("Asset Id:$assetId does not exist")
        }
        assetRepository.updateFrozenStatus(assetId, frozenStatus)
    }

    override fun listAssetClassServices(
        paramMap: MutableMap<String, String>,
        pageable: Pageable
    ): List<AssetClassServiceMap> {
        val productId =
            if (paramMap["productId"].isNullOrEmpty()) {
                ""
            } else {
                val count = assetClassServiceMapRepository.countByCustomerNbrAndAssetClassAndProductIdAndIsdeletedFalse(
                    paramMap["customerNbr"]!!, paramMap["assetClass"]!!, paramMap["productId"]!!
                )
                if (count == 0) {
                    ""
                } else {
                    paramMap["productId"]
                }
            }
        paramMap["productId"] = productId!!;

        return assetClassServiceMapRepository.findByCustomerNbrAndAssetClassAndProductIdAndIsdeletedFalse(
            paramMap["customerNbr"]!!,
            paramMap["assetClass"]!!,
            paramMap["productId"]!!
        )
    }

    override fun getConsolidatedServicesByAssetItemInstances(itemInstances: List<String>): List<String> {
        TODO("Not yet implemented")
    }

    override fun refreshContractAssetAndServices(contractId: String, itemInstances: Set<String>, updatedBy: String) {
        TODO("Not yet implemented")
    }


    override fun listCustomerAssets(
        paramMap: MutableMap<String, String>, pageable: Pageable
    ): Page<CustomerAssetDto?> {

        val whereParts = mutableListOf<String>()
        val paramBindings = mutableMapOf<String, Any?>()

        val whereClause = buildWhereClauseForCustomerAssetList(paramMap, whereParts, paramBindings)
        val baseSql = getBaseSqlForCustomerAssetList(whereClause)
        val orderByClause = buildOrderByForCustomerAssetList(paramMap["sortBy"], paramMap["sortOrder"])
        val result = createNativeQueryForListAndCount(prepareFilterColumnsListForCustomerAssetList(), paramMap, whereParts, paramBindings, baseSql, orderByClause, pageable.pageNumber, pageable.pageSize)
        @Suppress("UNCHECKED_CAST")
        return convertSqlResultToDtoForCustomerAssetList(result["data"] as List<Tuple>, result["totalCount"] as Int, pageable.pageNumber, pageable.pageSize)
    }

    private fun buildOrderByForCustomerAssetList(sortBy: String?, sortOrder: String?): String {
        val sortByColumns = mapOf(
            "serviceTag" to "sub.effective_tag",
            "siteName" to "sub.effective_name",
            "serialNbr" to "sub.serial_nbr",
            "productId" to "sub.product_id",
            "address" to "sub.address_line1",
            "city" to "sub.city",
            "state" to "sub.state",
            "ncrSiteId" to "sub.ncr_site_id",
            "customerNbr" to "sub.customer_nbr"
        )

        val safeSortOrder = when (sortOrder?.uppercase()) {
            "ASC", "DESC" -> sortOrder.uppercase()
            else -> "ASC"
        }

        return when(sortBy) {
            "installedTs" -> {
                val caseExpr = "CASE WHEN a.installed_ts IS NULL THEN 0 else 1 END"
                "$caseExpr $safeSortOrder, a.installed_ts $safeSortOrder"
            }
            else -> {
                val col = sortByColumns[sortBy] ?: "sub.updated_at"
                "$col $safeSortOrder"
            }
        }
    }

    private fun getBaseSqlForCustomerAssetList(whereClause: String): String {
        val baseSql = """
            SELECT * FROM (
            SELECT DISTINCT a.id, a.site_id, s.address_line1, s.address_line2, s.city, s.state, s.ncr_site_id , s.name,
            snu.new_site_name , a.serial_nbr , a.product_id , a.installed_ts , a.service_tag , stu.new_service_tag , c.customer_nbr ,
            CASE WHEN EXISTS(SELECT 1 FROM services serv where serv.asset_id=a.id) THEN true ELSE false end as entitlements, a.updated_at,
            LOWER(COALESCE(snu.new_site_name, s.name)) AS effective_name,
            LOWER(COALESCE(stu.new_service_tag, a.service_tag)) AS effective_tag
            FROM assets a
            JOIN sites s ON a.site_id = s.id
            JOIN customers c ON a.customer_id = c.id
            LEFT JOIN site_name_updates snu
                ON snu.site_id = s.id AND snu.status IN ('PendingSync', 'Completed')
            LEFT JOIN service_tag_updates stu
                ON stu.asset_id = a.id AND stu.status IN ('PendingSync', 'Completed')
            $whereClause
            ) AS sub
        """.trimIndent()
        return baseSql
    }

    private fun prepareFilterColumnsListForCustomerAssetList(): Map<String, Pair<String, String>> {
        return mapOf(
            "serialNbr" to Pair("a.serial_nbr", "LIKE"),
            "productId" to Pair("a.product_id", "LIKE"),
            "installedTs" to Pair("a.installed_ts", "="),
            "siteId" to Pair("s.id", "LIKE"),
            "city" to Pair("s.city", "LIKE"),
            "state" to Pair("s.state", "LIKE"),
            "address" to Pair("s.address_line1", "LIKE"),
            "ncrSiteId" to Pair("s.ncr_site_id", "LIKE"),
            "customerId" to Pair("c.id", "LIKE"),
            "customerNbr" to Pair("c.customer_nbr", "LIKE")
        )
    }

    private fun buildWhereClauseForCustomerAssetList(paramMap: MutableMap<String, String>, whereParts: MutableList<String>, paramBindings: MutableMap<String, Any?>): String {
        paramMap["siteName"]?.let {
            whereParts += "(coalesce(:siteName, '') = '' OR \n" +
                    "                     LOWER(snu.new_site_name) LIKE :siteName1 OR \n" +
                    "                     (LOWER(s.name) LIKE :siteName2 AND snu.id IS NULL))"
            paramBindings["siteName"] = paramMap["siteName"]?.lowercase() ?: ""
            paramBindings["siteName1"] = "%${paramMap["siteName"]?.lowercase() ?: ""}%"
            paramBindings["siteName2"] = "%${paramMap["siteName"]?.lowercase() ?: ""}%"
        }

        paramMap["serviceTag"]?.let {
            whereParts += "(coalesce(:serviceTag, '') = '' OR \n" +
                    "                     LOWER(stu.new_service_tag) LIKE :serviceTag1 OR \n" +
                    "                     (LOWER(a.service_tag) LIKE :serviceTag2 AND stu.id IS NULL))"
            paramBindings["serviceTag"] = paramMap["serviceTag"]?.lowercase() ?: ""
            paramBindings["serviceTag1"] = "%${paramMap["serviceTag"]?.lowercase() ?: ""}%"
            paramBindings["serviceTag2"] = "%${paramMap["serviceTag"]?.lowercase() ?: ""}%"
        }

        paramMap["entitlement"]?.toBooleanVal().let {
            if(it == true) {
                whereParts += "EXISTS (SELECT 1 FROM services serv WHERE serv.asset_id = a.id)"
            } else {
                whereParts += "NOT EXISTS (SELECT 1 FROM services serv WHERE serv.asset_id = a.id)"
            }
        }

        paramMap["hasServiceTag"]?.toBooleanVal().let {
            if(it == false) {
                whereParts += "((a.service_tag IS NULL OR a.service_tag = '') AND stu.id IS NULL)"
            }
        }

        return if(whereParts.isNotEmpty()) "WHERE ${whereParts.joinToString(" AND ")}" else ""

    }

    private fun convertSqlResultToDtoForCustomerAssetList(result: List<Tuple>, totalCount: Int, pageNumber: Int, pageSize: Int): PageImpl<CustomerAssetDto?> {
        val serviceTagUpdates = findServiceTagUpdatesForAssets(
            result.mapNotNull { it.get("id", String::class.java) },
            ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync
        )
        val siteIds = buildSet {
            for (item in result) {
                item.get("id", String::class.java).let { add(item.get("site_id", String::class.java)) }
            }
        }.toList()
        val siteNameUpdates = findSiteNameUpdatesForSites(
            siteIds,
            SiteNameUpdates.SiteNameUpdateStatus.PendingSync.name
        )
        val dtos = result.map { row -> CustomerAssetDto.mapCustomerAssetRowToDto(row, serviceTagUpdates, siteNameUpdates) }
        return PageImpl(dtos, PageRequest.of(pageNumber, pageSize, Sort.unsorted()), totalCount.toLong())
    }

    @Transactional
    fun createNativeQueryForListAndCount(
        filterColumns: Map<String, Pair<String, String>>,
        paramMap: MutableMap<String, String>,
        whereParts: MutableList<String>,
        paramBindings: MutableMap<String, Any?>,
        baseSql: String,
        orderByClause: String,
        pageNumber: Int,
        pageSize: Int
    ): Map<String, Any> {
        // Dynamic filters
        paramMap.forEach { (key, value) ->
            if(filterColumns.containsKey(key)) {
                val (column, operation) = filterColumns[key]!!
                when(operation) {
                    "=" -> {
                        whereParts += "$column = :$key"
                        paramBindings[key] = value
                    }
                    "LIKE" -> {
                        whereParts += "LOWER($column) LIKE LOWER(:$key)"
                        paramBindings[key] = "%$value%"
                    }
                    "BLANK" -> {
                        whereParts += "($column IS NULL OR $column = '')"
                    }
                }
            }
        }

        val countQuerySql = "SELECT COUNT(*) FROM ($baseSql) AS count_subQuery"
        val countQuery = entityManager.createNativeQuery(countQuerySql)
        paramBindings.forEach { (key, value) -> countQuery.setParameter(key, value) }
        val totalCount = countQuery.singleResult as Int

        val fullSql = "$baseSql ORDER BY $orderByClause LIMIT :limit OFFSET :offset"

        paramBindings["limit"] = pageSize
        paramBindings["offset"] = pageNumber * pageSize

        val dataQuery = entityManager.createNativeQuery(fullSql, Tuple::class.java)
        paramBindings.forEach { (key, value) -> dataQuery.setParameter(key, value) }

        @Suppress("UNCHECKED_CAST")
        return mapOf("data" to dataQuery.resultList as List<Tuple>,
            "totalCount" to totalCount)
    }

    @Transactional
    override fun exportCustomerAssets(
        paramMap: MutableMap<String, String>,
        baseFileLocation: String?,
        fileIdentifier: String
    ): File {
        val startTimeStamp = LocalDateTime.now()
        val customerAssetFile = File(baseFileLocation, "CustomerAssetList-$fileIdentifier.csv")
        customerAssetFile.createNewFile()

        customerAssetFile.bufferedWriter().use { writer ->
            CSVBuilder.writeHeaders(customerAssetCSVColumns, writer)
            val batchSize = 1000
            var offset = 0
            do {
                val whereParts = mutableListOf<String>()
                val paramBindings = mutableMapOf<String, Any?>()
                val whereClause = buildWhereClauseForCustomerAssetList(paramMap, whereParts, paramBindings)
                val baseSql = getBaseSqlForCustomerAssetList(whereClause)
                val orderByClause = buildOrderByForCustomerAssetList(paramMap["sortBy"], paramMap["sortOrder"])
                val result = createNativeQueryForListAndCount(prepareFilterColumnsListForCustomerAssetList(), paramMap, whereParts, paramBindings, baseSql, orderByClause, offset, batchSize)
                @Suppress("UNCHECKED_CAST")
                val assets = convertSqlResultToDtoForCustomerAssetList(result["data"] as List<Tuple>, result["totalCount"] as Int, offset, batchSize)
                CSVBuilder.writeData(assets.content.toList(), customerAssetCSVColumns, writer)
                offset ++
            } while (offset < assets.totalPages)
            writer.flush()
        }
        val totalTimeTaken = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
        AssetServiceImpl.Companion.logger.info("Total time taken $totalTimeTaken)")
        return customerAssetFile
    }

    override fun validateServiceTagUpdateRequest(
        assetId: String,
        customerNbr: String?,
        updatedServiceTag: String
    ): ServiceTagValidateResponseDto {
        val responseMessageList = mutableListOf<String>()
        val responseMessage = updatedServiceTag.validate(fieldName = "serviceTag", maxLen = 30).message
        if (responseMessage.isNotBlank()) {
            throw RecordValidationFailedException(responseMessage)
        }
        else {
            if(updatedServiceTag != "NULL" && updatedServiceTag != "") {
                val alreadyExistingUpdateRequest = serviceTagUpdatesRepository.findByAssetIdAndStatus(
                    assetId,
                    ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync
                )
                if (alreadyExistingUpdateRequest != null) {
                    responseMessageList.add("${alreadyExistingUpdateRequest.updateRequestedBy} has already requested a change on ${alreadyExistingUpdateRequest.updateRequestTimestamp.format(DateTimeFormatter.ofPattern("dd/MM/yyyy-hh:mm:ss"))}, please confirm if you want to override the changes?")
                }
                val existingRecordsWithSameValue =
                    assetRepository.findExistingAssetsWithServiceTagWithNoUpdateForCustomer(
                        updatedServiceTag,
                        customerNbr
                    )

                val serialNumbers = mutableListOf<String>()
                if(existingRecordsWithSameValue.isNotEmpty())
                    serialNumbers.addAll(existingRecordsWithSameValue.map { it.serialNbr.toString() })

                val existingUpdateRequestsWithSameValue = serviceTagUpdatesRepository.findByNewServiceTagIgnoreCaseAndStatus(
                    updatedServiceTag,
                    ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync
                )
                if (existingUpdateRequestsWithSameValue.isNotEmpty())
                    serialNumbers.addAll(existingUpdateRequestsWithSameValue.map { it?.asset?.serialNbr.toString() })

                if(serialNumbers.isNotEmpty())
                    responseMessageList.add("Service Tag already in use by ${serialNumbers.toSet().joinToString(","){ it }}")
            }
            if(responseMessageList.isEmpty()){
                logger.debug("Updated value $updatedServiceTag does not exist in the system")
                responseMessageList.add("Service Tag value validated successfully")
            }

            return ServiceTagValidateResponseDto(responseMessageList)
        }
    }

    override fun updateServiceTag(
        assetId: String,
        newServiceTagValue: String,
        note: String?,
        loggedInUser: String,
        roles: List<String>?,
        customerNbr: String?
    ) {
        val asset = assetRepository.findById(assetId).get()
        val newServiceTagUpdate = ServiceTagUpdates(
            id = UUID.randomUUID().toString(),
            asset = asset,
            oldServiceTag = asset.serviceTag ?: "NULL",
            newServiceTag = if (newServiceTagValue == "") "NULL" else newServiceTagValue,
            updateRequestTimestamp = LocalDateTime.now(),
            updateCompleteTimestamp = null,
            status = ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync,
            updateRequestedBy = loggedInUser,
            updateCompletedBy = null,
            note = note,
            overwrittenBy = null
        )
        val existingServiceTagUpdates = serviceTagUpdatesRepository.findByAssetIdAndStatus(
            assetId,
            ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync
        )
        if (existingServiceTagUpdates != null) {
            existingServiceTagUpdates.status = ServiceTagUpdates.ServiceTagUpdateStatus.Overwritten
            existingServiceTagUpdates.updateCompletedBy = loggedInUser
            existingServiceTagUpdates.updateCompleteTimestamp = LocalDateTime.now()
            existingServiceTagUpdates.overwrittenBy = newServiceTagUpdate.id
            newServiceTagUpdate.oldServiceTag = existingServiceTagUpdates.newServiceTag
            serviceTagUpdatesRepository.save(existingServiceTagUpdates)
        } else {
            val existingRecordsWithSameValue =
                assetRepository.findExistingAssetsWithServiceTagWithNoUpdateForCustomer(newServiceTagValue, customerNbr)
            if (existingRecordsWithSameValue.isNotEmpty()) {
                val serviceTagListForExistingAssets = mutableListOf<ServiceTagUpdates>()
                for (existingRecord in existingRecordsWithSameValue) {
                    val serviceTagForExistingAsset = ServiceTagUpdates(
                        id = UUID.randomUUID().toString(),
                        asset = existingRecord,
                        oldServiceTag = existingRecord.serviceTag ?: "NULL",
                        newServiceTag = "NULL",
                        updateRequestTimestamp = LocalDateTime.now(),
                        updateCompleteTimestamp = null,
                        status = ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync,
                        updateRequestedBy = loggedInUser,
                        updateCompletedBy = null,
                        note = note,
                        overwrittenBy = null
                    )
                    serviceTagListForExistingAssets.add(serviceTagForExistingAsset)
                }
                serviceTagUpdatesRepository.saveAll(serviceTagListForExistingAssets)
            }
        }
        //save new request entry
        serviceTagUpdatesRepository.save(newServiceTagUpdate)
    }

    override fun findServiceTagUpdatesForAssets(
        assetIds: List<String>,
        status: ServiceTagUpdates.ServiceTagUpdateStatus
    ): List<ServiceTagUpdates> {
        return serviceTagUpdatesRepository.findByAssetIdInAndStatus(assetIds, status)
    }

    override fun findByCustomerNbr(customerNbr: String): List<Asset> {
        return assetRepository.findByCustomerId(customerNbr)
    }

    override fun listServiceTagUpdates(
        paramMap: MutableMap<String, String>,
        pageable: Pageable
    ): Page<ServiceTagUpdates> {
        return serviceTagUpdatesRepository.findAll(CriteriaSpecBuilderUtil.buildServiceTagUpdatesSpecification(paramMap), pageable)
    }

    @Transactional
    override fun exportServiceTagUpdatesList(
        paramMap: MutableMap<String, String>,
        writer: BufferedWriter
    ) {
        val mapList =  serviceTagUpdatesRepository.findAll(CriteriaSpecBuilderUtil.buildServiceTagUpdatesSpecification(paramMap))
        CSVBuilder.writeHeaders(serviceTagUpdateCSVColumns, writer)
        CSVBuilder.writeData(
            mapList.map { it.toServiceTagUpdateDto() },
            serviceTagUpdateCSVColumns,
            writer
        )
    }

    override fun validateSiteNameUpdateRequest(assetId: String, updatedSiteName: String): SiteNameValidateResponseDto {
        val responseMessageList = mutableListOf<String>()
        val responseMessage = updatedSiteName.validate(fieldName = "siteName", mandatory = true, minLen = 1, maxLen = 170).message
        if (responseMessage.isNotBlank())
            throw RecordValidationFailedException(responseMessage)
        else {
            val asset = assetRepository.findById(assetId).orElseThrow {
                DataIntegrityViolationException("Asset doesn't exists for Asset Id: $assetId")
            }

            val alreadyExistingUpdateRequest = siteNameUpdatesRepository.findBySiteIdAndStatus(
                asset.site?.id,
                SiteNameUpdates.SiteNameUpdateStatus.PendingSync
            )
            if (alreadyExistingUpdateRequest != null) {
                responseMessageList.add("${alreadyExistingUpdateRequest.updateRequestedBy} has already requested a change on ${alreadyExistingUpdateRequest.updateRequestTimestamp.format(DateTimeFormatter.ofPattern("dd/MM/yyyy-hh:mm:ss"))}, please confirm if you want to override the changes?")
            }
            if(responseMessageList.isEmpty()){
                logger.debug("No existing update request found for siteId: ${asset.site?.id}")
                responseMessageList.add("Site Name value validated successfully")
            }
            return SiteNameValidateResponseDto(responseMessageList)
        }
    }

    override fun updateSiteName(
        siteNameUpdateRequestDto: SiteNameUpdateRequestDto,
        loggedInUser: String
    ) {
        val asset = assetRepository.findById(siteNameUpdateRequestDto.assetId).orElseThrow {
            DataIntegrityViolationException("Asset doesn't exist for Asset Id: ${siteNameUpdateRequestDto.assetId}")
        }
        val site = siteRepository.findById(asset.site?.id).get()
        val newSiteNameUpdate = SiteNameUpdates(
            id = UUID.randomUUID().toString(),
            asset = asset,
            site = site,
            oldSiteName = site.name ?: "NULL",
            newSiteName = if (siteNameUpdateRequestDto.newSiteNameValue == "") "NULL" else siteNameUpdateRequestDto.newSiteNameValue,
            updateRequestTimestamp = LocalDateTime.now(),
            updateCompleteTimestamp = null,
            status = SiteNameUpdates.SiteNameUpdateStatus.PendingSync,
            updateRequestedBy = loggedInUser,
            updateCompletedBy = null,
            note = siteNameUpdateRequestDto.note,
            overwrittenBy = null
        )
        val existingSiteNameUpdates = siteNameUpdatesRepository.findBySiteIdAndStatus(
            site.id,
            SiteNameUpdates.SiteNameUpdateStatus.PendingSync
        )
        if (existingSiteNameUpdates != null) {
            existingSiteNameUpdates.status = SiteNameUpdates.SiteNameUpdateStatus.Overwritten
            existingSiteNameUpdates.updateCompletedBy = loggedInUser
            existingSiteNameUpdates.updateCompleteTimestamp = LocalDateTime.now()
            existingSiteNameUpdates.overwrittenBy = newSiteNameUpdate.id
            siteNameUpdatesRepository.save(existingSiteNameUpdates)
        }
        //save new request entry
        siteNameUpdatesRepository.save(newSiteNameUpdate)
    }

    override fun findSiteNameUpdatesForSites(
        siteIds: List<String?>,
        status: String
    ): List<SiteNameUpdates> {
        return siteNameUpdatesRepository.findSiteNameUpdatesForSites(siteIds, status)
    }

    override fun listSiteNameUpdates(
        paramMap: MutableMap<String, String>,
        pageable: Pageable
    ): Page<SiteNameUpdates> {
        return siteNameUpdatesRepository.findAll(CriteriaSpecBuilderUtil.buildSiteNameUpdatesSpecification(paramMap), pageable)
    }

    @Transactional
    override fun exportSiteNameUpdatesList(
        paramMap: MutableMap<String, String>,
        writer: BufferedWriter
    ) {
        val mapList =  siteNameUpdatesRepository.findAll(CriteriaSpecBuilderUtil.buildSiteNameUpdatesSpecification(paramMap))
        CSVBuilder.writeHeaders(siteNameUpdateCSVColumns, writer)
        CSVBuilder.writeData(
            mapList.map { it.toSiteNameUpdatesDto() },
            siteNameUpdateCSVColumns,
            writer
        )
    }


    override fun findStatusCountsForControlPanel(updateType: String): Map<String, Long> {
        val counts: Map<String, Long>
        when(updateType.uppercase()) {
            "SERVICETAG" -> {
                val statusCountsForServiceTagUpdates = serviceTagUpdatesRepository.findCountForAllStatusForServiceTagUpdates().associate { row ->
                    ServiceTagUpdates.ServiceTagUpdateStatus.valueOf(row[0].toString()).name to (row[1] as Number).toLong()
                }
                counts = statusCountsForServiceTagUpdates
            }
            "SITENAME" -> {
                val statusCountsForSiteNameUpdates = siteNameUpdatesRepository.findCountForAllStatusForSiteNameUpdates().associate { row ->
                    SiteNameUpdates.SiteNameUpdateStatus.valueOf(row[0].toString()).name to (row[1] as Number).toLong()
                }
                counts = statusCountsForSiteNameUpdates
            }
            else -> throw IllegalArgumentException("Invalid status type: $updateType")
        }
        return counts
    }

    override fun findCustomerNumberForAsset(assetId: String): String? {
        val asset = assetRepository.findById(assetId).orElseThrow {
            DataIntegrityViolationException("Asset doesn't exists for Asset Id: $assetId")
        }
        return asset.customer?.customerNbr
    }

    override fun findAssetIdsForBlankServiceTagButNoUpdate(): List<String> {
        return assetRepository.findAssetIdsForBlankServiceTagButNoUpdate()
    }

}
