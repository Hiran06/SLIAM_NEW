package com.r3.ncr.api.service

import com.r3.ncr.api.client.dto.*
import com.r3.ncr.api.dto.*
import com.r3.ncr.api.extensions.isNullOrEmpty
import com.r3.ncr.api.model.*
import com.r3.ncr.api.model.enum.SiteStatus
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.asset.*
import com.r3.ncr.cordapp.flows.equalsIgnoreOrder
import com.r3.ncr.cordapp.flows.query.AssetQueryFlows
import com.r3.ncr.cordapp.flows.query.ContractQueryFlows
import com.r3.ncr.cordapp.flows.toBooleanVal
import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.states.contract.ContractState
import com.r3.ncr.cordapp.util.Parties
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
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.*

interface AssetService {

    fun proposeAssetIssuance(assetDto: AssetDto, createdBy: String, isCustomerInitiated: Boolean): AssetIdentifier?
    fun proposeAssetUpdate(
        assetId: String, modifiedAssetDto: AssetDto, proposedBy: String, isCustomerInitiated: Boolean
    ): String

    fun proposeAssetRetirement(assetId: String, updatedBy: String, isCustomerInitiated: Boolean): String
    fun getAssetById(assetId: String): AssetDto
    fun getAssetProposalByProposalId(
        assetId: String, proposalId: String, isCustomerInitiated: Boolean
    ): AssetProposalDto

    fun listAsset(paramMap: Map<String, String>, pageable: Pageable): Page<Asset>
    fun listProposal(
        assetId: String,
        customerId: String?,
        proposalStatus: AssetProposalStatus? = AssetProposalStatus.Proposed,
        action: AssetProposalAction?,
        isCustomerActioned: Boolean
    ): List<AssetProposalDto>?

    fun acceptAssetProposal(
        assetId: String, proposalId: String, updatedBy: String, isCustomerInitiated: Boolean
    ): String

    fun rejectAssetProposal(
        assetId: String, proposalId: String, updatedBy: String, rejectionReason: String?, isCustomerInitiated: Boolean
    ): String

    fun onLedgerAssetCreateUpdate(assetMap: Map<String, AssetDataWrapper>, isScanned: Boolean = false)

    fun listHistoryByAssetIdAndFilter(
        assetId: String, filterMap: Map<String, String>, pageable: Pageable
    ): Page<AssetHistoryDto>

    fun updateLocation(assetId: String, locationUpdateData: LocationUpdateData)
    fun manageUpdateFrozenFlag(assetId: String, frozenStatus: Boolean)

    fun listAssetClassServices(paramMap: Map<String, String>, pageable: Pageable): Page<AssetClassServiceMap>

    fun getConsolidatedServicesByAssetIds(assetIds: List<String>): List<String>

