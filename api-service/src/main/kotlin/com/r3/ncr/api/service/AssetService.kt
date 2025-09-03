package com.r3.ncr.api.service

import com.r3.ncr.api.client.dto.*
import com.r3.ncr.api.dto.*
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.isNullOrEmpty
import com.r3.ncr.api.extensions.validate
import com.r3.ncr.api.model.*
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import com.r3.ncr.api.utils.CSVBuilder
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.asset.AssetIssueUpdateFlow
import com.r3.ncr.cordapp.flows.equalsIgnoreOrder
import com.r3.ncr.cordapp.flows.query.AssetQueryFlows
import com.r3.ncr.cordapp.flows.query.ContractQueryFlows
import com.r3.ncr.cordapp.flows.toBooleanVal
import com.r3.ncr.cordapp.states.ServiceCategory
import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.states.contract.ContractCategory
import com.r3.ncr.cordapp.states.contract.ContractState
import com.r3.ncr.cordapp.util.Parties
import jakarta.transaction.Transactional
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.messaging.FlowHandle
import net.corda.core.node.services.Vault
import net.corda.core.node.services.vault.PageSpecification
import net.corda.core.utilities.getOrThrow
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.Pageable
import java.io.BufferedWriter
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.*

interface AssetService {

    fun getAssetById(assetId: String): AssetDto

    fun listAsset(paramMap: Map<String, String>, pageable: Pageable): Page<Asset>

    fun onLedgerAssetCreateUpdate(assetMap: Map<String, AssetDataWrapper>, isScanned: Boolean = false)

    fun listHistoryByAssetIdAndFilter(
        assetId: String, filterMap: Map<String, String>, pageable: Pageable
    ): Page<AssetHistoryDto>

    fun manageUpdateFrozenFlag(assetId: String, frozenStatus: Boolean)

    fun listAssetClassServices(paramMap: MutableMap<String, String>, pageable: Pageable): List<AssetClassServiceMap>

    fun getConsolidatedServicesByAssetItemInstances(itemInstances: List<String>): List<String>

    fun refreshContractAssetAndServices(contractId: String, itemInstances: Set<String>, updatedBy: String)

    fun listCustomerAssets(paramMap: MutableMap<String, String>, pageable: Pageable): Page<Asset>

    fun exportCustomerAssets(paramMap: MutableMap<String, String>, writer: BufferedWriter)

    fun validateServiceTagUpdateRequest(assetId: String, customerNbr: String?, updatedServiceTag: String): ServiceTagValidateResponseDto

