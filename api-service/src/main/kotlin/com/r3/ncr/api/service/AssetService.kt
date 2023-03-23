package com.r3.ncr.api.service

import com.r3.ncr.api.client.dto.toAssetData
import com.r3.ncr.api.corda.NodeRPCConnection
import com.r3.ncr.api.dto.AssetDto
import com.r3.ncr.api.dto.AssetHistoryDto
import com.r3.ncr.api.dto.filter.AssetRequestFilter
import com.r3.ncr.api.dto.toModel
import com.r3.ncr.api.extensions.getActionOwnerByRole
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.Service
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import com.r3.ncr.api.service.import.data.AssetRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdatedModel
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.asset.*
import com.r3.ncr.cordapp.states.asset.AssetData
import com.r3.ncr.cordapp.states.asset.AssetStatus
import com.r3.ncr.cordapp.states.asset.AssetUpdateData
import net.corda.core.messaging.FlowHandle
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.time.LocalDateTime
import java.util.*


interface AssetService {

    fun proposeAssetIssuance(assetDto: AssetDto, createdBy: String): String
    fun getAssetById(assetId: String): Asset
    fun listActiveAsset(assetRequestFilter: AssetRequestFilter, pageable: Pageable): Page<Asset>
    fun listAssetByCustomerId(customerId: String, pageable: Pageable): Page<Asset>
    fun deleteAsset(assetId: String)
    fun proposeUpdate(assetId: String, modifiedAssetDto: AssetDto, proposedBy: String): String
    fun listOpenProposal(assetId: String, assetDto: AssetDto): Page<Asset>
    fun acceptUpdateProposal(proposalId: String): Unit
    fun rejectUpdateProposal(proposalId: String, rejectionReason: String): Unit
    fun reProposeUpdate(proposalId: String, modifiedAssetDto: AssetDto): Unit
    fun automatedAssetCreateUpdate(assetRecord: AssetRecord, modifiedBy: String): String
    fun listActivityHistoryByAsset(assetId: String): List<Any>

}