    fun refreshContractAssetAndServices(contractId: String, itemInstances: Set<String>, updatedBy: String)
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

class AssetServiceImpl(
    private val assetRepository: AssetRepository,
    private val customerRepository: CustomerRepository,
    private val contractRepository: ContractRepository,
    private val contractAssetsRepository: ContractAssetsRepository,
    private val entitlementRepository: EntitlementRepository,
    private val siteRepository: SiteRepository,
    private val assetClassServiceMapRepository: AssetClassServiceMapRepository,
    private val ncrRpcConnection: CordaRPCConnection,
    private val customerRpcConnection: CordaRPCConnection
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

    override fun proposeAssetIssuance(
        assetDto: AssetDto, createdBy: String, isCustomerInitiated: Boolean
    ): AssetIdentifier? {
        logger.info("inside proposeAssetIssuance()")
        if (assetRepository.findByItemInstance(assetDto.itemInstance!!) != null) {
            throw DataIntegrityViolationException("Asset either exists or marked deleted for ItemInstance Nbr ${assetDto.itemInstance}")
        }

        if (assetDto.site != null) {
            isValidCustomerSite(assetDto.site.id!!, assetDto.customer?.id!!)
        }

        val assetId = UUID.randomUUID()
        val modifiedAsset =
            assetDto.toModel(createdBy).copy(id = assetId.toString(), status = AssetStatus.PendingApproval)
        val contractUniqueIds = modifiedAsset.contractAssets.map { ca->
            val c = contractRepository.findByContractId(ca.contractId!!)
            ContractUniqueId(
                contractNbr = c!!.contractNbr!!,
                contractModifier = c.contractModifier!!
            )
        }
        val nodeRpcConnection = getNodeRpcConnection(isCustomerInitiated)
        val flow: FlowHandle<FlowResult<AssetIdentifier>> = nodeRpcConnection.proxy.startFlowDynamic(
            ProposeAssetIssuanceFlow.Initiator::class.java, modifiedAsset.toAssetData().copy(contracts = contractUniqueIds)
        )
        // Wait for the flow to complete
        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code) {
            assetRepository.save(modifiedAsset)
            assetRepository.setLedgerId(
                assetId = assetId.toString(), ledgerId = flow.returnValue.get().result?.ledgerId.toString()
            )
            flowResult.result
        } else {
            throw DataIntegrityViolationException(
                "Reason: Code- " + flowResult.code + " Message- " + flowResult.msg, flowResult.e!!
            )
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
        val nodeRpcConnection = getNodeRpcConnection()
        val flow: FlowHandle<FlowResult<AssetState?>> = nodeRpcConnection.proxy.startFlowDynamic(
            AssetQueryFlows.GetAssetById::class.java, assetId
        )

        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code && flowResult.result != null) {
            val assetDto = flowResult.result!!.toAssetDto()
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
            val updatedServices = assetDto.services.map { getUpdatedEntitlement (it.serviceNbr!!, assetId, it) }
            if (assetOpt.isPresent) {
                val asset = assetOpt.get()

                assetDto.copy(customer = customer?.toCustomerDto(),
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
            } else assetDto.copy (services = updatedServices)
        } else {
            throw DataIntegrityViolationException(
                "Reason: Code- " + flowResult.code + " Message- " + flowResult.msg, flowResult.e
            )
        }
    }

    private fun getUpdatedEntitlement(serviceNbr: String, assetId: String, original: EntitlementDto): EntitlementDto {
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
    }

    override fun getAssetProposalByProposalId(
        assetId: String, proposalId: String, isCustomerInitiated: Boolean
    ): AssetProposalDto {
        val nodeRpcConnection = getNodeRpcConnection(isCustomerInitiated)
        val flow: FlowHandle<FlowResult<AssetProposalState>> =
            nodeRpcConnection.proxy.startFlowDynamic(AssetQueryFlows.GetProposalByProposalId::class.java)

        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code) {
            flowResult.result!!.toDto()
        } else {
            throw DataIntegrityViolationException(
                "Reason: Code- " + flowResult.code + " Message- " + flowResult.msg, flowResult.e!!
            )
        }
    }

    override fun listAsset(paramMap: Map<String, String>, pageable: Pageable): Page<Asset> {
        return assetRepository.findAll(CriteriaSpecBuilderUtil.buildAssetSpecification(paramMap), pageable)
    }