    fun updateServiceTag(
        assetId: String, newServiceTagValue: String, note: String?, loggedInUser: String, customerNbr: String?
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
    private val customerRepository: CustomerRepository,
    private val contractRepository: ContractRepository,
    private val contractAssetsRepository: ContractAssetsRepository,
    private val entitlementRepository: EntitlementRepository,
    private val siteRepository: SiteRepository,
    private val assetClassServiceMapRepository: AssetClassServiceMapRepository,
    private val ncrRpcConnection: CordaRPCConnection,
    private val customerRpcConnection: CordaRPCConnection,
    private val suggestedEntitlementRepository: SuggestedEntitlementRepository,
    private val assetServicesRawRepository: AssetServicesRawRepository,
    private val serviceTagUpdatesRepository: ServiceTagUpdatesRepository,
    private val siteNameUpdatesRepository: SiteNameUpdatesRepository
) : AssetService {

    companion object {
        val logger: Logger = LoggerFactory.getLogger(AssetServiceImpl::class.java)
    }

    private fun getNodeRpcConnection(isCustomerInitiated: Boolean = false): CordaRPCConnection {
        return if (isCustomerInitiated) {
            customerRpcConnection
        } else {
            ncrRpcConnection
        }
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
        val asset = assetRepository.findById(assetId).orElseThrow {
            DataIntegrityViolationException("Asset doesn't exists for Asset Id: $assetId")
        }
        val nodeRpcConnection = getNodeRpcConnection()
        val flow: FlowHandle<FlowResult<AssetState?>> = nodeRpcConnection.proxy.startFlowDynamic(
            AssetQueryFlows.GetAssetByItemInstance::class.java, asset.itemInstance
        )

        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code && flowResult.result != null) {
            val inactiveSuggestionForView =
                suggestedEntitlementRepository.findSuggestedServicesByAssetId(assetId).filter { !it.activeInView }
                    .mapNotNull {
                        it.serviceNbr
                    }
            var assetDto = flowResult.result!!.toAssetDto(inactiveSuggestionForView)
            val site = flowResult.result!!.siteId?.let { siteId ->
                siteRepository.findByNcrSiteId(siteId)
            }

            val customer = flowResult.result!!.customerId?.let { customerId ->
                customerRepository.findByCustomerNbr(customerId)
            }

            val contract = flowResult.result!!.contracts.firstOrNull()?.let { contract ->
                getContractByContractNbrAndModifier(contract.contractNbr, contract.contractModifier)
            }
            val contracts = flowResult.result!!.contracts.map {
                getContractByContractNbrAndModifier(it.contractNbr, it.contractModifier)
            }
            val endDate = contract?.assets?.lastOrNull { it.itemInstance == assetDto.itemInstance }?.endDate
            val assetOpt = assetRepository.findById(assetId)
            val itemInstancesWithDuplicateServices =
                assetServicesRawRepository.findAssetItemInstancesWithDuplicateServices()

            val updatedServices = if (itemInstancesWithDuplicateServices.contains(assetDto.itemInstance)) {
                assetDto = assetDto.copy(isAutomationSkipped = true)
                val services = assetServicesRawRepository.findByItemInstance(assetDto.itemInstance ?: "")
                services.map { it.toEntitlementDto() }
            } else {
                assetDto.services.map {
                    getUpdatedEntitlement(
                        it.serviceNbr!!,
                        assetId,
                        it,
                        assetDto.addedServices,
                        flowResult.result!!.contracts
                    )
                }
            }

            if (assetOpt.isPresent) {
                val asset = assetOpt.get()

                assetDto.copy(
                    customer = customer?.toCustomerDto(),
                    site = site?.toSiteDto(),
                    updateFrozen = asset.updateFrozen,
                    serviceTag = asset.serviceTag,
                    assetDescription = asset.assetDescription,
                    externalRefNbr = asset.externalRefNbr,
                    requireContract = contract == null,
                    noAvailableContract = asset.noAvailableContract,
                    actionRequired = asset.actionRequired,
                    mismatchedContractNos = asset.mismatchedContractNbrs?.split(","),
                    missingAttributes = asset.missingAttributes?.split(","),
                    newLocationScan = asset.newLocationScan,
                    lastScannedTimeStamp = asset.lastScannedTimeStamp,
                    serviceMismatched = asset.serviceMismatched,
                    scanLatitude = asset.scanLatitude,
                    scanLongitude = asset.scanLongitude,
                    assetServiceStatus = contract?.assets?.lastOrNull { it.itemInstance == asset.itemInstance }?.assetServiceStatus,
                    contracts = contracts,
                    endDate = endDate,
                    services = updatedServices
                )
            } else assetDto.copy(services = updatedServices)
        } else {
            throw DataIntegrityViolationException(
                "Reason: Code- " + flowResult.code + " Message- " + flowResult.msg, flowResult.e
            )
        }
    }

    /*private fun getUpdatedEntitlement(serviceNbr: String, assetId: String, original: EntitlementDto): EntitlementDto {
        val contractIds = contractAssetsRepository.findContractIdByAssetId(assetId)
        val entitlement = contractIds.mapNotNull {
            val opt = entitlementRepository.findOneByContractAndServiceNbr(it, serviceNbr)
            if (opt.isPresent) opt.get() else null
        }.firstOrNull()
        val contract = if (entitlement != null) contractRepository.findByContractId(entitlement.contractId!!) else null
        val category = entitlement?.serviceCategory
        return if (contract != null) original.copy(
            contractIdentifier = "${contract.contractNbr}-${contract.contractModifier}",
            serviceCategory = category
        )
        else original.copy(serviceCategory = category)
    }*/