class AssetServiceImpl(
    private val assetRepository: AssetRepository,
    private val customerRepository: CustomerRepository,
    private val siteRepository: SiteRepository,
    private val connectionWrap: NodeRPCConnection
) : AssetService {

    override fun proposeAssetIssuance(assetDto: AssetDto, createdBy: String): String {
        if (assetRepository.findBySerialNbr(assetDto.serialNbr!!).isPresent)
            throw DataIntegrityViolationException("Asset either deleted or exists with serialNbr ${assetDto.serialNbr}")

        val flow: FlowHandle<FlowResult<UUID>> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(AutomatedAssetIssueFlow.Initiator::class.java, assetDto.toAssetData())
        // Wait for the flow to complete
        val uuid = flow.returnValue.get()

        assetRepository.save(assetDto.toModel(createdBy).copy(id = uuid.toString(), status = AssetStatus.PendingApproval))

        return uuid.toString()
    }

    override fun getAssetById(assetId: String): Asset = assetRepository.findById(assetId).get()

    override fun listActiveAsset(assetRequestFilter: AssetRequestFilter, pageable: Pageable): Page<Asset> {
        return assetRepository.findAll(CriteriaSpecBuilderUtil.buildAssetSpecification(assetRequestFilter), pageable)
    }

    override fun listAssetByCustomerId(customerId: String, pageable: Pageable): Page<Asset> {
        return assetRepository.listActiveAssetByCustomerWithPagination(customerId, pageable)
    }

    override fun deleteAsset(assetId: String) {
        val optAsset = assetRepository.findById(assetId).orElseThrow {
            error("Asset Id:$assetId  does not exist")
        }

        val flow: FlowHandle<FlowResult<UUID>> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(DeleteAssetProposalFlow.Initiator::class.java, assetId)
        // Wait for the flow to complete
        val uuid = flow.returnValue.get()
        assetRepository.deleteAsset(uuid.toString())
    }

    override fun proposeUpdate(assetId: String, modifiedAssetDto: AssetDto, proposedBy: String): String {
        val optAsset = assetRepository.findById(assetId).orElseThrow {
            error("Asset Id:$assetId  does not exist")
        }

        val flow: FlowHandle<FlowResult<UUID>> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(DeleteAssetProposalFlow.Initiator::class.java, assetId)
        // Wait for the flow to complete
        val uuid = flow.returnValue.get()
        return uuid.toString()
    }

    override fun listOpenProposal(assetId: String, assetDto: AssetDto): Page<Asset> {
        TODO("Not yet implemented")
    }

    override fun acceptUpdateProposal(proposalId: String) {
        val flow: FlowHandle<FlowResult<AssetUpdateData>> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(AssetProposalAcceptanceFlow.Initiator::class.java, proposalId)
        // Wait for the flow to complete
        //val assetUpdateData: AssetUpdateData? = flow.returnValue.get()
        /*val asset = assetRepository.getOne(assetUpdateData.assetId)
        val updatedAsset = assetRepository.save(
            asset.copy(
                assetType = modifiedAssetDto.assetType ?: asset.assetType,
                manufacturer = modifiedAssetDto.manufacturer?: asset.manufacturer,
                site = modifiedAssetDto.site?.toModel(proposedBy)?: asset.site,
                softwareKeyId = modifiedAssetDto.softwareKeyId?: asset.manufacturer,
                owner = modifiedAssetDto.owner?: asset.owner,
                status = modifiedAssetDto.status?: asset.status,
                isretired = modifiedAssetDto.retired?: asset.isretired,
                atDestination = modifiedAssetDto.atDestination?: asset.atDestination,
                updatedBy = modifiedAssetDto.updatedBy,
                updatedAt = LocalDateTime.now(),
                contracts = null
            )
        )*/
    }

    override fun rejectUpdateProposal(proposalId: String, rejectionReason: String) {
        val flow: FlowHandle<FlowResult<UUID>> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(AssetProposalRejectionFlow.Initiator::class.java, proposalId, rejectionReason)
        // Wait for the flow to complete
    }

    override fun reProposeUpdate(proposalId: String, assetDto: AssetDto) {
        val flow: FlowHandle<FlowResult<UUID>> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(AssetUpdateReproposalFlow.Initiator::class.java, proposalId, assetDto)

    }

    override fun automatedAssetCreateUpdate(assetRecord: AssetRecord, modifiedBy: String): String {
        var customer : Customer? = null
        if(!assetRecord.customerNbr.isNullOrBlank()){
            customer = customerRepository.findByCustomerNbr(assetRecord.customerNbr!!).get()
        }

        var site: Site? = null
        if(!assetRecord.ncrSiteId.isNullOrBlank()){
            site = siteRepository.findByNcrSiteId(assetRecord.ncrSiteId!!).get()
        }

        //TODO :: Call to CorDapp flow to create/update
        val assetData: AssetData = assetRecord.toAssetData(site?.id, customer?.id, emptyList())

        val flow: FlowHandle<FlowResult<UUID>> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(AutomatedAssetIssueUpdateFlow.Initiator::class.java, assetData)
        val uuid = flow.returnValue.get().toString()
        val optionalAsset = assetRepository.findById(uuid)
        val asset = if (optionalAsset.isPresent) {
            val serviceSet = assetRecord.services?.map{ Service(null, it, null, optionalAsset.get().id) }?.toMutableSet()
            assetRepository.save(optionalAsset.get().toUpdatedModel(modifiedBy, AssetStatus.Initialized, assetRecord, customer, site, serviceSet))
        } else {
            val serviceSet = assetRecord.services?.map{ Service(null, it, null, uuid) }?.toMutableSet()
            assetRepository.save(assetRecord.toModel(uuid.toString(), modifiedBy, AssetStatus.Initialized, customer, site, serviceSet))
        }
        return asset.id!!
    }

    override fun listActivityHistoryByAsset(assetId: String): List<Any> {
        TODO("Not yet implemented")
    }

}