    override fun proposeAssetUpdate(
        assetId: String, modifiedAssetDto: AssetDto, proposedBy: String, isCustomerInitiated: Boolean
    ): String {
        logger.info("inside proposeAssetUpdate()")
        assetRepository.findById(assetId).orElseThrow {
            error("Asset Id:$assetId  does not exist")
        }

        if (modifiedAssetDto.site != null && modifiedAssetDto.customer != null && !modifiedAssetDto.site.id.isNullOrBlank() && !modifiedAssetDto.customer.id.isNullOrBlank()) {
            isValidCustomerSite(modifiedAssetDto.site.id!!, modifiedAssetDto.customer.id!!)
        }

        val nodeRpcConnection = getNodeRpcConnection(isCustomerInitiated)
        val flow: FlowHandle<FlowResult<UUID>> = nodeRpcConnection.proxy.startFlowDynamic(
            ProposeAssetUpdateFlow.Initiator::class.java, modifiedAssetDto.toAssetUpdateData(assetId)
        )
        // Wait for the flow to complete
        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code) {
            assetRepository.updateStatus(assetId, AssetStatus.PendingApproval)
            flowResult.result.toString()
        } else {
            throw DataIntegrityViolationException(
                "Reason: Code- " + flowResult.code + " Message- " + flowResult.msg, flowResult.e!!
            )
        }
    }

    override fun listProposal(
        assetId: String,
        customerId: String?,
        proposalStatus: AssetProposalStatus?,
        action: AssetProposalAction?,
        isCustomerActioned: Boolean
    ): List<AssetProposalDto>? {
        val nodeRpcConnection = getNodeRpcConnection(isCustomerActioned)

        val flow: FlowHandle<FlowResult<List<AssetProposalState>?>> = nodeRpcConnection.proxy.startFlowDynamic(
            AssetQueryFlows.GetOpenProposalsByAssetIdAndCustomerIdAndAction::class.java, assetId, customerId, action
        )
        // Wait for the flow to complete
        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code) {
            flowResult.result?.map { it.toDto() }
        } else {
            throw DataIntegrityViolationException(
                "Reason: Code- " + flowResult.code + " Message- " + flowResult.msg, flowResult.e!!
            )
        }

    }

    override fun acceptAssetProposal(
        assetId: String, proposalId: String, updatedBy: String, isCustomerInitiated: Boolean
    ): String {
        logger.info("inside acceptAssetProposal()")
        val nodeRpcConnection = getNodeRpcConnection(isCustomerInitiated)
        val flow: FlowHandle<FlowResult<AssetProposalResponse>> = nodeRpcConnection.proxy.startFlowDynamic(
            AcceptAssetProposalFlow.Initiator::class.java, proposalId
        )

        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code) {
            logger.info("Asset Proposal Updated. AssetId: $assetId & proposalId: $proposalId")
            val assetAcceptResponse: AssetProposalResponse = flowResult.result!!
            val updatedAsset: AssetState = assetAcceptResponse.updatedAsset
            val asset = assetRepository.getOne(updatedAsset.assetId.toString())
            when (assetAcceptResponse.proposalAction) {
                AssetProposalAction.ISSUE -> {
                    assetRepository.save(
                        asset.copy(
                            status = updatedAsset.status, updatedBy = updatedBy, updatedAt = LocalDateTime.now()
                        )
                    )
                }

                AssetProposalAction.UPDATE -> {
                    assetRepository.save(
                        asset.copy(
                            site = if (updatedAsset.siteId != null) Site(updatedAsset.siteId.toString()) else null,
                            softwareKeyId = updatedAsset.softwareKeyId ?: asset.manufacturer,
                            status = updatedAsset.status,
                            atDestination = updatedAsset.atDestination,
                            updatedBy = updatedBy,
                            updatedAt = LocalDateTime.now(),
                            scanLatitude = if (updatedAsset.siteId != null) null else asset.scanLatitude,
                            scanLongitude = if (updatedAsset.siteId != null) null else asset.scanLongitude
                        )
                    )
                }

                AssetProposalAction.RETIRE -> {
                    assetRepository.save(
                        asset.copy(
                            status = updatedAsset.status,
                            isretired = true,
                            updatedBy = updatedBy,
                            updatedAt = LocalDateTime.now()
                        )
                    )
                }

                else -> {}
            }
            flowResult.code.toString()
        } else {
            throw DataIntegrityViolationException(
                "Reason: Code- " + flowResult.code + " Message- " + flowResult.msg, flowResult.e!!
            )
        }
    }

    override fun rejectAssetProposal(
        assetId: String, proposalId: String, updatedBy: String, rejectionReason: String?, isCustomerInitiated: Boolean
    ): String {
        logger.info("inside rejectAssetProposal()")
        val nodeRpcConnection = getNodeRpcConnection(isCustomerInitiated)
        val flow: FlowHandle<FlowResult<AssetProposalResponse>> = nodeRpcConnection.proxy.startFlowDynamic(
            RejectAssetProposalFlow.Initiator::class.java, proposalId, rejectionReason, updatedBy
        )
        // Wait for the flow to complete
        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code) {
            val proposalResponse: AssetProposalResponse? = flowResult.result
            if (proposalResponse != null) {
                if (proposalResponse.proposalAction != AssetProposalAction.ISSUE) {
                    assetRepository.updateStatus(assetId, proposalResponse.updatedAsset.status)
                } else {
                    //TO Delete the Asset if Asset Issuance Proposal rejected
                    assetRepository.deleteAsset(assetId)
                    assetRepository.deleteById(assetId)
                    assetRepository.flush()
                }
            }
            flowResult.code.toString()
        } else {
            throw DataIntegrityViolationException(
                "Reason: Code- " + flowResult.code + " Message- " + flowResult.msg, flowResult.e!!
            )
        }
    }

    override fun proposeAssetRetirement(assetId: String, updatedBy: String, isCustomerInitiated: Boolean): String {
        logger.info("inside proposeAssetRetirement()")
        assetRepository.findById(assetId).orElseThrow {
            error("Asset Id:$assetId  does not exist")
        }
        val nodeRpcConnection = getNodeRpcConnection(isCustomerInitiated)
        val flow: FlowHandle<FlowResult<UUID>> =
            nodeRpcConnection.proxy.startFlowDynamic(ProposeAssetRetireFlow.Initiator::class.java, assetId, updatedBy)
        // Wait for the flow to complete
        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code) {
            assetRepository.updateStatus(assetId, AssetStatus.PendingApproval)
            flowResult.result.toString()
        } else {
            throw DataIntegrityViolationException(
                "Reason: Code- " + flowResult.code + " Message- " + flowResult.msg, flowResult.e!!
            )
        }
    }

    override fun onLedgerAssetCreateUpdate(assetMap: Map<String, AssetDataWrapper>, isScanned: Boolean) {
        logger.debug("Inside onLedgerAssetCreateUpdate()")
        val flow: FlowHandle<FlowResult<List<SingleAssetFlowResponse>>> =
            ncrRpcConnection.proxy.startFlowDynamic(AssetIssueUpdateFlow.Initiator::class.java, assetMap.values.map {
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
        val assetResponseList = flowResult.result
        if (!assetResponseList.isNullOrEmpty()) {
            val updatedOffLedgerAssets = mutableListOf<Asset>()
            assetResponseList!!.forEach { singleAssetFlowResponse ->
                val assetDataWrap = assetMap[singleAssetFlowResponse.itemInstanceNbr]

                when (singleAssetFlowResponse.status?.code) {
                    StatusCode.SUCCESS.code -> {
                        logger.debug("Flow successful for Asset ItemInstanceNbr: ${singleAssetFlowResponse.itemInstanceNbr}")
                        updatedOffLedgerAssets.add(
                            prepareOffLedgerAsset(
                                singleAssetFlowResponse, assetDataWrap!!.asset, isScanned
                            )
                        )
                    }

                    StatusCode.NOTHING_TO_UPDATE.code -> {
                        logger.debug("Flow aborted: ${flowResult.msg}")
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
            logger.info("onLedgerAssetCreateUpdate() successful")
        } else {
            logger.error("Something went wrong")
        }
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
        val flow: FlowHandle<FlowResult<Vault.Page<AssetState>>> = ncrRpcConnection.proxy.startFlowDynamic(
            AssetQueryFlows.ListActivityHistoryByAsset::class.java,
            assetId,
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

    override fun updateLocation(assetId: String, locationUpdateData: LocationUpdateData) {
        val assetOptional: Optional<Asset> = assetRepository.findById(assetId)
        if (assetOptional.isPresent) {
            val modifiedAsset = assetOptional.get().copy(
                site = locationUpdateData.newSite,
                autoMoved = locationUpdateData.autoMoved ?: assetOptional.get().autoMoved,
                updatedBy = locationUpdateData.modifiedBy,
                lastScannedTimeStamp = locationUpdateData.scanTimeStamp,
                locationVerificationStatus = locationUpdateData.locationVerificationStatus,
                scanLatitude = locationUpdateData.scanLatitude,
                scanLongitude = locationUpdateData.scanLongitude,
                newLocationScan = false,
                previousSiteNbr = assetOptional.get().site?.ncrSiteId,
                previousCustomerNbr = assetOptional.get().customer?.customerNbr
            )
            onLedgerAssetCreateUpdate(
                mapOf(
                    Pair(
                        modifiedAsset.itemInstance!!, AssetDataWrapper(
                            asset = modifiedAsset, isServiceUpdate = false, isContractUpdate = false
                        )
                    )
                )
            )
        } else {
            throw DataIntegrityViolationException("No Such asset exists $assetId")
        }
    }

    override fun manageUpdateFrozenFlag(assetId: String, frozenStatus: Boolean) {
        assetRepository.updateFrozenStatus(assetId, frozenStatus)
    }

    override fun listAssetClassServices(paramMap: Map<String, String>, pageable: Pageable): Page<AssetClassServiceMap> {
        return assetClassServiceMapRepository.findAll(
            CriteriaSpecBuilderUtil.buildAssetClassServiceSpecification(
                paramMap
            ), pageable
        )
    }

    override fun getConsolidatedServicesByAssetIds(assetIds: List<String>): List<String> {
        val flow: FlowHandle<FlowResult<List<String>>> = ncrRpcConnection.proxy.startFlowDynamic(
            AssetQueryFlows.ConsolidateServiceByAssetIds::class.java, assetIds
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
    private val assetClassServiceMapRepository: AssetClassServiceMapRepository
) : AssetService {

    companion object {
        val logger: Logger = LoggerFactory.getLogger(StubAssetService::class.java)
    }

    private val assetHistoryMap: MutableMap<UUID, MutableList<AssetHistoryDto>> = HashMap()
    private val assetUpdateProposals: MutableMap<UUID, MutableList<AssetProposalDto>> = HashMap()

    override fun proposeAssetIssuance(
        assetDto: AssetDto, createdBy: String, isCustomerInitiated: Boolean
    ): AssetIdentifier {
        if (assetRepository.findByItemInstance(assetDto.itemInstance!!) != null) {
            throw DataIntegrityViolationException("Asset either exists or marked deleted for ItemInstance Nbr ${assetDto.itemInstance}")
        }

        if (assetDto.site != null) {
            isValidCustomerSite(assetDto.site.id!!, assetDto.customer?.id!!)
        }

        val assetId = UUID.randomUUID()
        assetRepository.save(
            assetDto.toModel(createdBy).copy(
                id = assetId.toString(), status = AssetStatus.PendingApproval
            )
        )

        val assetHistoryDto = AssetHistoryDto(
            historyStateId = UUID.randomUUID().toString(),
            services = assetDto.services.map { it.serviceNbr!! },
            actionOwner = (if (isCustomerInitiated) Parties.CLIENT else Parties.NCR).getX500Name().toString(),
            status = AssetStatus.PendingApproval,
            updatedAt = LocalDateTime.now(),
            contracts = null,
            atDestination = false,
            site = assetDto.site,
            customer = assetDto.customer,
            softwareKeyId = assetDto.softwareKeyId,
            evolvedBy = assetDto.updatedBy!!
        )
        addToHistory(assetId, assetHistoryDto)

        val proposalId = UUID.randomUUID()
        val assetProposalDto = AssetProposalDto(
            proposalId = proposalId.toString(),
            status = AssetProposalStatus.Proposed,
            action = AssetProposalAction.ISSUE,
            services = assetDto.services.map { it.serviceNbr!! }.toList(),
            contracts = emptyList(),
            actionOwner = (if (isCustomerInitiated) Parties.CLIENT else Parties.NCR).getX500Name(),
            atDestination = assetDto.atDestination,
            updatedAt = LocalDateTime.now(),
            evolvedBy = assetDto.updatedBy,
            assetId = assetId.toString(),
            createdAt = LocalDateTime.now(),
            retired = assetDto.retired,
            site = if (assetDto.site?.id != null) SiteDto(assetDto.site.id) else null,
            customer = if (assetDto.customer?.id != null) CustomerDto(id = assetDto.customer.id) else null,
            softwareKeyId = assetDto.softwareKeyId
        )
        assetProposalDto.activityHistory.add(assetProposalDto.toAssetProposalActivity())
        assetUpdateProposals[assetId] = mutableListOf(assetProposalDto)
        val ledgerUUID = UUID.randomUUID()
        assetRepository.setLedgerId(assetId = assetId.toString(), ledgerId = ledgerUUID.toString())
        return AssetIdentifier(assetId, ledgerUUID, AssetStatus.PendingApproval, proposalId)
    }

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

    override fun proposeAssetUpdate(
        assetId: String, modifiedAssetDto: AssetDto, proposedBy: String, isCustomerInitiated: Boolean
    ): String {
        val asset = assetRepository.findById(assetId).orElseThrow {
            error("Asset Id:$assetId  does not exist")
        }

        if (asset.customer == null || modifiedAssetDto.customer == null) {
            throw DataIntegrityViolationException("NO_CUSTOMER_ASSIGNED")
        }

        if (modifiedAssetDto.site != null && !modifiedAssetDto.site.id.isNullOrBlank() && !modifiedAssetDto.customer.id.isNullOrBlank()) {
            isValidCustomerSite(modifiedAssetDto.site.id!!, modifiedAssetDto.customer.id!!)
        }

        val serviceUpdated = !(asset.entitlements.map { it.serviceNbr }
            .toList() equalsIgnoreOrder modifiedAssetDto.services.map { it.serviceCategory }.toList())
        val contractUpdated =
            if (modifiedAssetDto.contracts.isNotEmpty()) {
                modifiedAssetDto.contracts.map { it.id }.toSet() == asset.contractAssets.map { it.contractId }.toSet()
            } else false

        val updateProposalId = UUID.randomUUID().toString()
        val assetProposal = AssetProposalDto(proposalId = updateProposalId,
            assetId = assetId,
            services = if (serviceUpdated) modifiedAssetDto.services.mapNotNull { it.serviceNbr } else emptyList(),
            actionOwner = (if (isCustomerInitiated) Parties.CLIENT else Parties.NCR).getX500Name(),
            status = AssetProposalStatus.Proposed,
            atDestination = if (asset.atDestination != modifiedAssetDto.atDestination) modifiedAssetDto.atDestination else false,
            site = if (!modifiedAssetDto.site?.id.isNullOrBlank() && asset.site?.id != modifiedAssetDto.site?.id) modifiedAssetDto.site else null,
            customer = if (!isCustomerInitiated && !modifiedAssetDto.customer.id.isNullOrBlank() && (modifiedAssetDto.customer.id != asset.customer.id)) modifiedAssetDto.customer else asset.customer.toCustomerDto(),
            softwareKeyId = if (modifiedAssetDto.softwareKeyId != asset.softwareKeyId) modifiedAssetDto.softwareKeyId else null,
            retired = if (asset.isretired != modifiedAssetDto.retired) modifiedAssetDto.retired else asset.isretired,
            contracts = if (contractUpdated) modifiedAssetDto.contracts.map {
                ContractUniqueId(
                    contractNbr = it.contractNbr!!, contractModifier = it.contractModifier!!
                )
            } else emptyList(),
            action = AssetProposalAction.UPDATE,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
            evolvedBy = proposedBy)
        assetProposal.activityHistory.add(assetProposal.toAssetProposalActivity())
        val proposalList = assetUpdateProposals[UUID.fromString(assetId)] ?: mutableListOf()
        proposalList.add(assetProposal)
        assetUpdateProposals[UUID.fromString(assetId)] = proposalList
        assetRepository.updateStatus(assetId, AssetStatus.PendingApproval)
        return updateProposalId
    }

    override fun proposeAssetRetirement(assetId: String, updatedBy: String, isCustomerInitiated: Boolean): String {
        assetRepository.findById(assetId).orElseThrow {
            error("Asset Id:$assetId  does not exist")
        }
        val preProposalList: MutableList<AssetProposalDto>? = assetUpdateProposals[UUID.fromString(assetId)]
        return if (preProposalList.isNullOrEmpty()) {
            val updateProposalId = UUID.randomUUID().toString()
            val assetProposal = AssetProposalDto(
                proposalId = updateProposalId,
                retired = true,
                createdAt = LocalDateTime.now(),
                action = AssetProposalAction.RETIRE,
                assetId = assetId,
                updatedAt = LocalDateTime.now(),
                actionOwner = (if (isCustomerInitiated) Parties.CLIENT else Parties.NCR).getX500Name(),
                customer = null,
                site = null,
                softwareKeyId = null,
                status = AssetProposalStatus.Proposed,
                evolvedBy = updatedBy
            )
            assetProposal.activityHistory.add(assetProposal.toAssetProposalActivity())
            val proposalList = assetUpdateProposals[UUID.fromString(assetId)] ?: mutableListOf()
            proposalList.add(assetProposal)
            assetUpdateProposals[UUID.fromString(assetId)] = mutableListOf(assetProposal)
            updateProposalId
        } else {
            throw DataIntegrityViolationException("Still, ${preProposalList?.size} proposals are open for action ")
        }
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
    override fun getAssetProposalByProposalId(
        assetId: String, proposalId: String, isCustomerInitiated: Boolean
    ): AssetProposalDto {
        val proposalList: MutableList<AssetProposalDto>? = assetUpdateProposals[UUID.fromString(assetId)]
        return proposalList?.first { it.proposalId == proposalId }!!
    }

    override fun listAsset(paramMap: Map<String, String>, pageable: Pageable): Page<Asset> {
        return assetRepository.findAll(CriteriaSpecBuilderUtil.buildAssetSpecification(paramMap), pageable)
    }

    override fun listProposal(
        assetId: String,
        customerId: String?,
        proposalStatus: AssetProposalStatus?,
        action: AssetProposalAction?,
        isCustomerActioned: Boolean
    ): List<AssetProposalDto> {
        var proposals = assetUpdateProposals[UUID.fromString(assetId)] ?: listOf<AssetProposalDto>()

        if (proposalStatus != null) {
            proposals = proposals.filter { it.status == proposalStatus }
        }
        logger.info("Total Open Proposal Count: ${proposals.size}")

        if (customerId != null) {
            proposals = proposals.filter { it.customer?.id == customerId }
        }

        proposals = if (action != null) {
            proposals.filter { it.action == action }
        } else {
            proposals
        }

        proposals = if (isCustomerActioned) {
            proposals.filter { it.actionOwner == Parties.NCR.getX500Name() }
        } else {
            proposals.filter { it.actionOwner == Parties.CLIENT.getX500Name() }
        }
        return proposals
    }

    override fun acceptAssetProposal(
        assetId: String, proposalId: String, updatedBy: String, isCustomerInitiated: Boolean
    ): String {

        val proposalList: MutableList<AssetProposalDto>? = assetUpdateProposals[UUID.fromString(assetId)]

        val pendingProposals = (proposalList ?: emptyList<AssetProposalDto>()).filter {
            it.status == AssetProposalStatus.Proposed && it.proposalId != proposalId
        }

        logger.info("Pending Proposal Count: ${pendingProposals.size}")
        val proposal = proposalList?.first { it.proposalId == proposalId }

        if (isCustomerInitiated && proposal?.actionOwner == Parties.CLIENT.getX500Name()) {
            throw DataIntegrityViolationException("Only the CounterParty: " + Parties.NCR.partyName + " can take an action")
        } else if (!isCustomerInitiated && proposal?.actionOwner == Parties.NCR.getX500Name()) {
            throw DataIntegrityViolationException("Only the CounterParty: " + Parties.CLIENT.partyName + " can take an action")
        }

        if (proposalList != null && proposal != null) {
            if (proposalList.size > 1 && proposal.action == AssetProposalAction.RETIRE) {
                throw DataIntegrityViolationException("Still, ${proposalList.size} proposals are open for action ")
            }

            if (proposal.status == AssetProposalStatus.Proposed) {
                val asset = assetRepository.getOne(assetId)

                if (proposal.site != null) {
                    isValidCustomerSite(proposal.site.id!!, asset.customer?.id!!)
                }

                val locationUpdated =
                    asset.site?.id != proposal.site?.id || asset.atDestination != proposal.atDestination
                //val contractUpdated = !(asset.contracts.map{it.contractNbr}.toList() equalsIgnoreOrder proposal.contracts)
                val serviceUpdated =
                    !(asset.entitlements.map { it.serviceNbr }.toList() equalsIgnoreOrder proposal.services)
                val ownerUpdated = asset.customer?.id != proposal.customer?.id

                when (proposal.action) {
                    AssetProposalAction.ISSUE -> assetRepository.save(
                        asset.copy(
                            status = if (pendingProposals.isNotEmpty()) AssetStatus.PendingApproval else AssetStatus.Initialized,
                            updatedBy = updatedBy,
                            updatedAt = LocalDateTime.now()
                        )
                    )

                    AssetProposalAction.UPDATE -> assetRepository.save(
                        asset.copy(
                            site = if (proposal.site != null) Site(proposal.site.id) else asset.site,
                            softwareKeyId = proposal.softwareKeyId ?: asset.softwareKeyId,
                            status = if (pendingProposals.isNotEmpty()) AssetStatus.PendingApproval else AssetStatus.Updated,
                            atDestination = proposal.atDestination,
                            entitlements = if (serviceUpdated) proposal.services.map {
                                Entitlement(
                                    serviceNbr = it, assetId = asset.id
                                )
                            }.toMutableSet() else asset.entitlements,
                            updatedBy = updatedBy,
                            updatedAt = LocalDateTime.now(),
                            scanLatitude = null,
                            scanLongitude = null
                        )
                    )

                    AssetProposalAction.RETIRE -> {
                        if (proposal.retired) {
                            assetRepository.save(
                                asset.copy(
                                    status = if (pendingProposals.isNotEmpty()) AssetStatus.PendingApproval else AssetStatus.Updated,
                                    isretired = true,
                                    updatedBy = updatedBy,
                                    updatedAt = LocalDateTime.now()
                                )
                            )
                        }
                    }

                    else -> {}
                }
                val assetProposal = proposal.copy(status = AssetProposalStatus.Accepted)
                assetProposal.activityHistory.add(assetProposal.toAssetProposalActivity())

                assetUpdateProposals[UUID.fromString(assetId)] =
                    proposalList.filter { it.proposalId != proposalId }.plus(assetProposal).toMutableList()

                val assetUpdated = assetRepository.getOne(assetId)
                val assetHistoryDto = AssetHistoryDto(
                    historyStateId = UUID.randomUUID().toString(),
                    services = if (serviceUpdated) proposal.services else emptyList(),
                    actionOwner = (if (isCustomerInitiated) Parties.CLIENT else Parties.NCR).getX500Name().toString(),
                    status = assetUpdated.status!!,
                    updatedAt = LocalDateTime.now(),
                    //contracts = if(contractUpdated) proposal.contracts else null,
                    atDestination = proposal.atDestination,
                    site = if (locationUpdated) proposal.site else null,
                    customer = if (ownerUpdated) proposal.customer else null,
                    softwareKeyId = proposal.softwareKeyId,
                    locationUpdated = locationUpdated,
                    //contractUpdated = contractUpdated,
                    serviceUpdated = serviceUpdated,
                    ownerUpdated = ownerUpdated,
                    evolvedBy = updatedBy
                )
                addToHistory(UUID.fromString(assetId), assetHistoryDto)
            } else {
                throw DataIntegrityViolationException("Proposal not in valid status. Current Status: " + proposal.status)
            }
        }
        return StatusCode.SUCCESS.code.toString()
    }

    override fun rejectAssetProposal(
        assetId: String, proposalId: String, updatedBy: String, rejectionReason: String?, isCustomerInitiated: Boolean
    ): String {
        val proposalList: MutableList<AssetProposalDto>? = assetUpdateProposals[UUID.fromString(assetId)]
        val proposal = proposalList?.first { it.proposalId == proposalId }

        if (isCustomerInitiated && proposal?.actionOwner == Parties.CLIENT.getX500Name()) {
            throw DataIntegrityViolationException("Only the CounterParty: " + Parties.NCR.partyName + " can take an action")
        } else if (!isCustomerInitiated && proposal?.actionOwner == Parties.NCR.getX500Name()) {
            throw DataIntegrityViolationException("Only the CounterParty: " + Parties.CLIENT.partyName + " can take an action")
        }

        val pendingProposals = (proposalList ?: emptyList<AssetProposalDto>()).filter {
            it.status == AssetProposalStatus.Proposed && it.proposalId != proposalId
        }
        logger.info("Pending Proposal Count: ${pendingProposals.size}")

        if (proposal?.status == AssetProposalStatus.Proposed) {
            val assetProposal = proposal.copy(status = AssetProposalStatus.Rejected, rejectionReason = rejectionReason)
            assetProposal.activityHistory.add(assetProposal.toAssetProposalActivity())

            assetUpdateProposals[UUID.fromString(assetId)] =
                proposalList.filter { it.proposalId != proposalId }.toMutableList().plus(assetProposal).toMutableList()
        } else {
            throw DataIntegrityViolationException("proposal not in valid status. Current Status: " + proposal?.status)
        }

        if (pendingProposals.isEmpty()) {
            assetRepository.updateStatus(assetId, AssetStatus.Updated)
        }
        return StatusCode.SUCCESS.code.toString()
    }

    override fun onLedgerAssetCreateUpdate(assetMap: Map<String, AssetDataWrapper>, isScanned: Boolean) {
        assetMap.values.forEach { assetDateWrapper ->
            val modifiedAsset =
                if (assetDateWrapper.asset.locationVerificationStatus == AssetLocationVerificationStatus.Verified)
                    assetDateWrapper.asset.copy(scanLatitude = null, scanLongitude = null) else assetDateWrapper.asset

            val contractUniqueIds = modifiedAsset.contractAssets.map { ca->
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

                var assetHistoryDto = oldAssetHistoryDto.copy(historyStateId = UUID.randomUUID().toString(),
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
            assetRepository.save(modifiedAsset.copy(id = assetId, status = status))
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
            historicalStates = historicalStates.filter { it.status == AssetStatus.valueOf(status!!) }.toList()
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
            historicalStates = historicalStates.filter { it.atDestination == atDestination!!.toBooleanVal() }.toList()
        }

        val retired = filterMap["retired"]
        if (!retired.isNullOrBlank()) {
            historicalStates = historicalStates.filter { it.retired == retired!!.toBooleanVal() }.toList()
        }

        val contractUpdated = filterMap["contractUpdated"]
        if (!contractUpdated.isNullOrBlank()) {
            historicalStates =
                historicalStates.filter { it.contractUpdated == contractUpdated!!.toBooleanVal() }.toList()
        }

        val serviceUpdated = filterMap["serviceUpdated"]
        if (!serviceUpdated.isNullOrBlank()) {
            historicalStates = historicalStates.filter { it.serviceUpdated == serviceUpdated!!.toBooleanVal() }.toList()
        }

        val ownerUpdated = filterMap["ownerUpdated"]
        if (!ownerUpdated.isNullOrBlank()) {
            historicalStates = historicalStates.filter { it.ownerUpdated == ownerUpdated!!.toBooleanVal() }.toList()
        }

        val locationUpdated = filterMap["locationUpdated"]
        if (!locationUpdated.isNullOrBlank()) {
            historicalStates =
                historicalStates.filter { it.locationUpdated == locationUpdated!!.toBooleanVal() }.toList()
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

    override fun updateLocation(assetId: String, locationUpdateData: LocationUpdateData) {
        val assetOptional: Optional<Asset> = assetRepository.findById(assetId)
        if (assetOptional.isPresent) {
            siteRepository.setSiteStatus(locationUpdateData.newSite.id!!, SiteStatus.Verified)
            val modifiedAsset = assetOptional.get().copy(
                site = locationUpdateData.newSite,
                autoMoved = locationUpdateData.autoMoved ?: assetOptional.get().autoMoved,
                updatedBy = locationUpdateData.modifiedBy,
                lastScannedTimeStamp = locationUpdateData.scanTimeStamp,
                scanLatitude = locationUpdateData.scanLatitude,
                scanLongitude = locationUpdateData.scanLongitude,
                locationVerificationStatus = locationUpdateData.locationVerificationStatus,
                newLocationScan = false
            )

            onLedgerAssetCreateUpdate(
                mapOf(
                    Pair(
                        modifiedAsset.itemInstance!!, AssetDataWrapper(
                            asset = modifiedAsset, isServiceUpdate = false, isContractUpdate = false
                        )
                    )
                )
            )
        } else {
            throw DataIntegrityViolationException("No Such asset exists $assetId")
        }
    }

    override fun manageUpdateFrozenFlag(assetId: String, frozenStatus: Boolean) {
        assetRepository.updateFrozenStatus(assetId, frozenStatus)
    }

    override fun listAssetClassServices(paramMap: Map<String, String>, pageable: Pageable): Page<AssetClassServiceMap> {
        return assetClassServiceMapRepository.findAll(
            CriteriaSpecBuilderUtil.buildAssetClassServiceSpecification(
                paramMap
            ), pageable
        )
    }

    override fun getConsolidatedServicesByAssetIds(assetIds: List<String>): List<String> {
        TODO("Not yet implemented")
    }

    override fun refreshContractAssetAndServices(contractId: String, itemInstances: Set<String>, updatedBy: String) {
        TODO("Not yet implemented")
    }

}