    private fun getUpdatedEntitlement(
        serviceNbr: String,
        assetId: String,
        original: EntitlementDto,
        suggestedServicesToAdd: List<String>,
        contracts: List<ContractUniqueId>
    ): EntitlementDto {
        val invalidContract = ContractUniqueId(contractNbr = "TBD", contractModifier = "")
        val contractIds = contractAssetsRepository.findContractIdByAssetId(assetId)
        val entitlement = contractIds
            .mapNotNull { entitlementRepository.findOneByContractAndServiceNbr(it, serviceNbr).orElse(null) }
            .firstOrNull()
        val contract = entitlement?.contractId?.let { contractRepository.findByContractId(it) }
        val category = entitlement?.serviceCategory

        return if (contract != null) {
            original.copy(
                contractIdentifier = "${contract.contractNbr}-${contract.contractModifier}",
                serviceCategory = category
            )
        } else {
            val fallbackContract = contractIds
                .firstOrNull()
                ?.let { contractRepository.findByContractId(it) }
            //Check NAC services already available in addedServices(aka suggestedEntitlements to add)
            val contractUniqueId= if (isNacEntitlement(assetId,serviceNbr)) { invalidContract }
                                 else { contracts.first() }
            original.copy(
                //contractIdentifier = "${fallbackContract?.contractNbr}-${fallbackContract?.contractModifier}"
                contractIdentifier = "${contractUniqueId.contractNbr}-${contractUniqueId.contractModifier}".trimEnd('-'),
                serviceCategory = if (fallbackContract?.category == ContractCategory.SERVICE || contractUniqueId.contractNbr == "TBD")
                    ServiceCategory.SERVICE
                else
                    ServiceCategory.WARRANTY
            )
        }
    }

    /**
     * Checks if a NAC flag enabled for Service
     *
     * @param assetId
     * @param serviceNbr
     * @return
     */
    private fun isNacEntitlement(assetId: String, serviceNbr: String): Boolean {
        val suggestedEntitlements = suggestedEntitlementRepository.findSuggestedServicesByAssetId(assetId)
        return suggestedEntitlements
            .any { it.isactive && it.nacFlag && it.serviceNbr == serviceNbr }
    }

    override fun listAsset(paramMap: Map<String, String>, pageable: Pageable): Page<Asset> {
        return assetRepository.findAll(CriteriaSpecBuilderUtil.buildAssetSpecification(paramMap), pageable)
    }

    /*    override fun onLedgerAssetCreateUpdate(assetMap: Map<String, AssetDataWrapper>, isScanned: Boolean) {
            logger.info("Inside onLedgerAssetCreateUpdate()....$isScanned")
            val startTimeStamp = LocalDateTime.now()
            val flow: FlowHandle<FlowResult<List<SingleAssetFlowResponse>>> =
                ncrRpcConnection.proxy.startFlowDynamic(AssetIssueUpdateFlow.Initiator::class.java, assetMap.values.map {
                    logger.info("Contract Assets ...${ it.asset.contractAssets}")
                    val contractUniqueIds = it.asset.contractAssets.map { ca->
                        val c = contractRepository.findByContractId(ca.contractId!!)
                        ContractUniqueId(
                            contractNbr = c!!.contractNbr!!,
                            contractModifier = c.contractModifier!!
                        )
                    }
                    it.asset.toAssetData(
                        isServiceUpdate = it.isServiceUpdate, isContractUpdate = it.isContractUpdate
                    ).copy(contracts = contractUniqueIds)
                })
            val flowResult = flow.returnValue.get()
            logger.info("onLedgerAssetCreateUpdate Flow Completed")
            val assetResponseList = flowResult.result
            if (!assetResponseList.isNullOrEmpty()) {
                val updatedOffLedgerAssets = mutableListOf<Asset>()
                assetResponseList!!.forEach { singleAssetFlowResponse ->
                    val assetDataWrap = assetMap[singleAssetFlowResponse.itemInstanceNbr]

                    when (singleAssetFlowResponse.status?.code) {
                        StatusCode.SUCCESS.code -> {
                            logger.info("Flow successful for Asset ItemInstanceNbr: ${singleAssetFlowResponse.itemInstanceNbr}")
                            updatedOffLedgerAssets.add(
                                prepareOffLedgerAsset(
                                    singleAssetFlowResponse, assetDataWrap!!.asset, isScanned
                                )
                            )
                        }

                        StatusCode.NOTHING_TO_UPDATE.code -> {
                            logger.info("Flow aborted: ${flowResult.msg}")
                            updatedOffLedgerAssets.add(
                                prepareOffLedgerAsset(
                                    singleAssetFlowResponse, assetDataWrap!!.asset, isScanned
                                )
                            )
                        }

                        else -> {
                            logger.error("Something went wrong for Asset: ${flowResult.msg} ItemInstanceNbr: ${singleAssetFlowResponse.itemInstanceNbr}")
                        }
                    }
                }
                assetRepository.saveAll(updatedOffLedgerAssets)
                val executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
                logger.debug("onLedgerAssetCreateUpdate() successful, took $executionTime ms")
            } else {
                logger.error("Something went wrong")
            }
        }*/

