package com.r3.ncr.api.service

import com.r3.ncr.api.client.dto.toAssetData
import com.r3.ncr.api.corda.NodeRPCConnection
import com.r3.ncr.api.dto.AssetDto
import com.r3.ncr.api.dto.filter.AssetRequestFilter
import com.r3.ncr.api.dto.toModel
import com.r3.ncr.api.dto.toModelAssetService
import com.r3.ncr.api.extensions.getName
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Service
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ServiceRepository
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.asset.*
import com.r3.ncr.cordapp.states.asset.AssetStatus
import com.r3.ncr.cordapp.states.asset.AssetUpdateData
import net.corda.core.messaging.FlowHandle
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.time.LocalDateTime
import java.util.*


interface AssetService {

    fun createAsset(assetDto: AssetDto, createdBy: String): String
    fun getAssetById(assetId: String): Asset
    fun listActiveAsset(assetRequestFilter: AssetRequestFilter, pageable: Pageable): Page<Asset>
    fun listAssetByCustomerId(customerId: String, pageable: Pageable): Page<Asset>
    fun deleteAsset(assetId: String)
    fun proposeUpdate(assetId: String, modifiedAssetDto: AssetDto, proposedBy: String): String
    fun listOpenProposal(assetId: String, assetDto: AssetDto): Page<Asset>
    fun acceptUpdateProposal(proposalId: String): Unit
    fun rejectUpdateProposal(proposalId: String, rejectionReason: String): Unit
    fun reProposeUpdate(proposalId: String, modifiedAssetDto: AssetDto): Unit

}

class AssetServiceImpl(
    private val assetRepository: AssetRepository,
    private val serviceRepository: ServiceRepository,
    private val connectionWrap: NodeRPCConnection
) : AssetService {

    override fun createAsset(assetDto: AssetDto, createdBy: String): String {
        if (assetRepository.findBySerialNbr(assetDto.serialNbr!!).isPresent)
            throw DataIntegrityViolationException("Asset either deleted or exists with serialNbr ${assetDto.serialNbr}")

        val flow: FlowHandle<FlowResult<UUID>> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(IssueAssetFlow.Initiator::class.java, assetDto.toAssetData())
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

        val flow: FlowHandle<FlowResult<UUID>> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(DeleteAssetFlow.Initiator::class.java, assetId)
        // Wait for the flow to complete
        val uuid = flow.returnValue.get()
        assetRepository.deleteAsset(uuid.toString())
    }

    override fun proposeUpdate(assetId: String, modifiedAssetDto: AssetDto, proposedBy: String): String {
        val optAsset = assetRepository.findById(assetId).orElseThrow {
            error("Asset Id:$assetId  does not exist")
        }

        val flow: FlowHandle<FlowResult<UUID>> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(DeleteAssetFlow.Initiator::class.java, assetId)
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
        val flow: FlowHandle<Unit> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(AssetProposalRejectionFlow.Initiator::class.java, proposalId, rejectionReason)
        // Wait for the flow to complete
    }

    override fun reProposeUpdate(proposalId: String, assetDto: AssetDto) {
        val flow: FlowHandle<Unit> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(AssetUpdateReproposalFlow.Initiator::class.java, proposalId, assetDto)

    }

}

class StubAssetService(
    private val assetRepository: AssetRepository,
    private val serviceRepository: ServiceRepository
) : AssetService {

    override fun createAsset(assetDto: AssetDto, createdBy: String): String {
        if (assetRepository.findBySerialNbr(assetDto.serialNbr!!).isPresent)
            throw DataIntegrityViolationException("Asset either deleted or exists with serialNbr ${assetDto.serialNbr}")

        val uuid = UUID.randomUUID().toString()

        assetRepository.save(assetDto.toModel(createdBy).copy(id = uuid))
        return uuid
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
        val updatedAsset = assetRepository.save(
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
        )
        return updatedAsset.id!!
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

}