class StubAssetService(
    private val assetRepository: AssetRepository,
    private val customerRepository: CustomerRepository,
    private val siteRepository: SiteRepository
) : AssetService {

    private val assetHistoryList: MutableMap<UUID, List<AssetHistoryDto>> = HashMap()
    private val assetUpdateProposals: MutableMap<UUID, List<AssetHistoryDto>> = HashMap()

    override fun proposeAssetIssuance(assetDto: AssetDto, createdBy: String): String {
        if (assetRepository.findBySerialNbr(assetDto.serialNbr!!).isPresent)
            throw DataIntegrityViolationException("Asset either deleted or exists with serialNbr ${assetDto.serialNbr}")

        val uuid = UUID.randomUUID()
        assetRepository.save(assetDto.toModel(createdBy).copy(
            id = uuid.toString(),
            status = AssetStatus.PendingApproval)
        )

        val assetHistoryDto = AssetHistoryDto(
            historyStateId = UUID.randomUUID().toString(),
            services = assetDto.services?.map{it.serviceCategory!!}?.toList(),
            actionOwner = getActionOwnerByRole(),
            status = AssetStatus.PendingApproval,
            updatedAt = LocalDateTime.now(),
            contracts = null,
            atDestination = null,
            site = assetDto.site,
            customer = assetDto.customer,
            softwareKeyId = assetDto.softwareKeyId
        )
        assetHistoryList[uuid] = listOf(assetHistoryDto)
        return uuid.toString()
    }

    override fun getAssetById(assetId: String): Asset = assetRepository.findById(assetId).get()

    override fun listActiveAsset(assetRequestFilter: AssetRequestFilter, pageable: Pageable): Page<Asset> {
        return assetRepository.findAll(CriteriaSpecBuilderUtil.buildAssetSpecification(assetRequestFilter), pageable)
    }

    override fun listAssetByCustomerId(customerId: String, pageable: Pageable): Page<Asset> {
        return assetRepository.listActiveAssetByCustomerWithPagination(customerId, pageable)
    }

    override fun deleteAsset(assetId: String) {
        assetRepository.findById(assetId).orElseThrow {
            error("Asset Id:$assetId  does not exist")
        }
        assetRepository.deleteAsset(assetId)
    }

    override fun proposeUpdate(assetId: String, modifiedAssetDto: AssetDto, proposedBy: String): String {
        val asset = assetRepository.getOne(assetId)

        /*val assetHistoryDto = AssetHistoryDto(
            historyStateId = UUID.randomUUID().toString(),
            services = modifiedAssetDto.services?.map{it.serviceCategory!!}?.toList(),
            actionOwner = getActionOwnerByRole(),
            status = AssetStatus.PendingApproval,
            updatedAt = LocalDateTime.now(),
            contracts = null,
            atDestination = null,
            site = assetDto.site,
            customer = assetDto.customer,
            softwareKeyId = assetDto.softwareKeyId
        )*/

        /*val updatedAsset = assetRepository.save(
            asset.copy(
                assetType = modifiedAssetDto.assetType ?: asset.assetType,
                manufacturer = modifiedAssetDto.manufacturer?: asset.manufacturer,
                site = modifiedAssetDto.site?.toModel(proposedBy)?: asset.site,
                softwareKeyId = modifiedAssetDto.softwareKeyId?: asset.softwareKeyId,
                owner = modifiedAssetDto.owner?: asset.owner,
                status = modifiedAssetDto.status?: asset.status,
                isretired = modifiedAssetDto.retired?: asset.isretired,
                atDestination = modifiedAssetDto.atDestination?: asset.atDestination,
                updatedBy = proposedBy,
                updatedAt = LocalDateTime.now(),
                services = modifiedAssetDto.services?.map { Service(it.id, it.serviceCategory, null, assetId)}?.toMutableSet()?: mutableSetOf()
            )
        )*/
        return asset.id!!
    }

    override fun listOpenProposal(assetId: String, assetDto: AssetDto): Page<Asset> {
        TODO("Not yet implemented")
    }

    override fun acceptUpdateProposal(proposalId: String) {
        TODO("Not yet implemented")
    }

    override fun rejectUpdateProposal(proposalId: String, rejectionReason: String) {
        TODO("Not yet implemented")
    }

    override fun reProposeUpdate(proposalId: String, modifiedAssetDto: AssetDto) {
        TODO("Not yet implemented")
    }

    override fun automatedAssetCreateUpdate(assetRecord: AssetRecord, modifiedBy: String): String {
        val optionalAsset = assetRepository.findBySerialNbr(assetRecord.serialNbr)

        var customer : Customer? = null
        if(!assetRecord.customerNbr.isNullOrBlank()){
            customer = customerRepository.findByCustomerNbr(assetRecord.customerNbr!!).get()
        }

        var site: Site? = null
        if(!assetRecord.ncrSiteId.isNullOrBlank()){
            site = siteRepository.findByNcrSiteId(assetRecord.ncrSiteId!!).get()
        }

        val asset = if (optionalAsset.isPresent) {
            val serviceSet = assetRecord.services?.map{ Service(null, it, null, optionalAsset.get().id) }?.toMutableSet()
            assetRepository.save(optionalAsset.get().toUpdatedModel(modifiedBy, AssetStatus.Initialized, assetRecord, customer, site, serviceSet))
        } else {
            val assetId = UUID.randomUUID().toString()
            val serviceSet = assetRecord.services?.map{ Service(null, it, null, assetId) }?.toMutableSet()
            assetRepository.save(assetRecord.toModel(assetId, modifiedBy, AssetStatus.Initialized, customer, site, serviceSet))
        }
        return asset.id!!
    }

    override fun listActivityHistoryByAsset(assetId: String): List<Any> {
        TODO("Not yet implemented")
    }

}