    /**
     * Issue or Update Asset onLedger
     *
     * @param assetMap
     * @param isScanned
     */
    override fun onLedgerAssetCreateUpdate(assetMap: Map<String, AssetDataWrapper>, isScanned: Boolean) {
        logger.info("Inside onLedgerAssetCreateUpdate()...isScanned=$isScanned")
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

    private fun wrapAssetData(assetDataWrapper: AssetDataWrapper): AssetData {
        logger.info("Processing Contract Assets for ${assetDataWrapper.asset.contractAssets}")
        val contractUniqueIds = assetDataWrapper.asset.contractAssets.mapNotNull { ca ->
            contractRepository.findByContractId(ca.contractId!!)?.let { contract ->
                ContractUniqueId(
                    contractNbr = contract.contractNbr!!,
                    contractModifier = contract.contractModifier!!
                )
            }
        }
        return assetDataWrapper.asset.toAssetData(
            isServiceUpdate = assetDataWrapper.isServiceUpdate,
            isContractUpdate = assetDataWrapper.isContractUpdate
        ).copy(contracts = contractUniqueIds)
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
            val dbAsset = assetRepository.findByItemInstanceNoCache(asset?.itemInstance!!)
            asset.contractAssets = dbAsset?.contractAssets?: mutableSetOf()

            when (response.status?.code) {
                StatusCode.SUCCESS.code -> {
                    logger.info("Flow successful for Asset ItemInstanceNbr: ${response.itemInstanceNbr}")
                    asset?.let { updatedOffLedgerAssets.add(prepareOffLedgerAsset(response, it, isScanned)) }
                }

                StatusCode.NOTHING_TO_UPDATE.code -> {
                    logger.info("Flow aborted: ${flowResult.msg}")
                    asset?.let { updatedOffLedgerAssets.add(prepareOffLedgerAsset(response, it, isScanned)) }
                }

                else -> {
                    logger.error("Error for Asset: ${flowResult.msg} ItemInstanceNbr: ${response.itemInstanceNbr}")
                }
            }
        }
        return updatedOffLedgerAssets
    }


    private fun prepareOffLedgerAsset(
        assetResponse: SingleAssetFlowResponse, offLedgerAsset: Asset, isScanned: Boolean
    ): Asset {
        val asset = offLedgerAsset.copy(
            id = assetResponse.assetId.toString(),
            ledgerId = assetResponse.ledgerId!!.toString(),
            requireContract = offLedgerAsset.contractAssets.isEmpty(),
            updatedAt = LocalDateTime.now(),
            scanProcessed = !isScanned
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
                val siteDto = if (!assetState.state.data.siteId.isNullOrBlank()) {
                    siteRepository.findByNcrSiteId(assetState.state.data.siteId!!)?.toSiteDto()
                } else null

                val prevSiteDto = if (!assetState.state.data.previousSiteNbr.isNullOrBlank()) {
                    siteRepository.findByNcrSiteId(assetState.state.data.previousSiteNbr!!)?.toSiteDto()
                } else null
                assetState.state.data.toAssetHistoryDto(
                    assetState.ref.let { it.txhash.toString() + "-" + it.index }, siteDto, prevSiteDto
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
                        entitlements = mutableSetOf(),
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
    ): Page<Asset> {
        val assetIdList = findAssetIdsForFilters(paramMap)

        return if(assetIdList.isEmpty() && (paramMap.contains("serviceTag") || paramMap.contains("siteName") || paramMap.contains("entitlement") || paramMap.contains("hasServiceTag"))) {
            PageImpl(emptyList(), pageable, 0)
        } else {
            assetRepository.findAll(CriteriaSpecBuilderUtil.buildCustomerAssetSpecification(paramMap, assetIdList), pageable)
        }
    }

    private fun findAssetIdsForFilters(paramMap: MutableMap<String, String>): List<String?>{
        val assetIds = mutableListOf<List<String?>>()
        paramMap["serviceTag"]?.let {
            val assetIdListWithServiceTagUpdates = findAssetIdsForServiceTagFilter(paramMap["serviceTag"])
            if(assetIdListWithServiceTagUpdates.isEmpty()) return emptyList()
            assetIds.add(assetIdListWithServiceTagUpdates)
        }
        paramMap["siteName"]?.let {
            val assetIdsWithSiteNameUpdates = findAssetIdsForSiteNameFilter(paramMap["siteName"])
            if(assetIdsWithSiteNameUpdates.isEmpty()) return emptyList()
            assetIds.add(assetIdsWithSiteNameUpdates)
        }
        paramMap["entitlement"]?.let {
            val hasEntitlement = paramMap["entitlement"]?.toBooleanVal()
            val assetIdsWithEntitlementFilter = if(hasEntitlement == true) {
                assetRepository.findAssetsWithEntitlements()
            } else {
                assetRepository.findAssetsWithNoEntitlements()
            }
            if(assetIdsWithEntitlementFilter.isEmpty()) return emptyList()
            assetIds.add(assetIdsWithEntitlementFilter)
        }
        paramMap["hasServiceTag"]?.let {
            var assetIdsWithBlankServiceTag= emptyList<String>()
            if (paramMap["hasServiceTag"]?.toBooleanVal() == false) {
               assetIdsWithBlankServiceTag = findAssetIdsForBlankServiceTagButNoUpdate()
            }
            if(assetIdsWithBlankServiceTag.isEmpty()) return emptyList()
            assetIds.add(assetIdsWithBlankServiceTag)
        }
        if(assetIds.isEmpty()) return emptyList()
        return findConditionalIntersection(assetIds)
    }

    private fun findConditionalIntersection(lists: List<List<String?>>) : List<String?> {
        val nonNullLists = lists.filter { it.isNotEmpty() }
        return when (nonNullLists.size) {
            0 -> emptyList()
            1 -> nonNullLists.first().toSet().toList()
            else -> {
                var intersectionSet = nonNullLists.first().toSet()
                for(i in 1 until nonNullLists.size)
                    intersectionSet = intersectionSet.intersect(nonNullLists[i])
                intersectionSet.toList()
            }
        }
    }

    private fun findAssetIdsForServiceTagFilter(
        serviceTag: String?
    ): List<String?> {
        val serviceTagUpdatesWithExactMatch = serviceTagUpdatesRepository.findByNewServiceTagIgnoreCaseAndStatus(serviceTag, ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync)
        val assetIdListWithServiceTagUpdates = mutableListOf<String?>()
        if (serviceTagUpdatesWithExactMatch.isNotEmpty())
            assetIdListWithServiceTagUpdates.addAll(serviceTagUpdatesWithExactMatch.map { it?.asset?.id })
        val assetsWithExactMatch = assetRepository.findExistingAssetsWithServiceTagWithNoUpdate(serviceTag)
        if (assetsWithExactMatch.isNotEmpty())
            assetIdListWithServiceTagUpdates.addAll(assetsWithExactMatch.map { it.id })
        val serviceTagUpdatesWithPartialMatchList = serviceTagUpdatesRepository.findByNewServiceTagLikeIgnoreCaseAndStatus("%${serviceTag}%", ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync)
        if (serviceTagUpdatesWithPartialMatchList.isNotEmpty()) {
            assetIdListWithServiceTagUpdates.addAll(serviceTagUpdatesWithPartialMatchList.map { it?.asset?.id ?: "" })
        }
        val assetsWithPartialMatchList = assetRepository.findExistingAssetsWithServiceTagLikeWithNoUpdate(serviceTag)
        if (assetsWithPartialMatchList.isNotEmpty()) {
            assetIdListWithServiceTagUpdates.addAll(assetsWithPartialMatchList.map { it.id ?: "" })
        }
        return assetIdListWithServiceTagUpdates
    }

    private fun findAssetIdsForSiteNameFilter(siteName: String?): List<String?> {
        val assetIds = assetRepository.findAssetIdsForSiteName(siteName, SiteNameUpdates.SiteNameUpdateStatus.PendingSync.name)
        return assetIds
    }

    @Transactional
    override fun exportCustomerAssets(
        paramMap: MutableMap<String, String>,
        writer: BufferedWriter
    ) {
        val startTimeStamp = LocalDateTime.now()

        val assetIdList = findAssetIdsForFilters(paramMap)
        val mapList = if(assetIdList.isEmpty() && (paramMap.contains("serviceTag") || paramMap.contains("siteName") || paramMap.contains("entitlement")  || paramMap.contains("hasServiceTag"))) {
            emptyList()
        } else {
            assetRepository.findAll(CriteriaSpecBuilderUtil.buildCustomerAssetSpecification(paramMap, assetIdList))
        }

        val totalTimeTaken = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
        logger.info("Total time taken $totalTimeTaken)")

        val serviceTagUpdates = findServiceTagUpdatesForAssets(
            mapList.mapNotNull { it.id },
            ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync
        )

        val siteIds = buildSet {
            for (item in mapList) {
                item.site?.id.let { add(item.site?.id) }
            }
        }.toList()

        val siteNameUpdates = findSiteNameUpdatesForSites(siteIds, SiteNameUpdates.SiteNameUpdateStatus.PendingSync.name)

        CSVBuilder.convertToCSV(
            mapList.iterator().asSequence().map { it.toCustomerAssetDto(serviceTagUpdates, siteNameUpdates) },
            customerAssetCSVColumns, writer
        )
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
        customerNbr: String?
    ) {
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
        val mapList =  serviceTagUpdatesRepository.findAll(CriteriaSpecBuilderUtil.buildServiceTagUpdatesSpecification(paramMap))

        CSVBuilder.convertToCSV(
            mapList.iterator().asSequence().map { it.toServiceTagUpdateDto() },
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

        CSVBuilder.convertToCSV(
            mapList.iterator().asSequence().map { it.toSiteNameUpdatesDto() },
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

    private fun getContractByContractNbrAndModifier(contractNbr: String, contractModifier: String): ContractDto {
        val flow: FlowHandle<FlowResult<ContractState?>> = ncrRpcConnection.proxy.startFlowDynamic(
            ContractQueryFlows.GetContractByContractNbrAndModifier::class.java, contractNbr, contractModifier
        )

        val flowResult = flow.returnValue.getOrThrow()
        return when (flowResult.code) {
            StatusCode.SUCCESS.code -> {
                flowResult.result!!.toContractDto()
            }

            else -> {
                throw DataIntegrityViolationException("Reason: " + flowResult.code + " Message: " + flowResult.msg)
            }
        }
    }

}

class StubAssetService(
    private val assetRepository: AssetRepository,
    private val siteRepository: SiteRepository,
    private val contractRepository: ContractRepository,
    private val assetClassServiceMapRepository: AssetClassServiceMapRepository,
    private val serviceTagUpdatesRepository: ServiceTagUpdatesRepository,
    private val siteNameUpdatesRepository: SiteNameUpdatesRepository
) : AssetService {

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
        val contractDtos = asset.contractAssets.map {
            val contract = contractRepository.findByContractId(it.contractId!!)
            ContractDto(
                id = it.contractId,
                contractNbr = contract!!.contractNbr,
                contractModifier = contract.contractModifier,
                category = contract.category,
                status = contract.status
            )
        }
        return asset.toAssetDto().copy(contracts = contractDtos)
    }

    override fun listAsset(paramMap: Map<String, String>, pageable: Pageable): Page<Asset> {
        return assetRepository.findAll(CriteriaSpecBuilderUtil.buildAssetSpecification(paramMap), pageable)
    }

    override fun onLedgerAssetCreateUpdate(assetMap: Map<String, AssetDataWrapper>, isScanned: Boolean) {
        assetMap.values.forEach { assetDateWrapper ->
            val modifiedAsset =
                if (assetDateWrapper.asset.locationVerificationStatus == AssetLocationVerificationStatus.Verified)
                    assetDateWrapper.asset.copy(scanLatitude = null, scanLongitude = null) else assetDateWrapper.asset

            val contractUniqueIds = modifiedAsset.contractAssets.map { ca ->
                val c = contractRepository.findByContractId(ca.contractId!!)
                ContractUniqueId(
                    contractNbr = c!!.contractNbr!!,
                    contractModifier = c.contractModifier!!
                )
            }
            val assetData = modifiedAsset.toAssetData(
                isServiceUpdate = assetDateWrapper.isServiceUpdate, isContractUpdate = assetDateWrapper.isContractUpdate
            ).copy(contracts = contractUniqueIds)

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

                val modifiedAssetLatestContract = modifiedAsset.contractAssets.lastOrNull()
                val modifiedAssetContract = if (modifiedAssetLatestContract != null)
                    contractRepository.findByContractId(modifiedAssetLatestContract.contractId!!) else null

                val contractUpdated =
                    assetData.isContractUpdate && (modifiedAssetContract?.let { it.contractNbr + "-" + it.contractModifier } != oldAssetHistoryDto.contracts?.firstOrNull()
                        .let { contractUniqueId ->
                            contractUniqueId?.contractNbr + "-" + contractUniqueId?.contractModifier
                        })

                val serviceUpdated =
                    assetData.isServiceUpdate && !(modifiedAsset.entitlements.map { it.serviceNbr!! }.toList()
                        .distinct() equalsIgnoreOrder oldAssetHistoryDto.services.distinct())

                val ownerUpdated = assetData.customerId != oldAssetHistoryDto.customer?.id
                val otherUpdated = assetData.softwareKeyId != oldAssetHistoryDto.softwareKeyId

                var assetHistoryDto = oldAssetHistoryDto.copy(
                    historyStateId = UUID.randomUUID().toString(),
                    services = if (serviceUpdated) modifiedAsset.entitlements.map { it.serviceNbr!! } else emptyList(),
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

                    if (serviceUpdated) {
                        assetHistoryDto = assetHistoryDto.copy(
                            services = assetData.services.distinct(),
                            addedServices = assetData.services.distinct() - oldAssetHistoryDto.services.toSet(),
                            removedServices = oldAssetHistoryDto.services.distinct() - assetData.services.toSet()
                        )
                    }

                    if (contractUpdated) {
                        assetHistoryDto = assetHistoryDto.copy(
                            contracts = assetData.contracts.distinct(),
                            services = assetData.services.distinct(),
                            addedServices = emptyList(),
                            removedServices = emptyList()
                        )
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
    ): Page<Asset> {
        var assetIdListWithServiceTagUpdates = emptyList<String?>()
        var assetIdsWithSiteNameUpdates = emptyList<String?>()
        if (paramMap["serviceTag"] != null) {
            assetIdListWithServiceTagUpdates = findAssetIdsForServiceTagFilter(paramMap["serviceTag"])
        }
        if (paramMap["siteName"] != null) {
            assetIdsWithSiteNameUpdates = findAssetIdsForSiteNameFilter(paramMap["siteName"])
        }
        var assetIdsWithEntitlementFilter= emptyList<String>()
        if(paramMap["entitlement"] != null) {
            val hasEntitlement = paramMap["entitlement"]?.toBooleanVal()
            assetIdsWithEntitlementFilter = if(hasEntitlement == true) {
                assetRepository.findAssetsWithEntitlements()
            } else {
                assetRepository.findAssetsWithNoEntitlements()
            }
        }
        var assetIdsWithBlankServiceTag= emptyList<String>()
        if (paramMap["hasServiceTag"] != null) {
            if (paramMap["hasServiceTag"]?.toBooleanVal() == false) {
                assetIdsWithBlankServiceTag = findAssetIdsForBlankServiceTagButNoUpdate()
            }
        }

        val assetIdList = findConditionalIntersection(listOf(assetIdListWithServiceTagUpdates, assetIdsWithSiteNameUpdates, assetIdsWithEntitlementFilter, assetIdsWithBlankServiceTag))

        return if(assetIdList.isEmpty() && (paramMap.contains("serviceTag") || paramMap.contains("siteName") || paramMap.contains("entitlement") || paramMap.contains("hasServiceTag"))) {
            PageImpl(emptyList(), pageable, 0)
        } else {
            assetRepository.findAll(CriteriaSpecBuilderUtil.buildCustomerAssetSpecification(paramMap, assetIdList), pageable)
        }
    }

    private fun findConditionalIntersection(lists: List<List<String?>>) : List<String?> {
        val nonNullLists = lists.filter { it.isNotEmpty() }
        return when (nonNullLists.size) {
            0 -> emptyList()
            1 -> nonNullLists.first()
            else -> {
                var intersectionSet = nonNullLists.first().toSet()
                for(i in 1 until nonNullLists.size)
                    intersectionSet = intersectionSet.intersect(nonNullLists[i])
                intersectionSet.toList()
            }
        }
    }

    @Transactional
    override fun exportCustomerAssets(
        paramMap: MutableMap<String, String>,
        writer: BufferedWriter
    ) {
        val startTimeStamp = LocalDateTime.now()

        val assetIdList = findAssetIdsForFilters(paramMap)
        val mapList = if(assetIdList.isEmpty() && (paramMap.contains("serviceTag") || paramMap.contains("siteName") || paramMap.contains("entitlement")  || paramMap.contains("hasServiceTag"))) {
            emptyList()
        } else {
            assetRepository.findAll(CriteriaSpecBuilderUtil.buildCustomerAssetSpecification(paramMap, assetIdList))
        }

        val totalTimeTaken = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
        AssetServiceImpl.Companion.logger.info("Total time taken $totalTimeTaken)")

        val serviceTagUpdates = findServiceTagUpdatesForAssets(
            mapList.mapNotNull { it.id },
            ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync
        )

        val siteIds = buildSet {
            for (item in mapList) {
                item.site?.id.let { add(item.site?.id) }
            }
        }.toList()

        val siteNameUpdates = findSiteNameUpdatesForSites(siteIds, SiteNameUpdates.SiteNameUpdateStatus.PendingSync.name)

        CSVBuilder.convertToCSV(
            mapList.iterator().asSequence().map { it.toCustomerAssetDto(serviceTagUpdates, siteNameUpdates) },
            customerAssetCSVColumns, writer
        )
    }

    private fun findAssetIdsForFilters(paramMap: MutableMap<String, String>): List<String?>{
        val assetIds = mutableListOf<List<String?>>()
        paramMap["serviceTag"]?.let {
            val assetIdListWithServiceTagUpdates = findAssetIdsForServiceTagFilter(paramMap["serviceTag"])
            if(assetIdListWithServiceTagUpdates.isEmpty()) return emptyList()
            assetIds.add(assetIdListWithServiceTagUpdates)
        }
        paramMap["siteName"]?.let {
            val assetIdsWithSiteNameUpdates = findAssetIdsForSiteNameFilter(paramMap["siteName"])
            if(assetIdsWithSiteNameUpdates.isEmpty()) return emptyList()
            assetIds.add(assetIdsWithSiteNameUpdates)
        }
        paramMap["entitlement"]?.let {
            val hasEntitlement = paramMap["entitlement"]?.toBooleanVal()
            val assetIdsWithEntitlementFilter = if(hasEntitlement == true) {
                assetRepository.findAssetsWithEntitlements()
            } else {
                assetRepository.findAssetsWithNoEntitlements()
            }
            if(assetIdsWithEntitlementFilter.isEmpty()) return emptyList()
            assetIds.add(assetIdsWithEntitlementFilter)
        }
        paramMap["hasServiceTag"]?.let {
            var assetIdsWithBlankServiceTag= emptyList<String>()
            if (paramMap["hasServiceTag"]?.toBooleanVal() == false) {
                assetIdsWithBlankServiceTag = findAssetIdsForBlankServiceTagButNoUpdate()
            }
            if(assetIdsWithBlankServiceTag.isEmpty()) return emptyList()
            assetIds.add(assetIdsWithBlankServiceTag)
        }
        if(assetIds.isEmpty()) return emptyList()
        return findConditionalIntersection(assetIds)
    }


    private fun findAssetIdsForServiceTagFilter(
        serviceTag: String?
    ): List<String?> {
        val serviceTagUpdatesWithExactMatch = serviceTagUpdatesRepository.findByNewServiceTagIgnoreCaseAndStatus(serviceTag, ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync)
        val assetIdListWithServiceTagUpdates = mutableListOf<String?>()
        if (serviceTagUpdatesWithExactMatch.isNotEmpty())
            assetIdListWithServiceTagUpdates.addAll(serviceTagUpdatesWithExactMatch.map { it?.asset?.id })
        val assetsWithExactMatch = assetRepository.findExistingAssetsWithServiceTagWithNoUpdate(serviceTag)
        if (assetsWithExactMatch.isNotEmpty())
            assetIdListWithServiceTagUpdates.addAll(assetsWithExactMatch.map { it.id })
        val serviceTagUpdatesWithPartialMatchList = serviceTagUpdatesRepository.findByNewServiceTagLikeIgnoreCaseAndStatus("%${serviceTag}%", ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync)
        if (serviceTagUpdatesWithPartialMatchList.isNotEmpty()) {
            assetIdListWithServiceTagUpdates.addAll(serviceTagUpdatesWithPartialMatchList.map { it?.asset?.id ?: "" })
        }
        val assetsWithPartialMatchList = assetRepository.findExistingAssetsWithServiceTagLikeWithNoUpdate(serviceTag)
        if (assetsWithPartialMatchList.isNotEmpty()) {
            assetIdListWithServiceTagUpdates.addAll(assetsWithPartialMatchList.map { it.id ?: "" })
        }
        return assetIdListWithServiceTagUpdates
    }

    private fun findAssetIdsForSiteNameFilter(siteName: String?): List<String?> {
        val assetIds = assetRepository.findAssetIdsForSiteName(
            siteName,
            SiteNameUpdates.SiteNameUpdateStatus.PendingSync.name
        )
        return assetIds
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

        CSVBuilder.convertToCSV(
            mapList.iterator().asSequence().map { it.toServiceTagUpdateDto() },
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

        CSVBuilder.convertToCSV(
            mapList.iterator().asSequence().map { it.toSiteNameUpdatesDto() },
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
