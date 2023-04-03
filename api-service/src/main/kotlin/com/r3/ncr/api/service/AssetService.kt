package com.r3.ncr.api.service

import com.r3.ncr.api.client.dto.toAssetActivityDto
import com.r3.ncr.api.client.dto.toAssetData
import com.r3.ncr.api.client.dto.toAssetUpdateData
import com.r3.ncr.api.corda.NodeRPCConnection
import com.r3.ncr.api.dto.*
import com.r3.ncr.api.extensions.getActionOwnerByRole
import com.r3.ncr.api.model.*
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.ServiceProviderRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import com.r3.ncr.api.service.import.data.AssetRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdatedModel
import com.r3.ncr.api.utils.ImpexUtil
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.asset.*
import com.r3.ncr.cordapp.flows.equalsIgnoreOrder
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.asset.*
import net.corda.core.messaging.FlowHandle
import net.corda.core.node.services.vault.*
import net.corda.core.node.services.vault.QueryCriteria.*
import net.corda.core.utilities.getOrThrow
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.time.LocalDateTime
import net.corda.core.messaging.vaultQueryBy
import net.corda.core.node.services.Vault
import net.corda.core.node.services.vault.Builder.equal

import java.util.*


interface AssetService {

    fun proposeAssetIssuance(assetDto: AssetDto, createdBy: String): AssetIssueResult?
    fun proposeAssetUpdate(assetId: String, modifiedAssetDto: AssetDto, proposedBy: String): String
    fun proposeAssetRetirement(assetId: String, updatedBy: String): String
    fun reProposeRejectAssetProposal(assetId: String, proposalId: String, modifiedAssetDto: AssetDto): String
    fun getAssetById(assetId: String): Asset
    fun getAssetProposalByProposalId(assetId: String, proposalId: String): AssetProposalDto
    fun listActiveAsset(paramMap: Map<String, String>, pageable: Pageable): Page<Asset>
    fun deleteAsset(assetId: String)
    fun listOpenProposal(assetId: String, customerId: String?, proposalStatus: AssetProposalStatus?, action: AssetProposalAction?, actionOwner: String?): List<Any>
    fun acceptAssetProposal(assetId: String, proposalId: String, updatedBy: String): String
    fun rejectAssetProposal(assetId: String, proposalId: String, updatedBy: String, rejectionReason: String?): String
    fun automatedAssetCreateUpdate(assetRecord: AssetRecord, modifiedBy: String): String
    fun listActivityHistoryByAsset(assetId: String, filterMap: Map<String, String>): List<AssetActivityDto>
}

class AssetServiceImpl(
    private val assetRepository: AssetRepository,
    private val customerRepository: CustomerRepository,
    private val serviceProviderRepository: ServiceProviderRepository,
    private val siteRepository: SiteRepository,
    private val connectionWrap: NodeRPCConnection
) : AssetService {

    companion object {
        val logger: Logger = LoggerFactory.getLogger(AssetServiceImpl::class.java)
    }

    override fun proposeAssetIssuance(assetDto: AssetDto, createdBy: String): AssetIssueResult? {
        if (assetRepository.findBySerialNbr(assetDto.serialNbr!!).isPresent)
            throw DataIntegrityViolationException("Asset either deleted or exists with serialNbr ${assetDto.serialNbr}")

        if(assetDto.site != null){
            if(!assetDto.site.id.isNullOrBlank()){
                val site = siteRepository.findById(assetDto.site.id!!).orElseThrow {
                    error("site Id:${assetDto.site.id} does not exist")
                }
                if(site != null && site.customer?.id != assetDto.customer?.id){
                    throw DataIntegrityViolationException("Site does not belongs to Customer  ${assetDto.customer?.id}")
                }
            }
        }

        val flow: FlowHandle<FlowResult<AssetIssueResult>> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(ProposeAssetIssuanceFlow.Initiator::class.java, assetDto.toAssetData())
        // Wait for the flow to complete
        val assetId = flow.returnValue.get().result?.assetId

        assetRepository.save(assetDto.toModel(createdBy).copy(id = assetId.toString(), status = AssetStatus.PendingApproval))

        return flow.returnValue.get().result
    }

    override fun getAssetById(assetId: String): Asset = assetRepository.findById(assetId).get()
    override fun getAssetProposalByProposalId(assetId: String, proposalId: String): AssetProposalDto {
        TODO("Not yet implemented")
    }

    override fun listActiveAsset(paramMap: Map<String, String>, pageable: Pageable): Page<Asset> {
        return assetRepository.findAll(CriteriaSpecBuilderUtil.buildAssetSpecification(paramMap), pageable)
    }

    override fun deleteAsset(assetId: String) {
        val optAsset = assetRepository.findById(assetId).orElseThrow {
            error("Asset Id:$assetId  does not exist")
        }

        val flow: FlowHandle<FlowResult<UUID>> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(ProposeAssetRetireFlow.Initiator::class.java, assetId)
        // Wait for the flow to complete
        val uuid = flow.returnValue.get()
        assetRepository.deleteAsset(uuid.toString())
    }

    override fun proposeAssetUpdate(assetId: String, modifiedAssetDto: AssetDto, proposedBy: String): String {
        val optAsset = assetRepository.findById(assetId).orElseThrow {
            error("Asset Id:$assetId  does not exist")
        }

        val flow: FlowHandle<FlowResult<UUID>> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(ProposeAssetUpdateFlow.Initiator::class.java, modifiedAssetDto.toAssetUpdateData())
        // Wait for the flow to complete
        val updateProposalId = flow.returnValue.getOrThrow()
        return updateProposalId.toString()
    }

    override fun listOpenProposal(assetId: String, customerId: String?, proposalStatus: AssetProposalStatus?, action: AssetProposalAction?, actionOwner: String?): List<Any> {
        TODO("Not yet implemented")

    }

    override fun acceptAssetProposal(assetId: String, proposalId: String, updatedBy: String): String {
        val flow: FlowHandle<FlowResult<AssetState>> =
            connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(
                AcceptAssetProposalFlow.Initiator::class.java,
                proposalId
            )

        val flowResult = flow.returnValue.getOrThrow()
        if (flowResult.code == StatusCode.SUCCESS.code) {
            logger.info("Asset Proposal Updated ${flowResult.result}")
            val assetState: AssetState = flowResult.result!!

            val asset = assetRepository.getOne(assetState.linearId.id.toString())
            when (assetState.status) {
                AssetStatus.Initialized -> {
                    assetRepository.save(
                        asset.copy(
                            status = AssetStatus.Initialized,
                            updatedBy = updatedBy,
                            updatedAt = LocalDateTime.now()
                        )
                    )
                }

                AssetStatus.Updated -> {
                    assetRepository.save(asset.copy(
                        site = if(assetState.siteId != null) Site(assetState.siteId.toString()) else null,
                        softwareKeyId = assetState.softwareKeyId?: asset.manufacturer,
                        status = AssetStatus.Updated,
                        atDestination = assetState.atDestination,
                        updatedBy = updatedBy,
                        updatedAt = LocalDateTime.now()
                        )
                    )
                }

                AssetStatus.Retired -> {
                    assetRepository.save(
                        asset.copy(
                            status = AssetStatus.Retired,
                            isretired = true,
                            updatedBy = updatedBy,
                            updatedAt = LocalDateTime.now()
                        )
                    )
                }
                else -> {}
            }
        } else {
            //logger.error("failed to value ${flowResult.e}")

        }
        return assetId
    }

    override fun rejectAssetProposal(assetId: String, proposalId: String, updatedBy: String, rejectionReason: String?): String {
        val flow: FlowHandle<FlowResult<UUID>> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(RejectAssetProposalFlow.Initiator::class.java, proposalId, rejectionReason)
        // Wait for the flow to complete
        val rejectionId = flow.returnValue.get()
        return rejectionId.toString()
    }

    override fun proposeAssetRetirement(assetId: String, updatedBy: String): String {
        val optAsset = assetRepository.findById(assetId).orElseThrow {
            error("Asset Id:$assetId  does not exist")
        }

        val flow: FlowHandle<FlowResult<UUID>> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(ProposeAssetRetireFlow.Initiator::class.java, assetId)
        // Wait for the flow to complete
        return flow.returnValue.get().toString()
    }

    override fun reProposeRejectAssetProposal(assetId: String, proposalId: String, modifiedAssetDto: AssetDto): String {
        val flow: FlowHandle<FlowResult<UUID>> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(ReProposeRejectedAssetProposalFlow.Initiator::class.java, proposalId, modifiedAssetDto)

        val reProposalId = flow.returnValue.get()
        return reProposalId.toString()
    }

    override fun automatedAssetCreateUpdate(assetRecord: AssetRecord, modifiedBy: String): String {
        var customer : Customer? = null
        if(!assetRecord.customerNbr.isNullOrBlank()){
            customer = customerRepository.findByCustomerNbr(assetRecord.customerNbr!!).get()
        }

        var serviceProvider : ServiceProvider? = null
        if(!assetRecord.serviceProviderNbr.isNullOrBlank()){
            serviceProvider = serviceProviderRepository.findByProviderNbr(assetRecord.serviceProviderNbr!!).get()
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
            val serviceSet = assetRecord.services.map{ Service(null, it, null, optionalAsset.get().id) }.toMutableSet()
            assetRepository.save(optionalAsset.get().toUpdatedModel(modifiedBy, AssetStatus.Initialized, assetRecord, customer, serviceProvider, site, serviceSet))
        } else {
            val serviceSet = assetRecord.services.map{ Service(null, it, null, uuid) }.toMutableSet()
            assetRepository.save(assetRecord.toModel(uuid.toString(), modifiedBy, AssetStatus.Initialized, customer, serviceProvider, site, serviceSet))
        }
        return asset.id!!
    }

    override fun listActivityHistoryByAsset(assetId: String, filterMap: Map<String, String>): List<AssetActivityDto> {
        var criteria: QueryCriteria = VaultQueryCriteria(status = Vault.StateStatus.ALL)

        val customerId = filterMap["customerId"]
        if (!customerId.isNullOrBlank()){
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::customerId.equal(customerId)
                )
            )
        }

        val status = filterMap["status"]
        if (!status.isNullOrBlank()){
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::status.equal(AssetStatus.valueOf(status!!))
                )
            )
        }

        val serviceProviderId = filterMap["serviceProviderId"]
        if (!serviceProviderId.isNullOrBlank()){
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::serviceProviderId.equal(UUID.fromString(serviceProviderId))
                )
            )
        }

        val softwareKeyId = filterMap["softwareKeyId"]
        if (!softwareKeyId.isNullOrBlank()){
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::softwareKeyId.equal(UUID.fromString(softwareKeyId))
                )
            )
        }

        val siteId = filterMap["siteId"]
        if (!siteId.isNullOrBlank()){
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::siteId.equal(UUID.fromString(siteId))
                )
            )
        }

        val atDestination = filterMap["atDestination"]
        if (!atDestination.isNullOrBlank()){
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::atDestination.equal( ImpexUtil.toBooleanVal(atDestination))
                )
            )
        }

        val retired = filterMap["retired"]
        if (!retired.isNullOrBlank()){
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::retired.equal( ImpexUtil.toBooleanVal(retired))
                )
            )
        }

        val contractUpdated = filterMap["contractUpdated"]
        if (!contractUpdated.isNullOrBlank()){
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::contractUpdated.equal( ImpexUtil.toBooleanVal(contractUpdated))
                )
            )
        }

        val serviceUpdated = filterMap["serviceUpdated"]
        if (!serviceUpdated.isNullOrBlank()){
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::serviceUpdated.equal( ImpexUtil.toBooleanVal(serviceUpdated))
                )
            )
        }

        val ownerUpdated = filterMap["ownerUpdated"]
        if (!ownerUpdated.isNullOrBlank()){
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::ownerUpdated.equal( ImpexUtil.toBooleanVal(ownerUpdated))
                )
            )
        }

        val serviceMismatched = filterMap["serviceMismatched"]
        if (!serviceMismatched.isNullOrBlank()){
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::serviceMismatched.equal( ImpexUtil.toBooleanVal(serviceMismatched))
                )
            )
        }

        val locationUpdated = filterMap["locationUpdated"]
        if (!locationUpdated.isNullOrBlank()){
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::locationUpdated.equal(ImpexUtil.toBooleanVal(locationUpdated))
                )
            )
        }

        return connectionWrap.ncrRpcConnection.proxy.vaultQueryBy<AssetState>(criteria).states.map{it.toAssetActivityDto()}
    }


}

class StubAssetService(
    private val assetRepository: AssetRepository,
    private val customerRepository: CustomerRepository,
    private val serviceProviderRepository: ServiceProviderRepository,
    private val siteRepository: SiteRepository
) : AssetService {

    private val assetHistoryList: MutableMap<UUID, MutableList<AssetActivityDto>> = HashMap()
    private val assetUpdateProposals: MutableMap<UUID, MutableList<AssetProposalDto>> = HashMap()

    override fun proposeAssetIssuance(assetDto: AssetDto, createdBy: String): AssetIssueResult? {
        if (assetRepository.findBySerialNbr(assetDto.serialNbr!!).isPresent)
            throw DataIntegrityViolationException("Asset either deleted or exists with serialNbr ${assetDto.serialNbr}")

        if(assetDto.site != null){
            if(!assetDto.site.id.isNullOrBlank()){
                val site = siteRepository.findById(assetDto.site.id!!).orElseThrow {
                    error("site Id:${assetDto.site.id} does not exist")
                }
                if(site != null && site.customer?.id != assetDto.customer?.id){
                    throw DataIntegrityViolationException("Site does not belongs to Customer  ${assetDto.customer?.id}")
                }
            }
        }

        val assetId = UUID.randomUUID()
        assetRepository.save(assetDto.toModel(createdBy).copy(
            id = assetId.toString(),
            status = AssetStatus.PendingApproval)
        )

        val assetActivityDto = AssetActivityDto(
            historyStateId = UUID.randomUUID().toString(),
            services = assetDto.services.map{it.serviceCategory!!}.toList(),
            actionOwner = getActionOwnerByRole(),
            status = AssetStatus.PendingApproval,
            updatedAt = LocalDateTime.now(),
            contracts = null,
            atDestination = null,
            site = assetDto.site,
            customer = assetDto.customer,
            softwareKeyId = assetDto.softwareKeyId
        )
        assetHistoryList[assetId] = mutableListOf(assetActivityDto)

        val proposalId = UUID.randomUUID()
        val assetProposalDto = AssetProposalDto(
            proposalId = proposalId.toString(),
            status = AssetProposalStatus.Proposed,
            action = AssetProposalAction.ISSUE,
            services = assetDto.services.map{it.serviceCategory!!}.toList(),
            contracts = emptyList(),
            actionOwner = getActionOwnerByRole(),
            atDestination = assetDto.atDestination,
            updatedAt = LocalDateTime.now(),
            assetId = assetId.toString(),
            createdAt = LocalDateTime.now(),
            retired = assetDto.retired,
            site = if(assetDto.site?.id != null) SiteDto(assetDto.site.id) else null,
            customer = if(assetDto.customer?.id != null) CustomerDto(assetDto.customer.id) else null,
            softwareKeyId = assetDto.softwareKeyId,
            serviceProviderId = assetDto.serviceProvider?.id
        )
        assetProposalDto.activityHistory.add(assetProposalDto.toAssetProposalActivity())
        assetUpdateProposals[assetId] = mutableListOf(assetProposalDto)
        return AssetIssueResult(assetId, proposalId)
    }

    override fun proposeAssetUpdate(assetId: String, modifiedAssetDto: AssetDto, proposedBy: String): String {
        val asset = assetRepository.findById(assetId).orElseThrow {
            error("Asset Id:$assetId  does not exist")
        }

        if(asset.status == AssetStatus.PendingApproval)
            throw DataIntegrityViolationException("Asset is not yet Initialized. Still in ${asset.status} status")

        val serviceUpdated = !(asset.services.map{it.serviceCategory}.toList() equalsIgnoreOrder modifiedAssetDto.services.map{it.serviceCategory}.toList())
        val contractUpdated = !(asset.contracts.map{it.contractNbr}.toList() equalsIgnoreOrder modifiedAssetDto.contracts.map{it.contractNbr}.toList())

        val updateProposalId = UUID.randomUUID().toString()
        val assetProposal = AssetProposalDto(
            proposalId = updateProposalId,
            assetId = assetId,
            services = if(serviceUpdated) modifiedAssetDto.services.mapNotNull{it.serviceCategory}.toList() else emptyList(),
            actionOwner = getActionOwnerByRole(),
            status = AssetProposalStatus.Proposed,
            atDestination = if(asset.atDestination != modifiedAssetDto.atDestination) modifiedAssetDto.atDestination else null,
            site = if(asset.site?.id != modifiedAssetDto.site?.id) modifiedAssetDto.site else null,
            customer = if(modifiedAssetDto.customer?.id != asset.customer?.id) modifiedAssetDto.customer else null,
            softwareKeyId = if(modifiedAssetDto.softwareKeyId != asset.softwareKeyId) modifiedAssetDto.softwareKeyId else null,
            retired = if(asset.isretired != modifiedAssetDto.retired) modifiedAssetDto.retired else null,
            contracts = if(contractUpdated) modifiedAssetDto.contracts.mapNotNull{it.contractNbr}.toList() else emptyList(),
            action = AssetProposalAction.UPDATE,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )
        assetProposal.activityHistory.add(assetProposal.toAssetProposalActivity())
        val proposalList = assetUpdateProposals[UUID.fromString(assetId)]?: mutableListOf()
        proposalList.add(assetProposal)
        assetUpdateProposals[UUID.fromString(assetId)] = mutableListOf(assetProposal)

        return updateProposalId
    }

    override fun proposeAssetRetirement(assetId: String, updatedBy: String): String {
        assetRepository.findById(assetId).orElseThrow {
            error("Asset Id:$assetId  does not exist")
        }

        val updateProposalId = UUID.randomUUID().toString()
        val assetProposal = AssetProposalDto(
            proposalId = updateProposalId,
            retired = true,
            createdAt = LocalDateTime.now(),
            action = AssetProposalAction.RETIRE,
            assetId = assetId,
            updatedAt = LocalDateTime.now(),
            actionOwner = getActionOwnerByRole(),
            customer = null,
            site = null,
            softwareKeyId = null,
            status = AssetProposalStatus.Proposed
        )
        assetProposal.activityHistory.add(assetProposal.toAssetProposalActivity())
        val proposalList = assetUpdateProposals[UUID.fromString(assetId)]?: mutableListOf()
        proposalList.add(assetProposal)
        assetUpdateProposals[UUID.fromString(assetId)] = mutableListOf(assetProposal)

        return updateProposalId
    }

    override fun reProposeRejectAssetProposal(assetId: String, proposalId: String, modifiedAssetDto: AssetDto): String {
        val proposalList: MutableList<AssetProposalDto>? = assetUpdateProposals[UUID.fromString(assetId)]
        val proposal = proposalList?.first { it.proposalId == proposalId }

        if(proposal?.status == AssetProposalStatus.Rejected){
            val assetProposal = proposal.copy(status = AssetProposalStatus.Proposed)
            assetProposal.activityHistory.add(assetProposal.toAssetProposalActivity())
            proposalList.add(assetProposal) //TODO:: Add all the re-updated parameter in reproposal
            proposalList.remove(proposal)
        } else {
            throw DataIntegrityViolationException("Not in valid status")
        }
        return assetId
    }

    override fun getAssetById(assetId: String): Asset = assetRepository.findById(assetId).get()
    override fun getAssetProposalByProposalId(assetId: String, proposalId: String): AssetProposalDto {
        val proposalList: MutableList<AssetProposalDto>? = assetUpdateProposals[UUID.fromString(assetId)]
        return proposalList?.first { it.proposalId == proposalId }!!
    }

    override fun listActiveAsset(paramMap: Map<String, String>, pageable: Pageable): Page<Asset> {
        return assetRepository.findAll(CriteriaSpecBuilderUtil.buildAssetSpecification(paramMap), pageable)
    }

    override fun deleteAsset(assetId: String) {
        assetRepository.findById(assetId).orElseThrow {
            error("Asset Id:$assetId  does not exist")
        }
        assetRepository.deleteAsset(assetId)
    }

    override fun listOpenProposal(assetId: String, customerId: String?, proposalStatus: AssetProposalStatus?, action: AssetProposalAction?, actionOwner: String?): List<Any> {
        var proposals = assetUpdateProposals[UUID.fromString(assetId)]?: listOf<AssetProposalDto>()

        val openProposalStatuses = listOf(AssetProposalStatus.Proposed, AssetProposalStatus.Rejected, AssetProposalStatus.Retired, AssetProposalStatus.Deleted)
        if (customerId != null) {
                proposals = proposals.filter { it.customer?.id == customerId }.toList()
        }

        proposals = if(proposalStatus != null){
            proposals.filter { it.status == proposalStatus }.toList()
        }else{
            proposals.filter { it.status in openProposalStatuses }.toList()
        }

        proposals = if(action != null){
            proposals.filter { it.action == action }.toList()
        }else{
            proposals
        }

        proposals = if(actionOwner != null){
            proposals.filter { it.actionOwner == actionOwner }.toList()
        }else{
            proposals
        }
        return proposals
    }

    override fun acceptAssetProposal(assetId: String, proposalId: String, updatedBy: String): String {

        val proposalList: MutableList<AssetProposalDto>? = assetUpdateProposals[UUID.fromString(assetId)]
        val proposal = proposalList?.first { it.proposalId == proposalId }

        if(proposal?.status == AssetProposalStatus.Proposed){

            val asset = assetRepository.getOne(assetId)

            val locationUpdated = asset.site?.id != proposal.site?.id || asset.atDestination != proposal.atDestination
            val contractUpdated = !(asset.contracts.map{it.contractNbr}.toList() equalsIgnoreOrder proposal.contracts) //TODO:: Find all the Contract belongs to this Asset from Master Table
            val serviceUpdated = !(asset.services.map{it.serviceCategory}.toList() equalsIgnoreOrder proposal.services)
            val ownerUpdated = asset.customer?.id != proposal.customer?.id
            val serviceMismatched = false  // TODO: Scheduler to find out Service mismatch among Asset & Contract
            //asset.contracts.map{it.services.map}

            when (proposal.action) {
                AssetProposalAction.ISSUE -> assetRepository.save(
                    asset.copy(
                        status = AssetStatus.Initialized,
                        updatedBy = updatedBy,
                        updatedAt = LocalDateTime.now()
                    )
                )

                AssetProposalAction.UPDATE -> assetRepository.save(
                    asset.copy(
                        site = if(proposal.site != null) Site(proposal.site.id) else null,
                        softwareKeyId = proposal.softwareKeyId?: asset.softwareKeyId,
                        status = AssetStatus.Updated,
                        atDestination = proposal.atDestination,
                        updatedBy = updatedBy,
                        updatedAt = LocalDateTime.now()
                    )
                )

                AssetProposalAction.RETIRE -> {
                    if (proposal.retired != null && proposal.retired == true) {
                        assetRepository.save(
                            asset.copy(
                                status = AssetStatus.Retired,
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
            proposalList.add(assetProposal)
            proposalList.remove(proposal)

            val assetUpdated = assetRepository.getOne(assetId)
            val assetActivityDto = AssetActivityDto(
                historyStateId = UUID.randomUUID().toString(),
                services = if(serviceUpdated) proposal.services else null,
                actionOwner = getActionOwnerByRole(),
                status = assetUpdated.status,
                updatedAt = LocalDateTime.now(),
                contracts = if(contractUpdated) proposal.contracts else null,
                atDestination = if(locationUpdated) proposal.atDestination else null,
                site = if(locationUpdated) proposal.site else null,
                customer = if(ownerUpdated) proposal.customer else null,
                softwareKeyId = proposal.softwareKeyId,
                locationUpdated = locationUpdated,
                contractUpdated = contractUpdated,
                serviceUpdated = serviceUpdated,
                ownerUpdated = ownerUpdated,
                serviceMismatched = serviceMismatched
            )
            val historyList = assetHistoryList[UUID.fromString(assetId)]?: mutableListOf()
            historyList.add(assetActivityDto)
            assetHistoryList[UUID.fromString(assetId)] = historyList
        }else{
            throw DataIntegrityViolationException("Proposal not in valid status. Current Status: "+proposal?.status)
        }
        return assetId
    }

    override fun rejectAssetProposal(assetId: String, proposalId: String, updatedBy: String, rejectionReason: String?): String {
        val proposalList: MutableList<AssetProposalDto>? = assetUpdateProposals[UUID.fromString(assetId)]
        val proposal = proposalList?.first { it.proposalId == proposalId }

        if(proposal?.status == AssetProposalStatus.Proposed){
            val assetProposal = proposal.copy(status = AssetProposalStatus.Rejected, rejectionReason = rejectionReason)
            assetProposal.activityHistory.add(assetProposal.toAssetProposalActivity())
            proposalList.add(assetProposal)
        } else {
            throw DataIntegrityViolationException("proposal not in valid status. Current Status: "+proposal?.status)
        }
        return assetId
    }

    override fun automatedAssetCreateUpdate(assetRecord: AssetRecord, modifiedBy: String): String {
        val optionalAsset = assetRepository.findBySerialNbr(assetRecord.serialNbr)

        var customer : Customer? = null
        if(!assetRecord.customerNbr.isNullOrBlank()){
            customer = customerRepository.findByCustomerNbr(assetRecord.customerNbr!!).get()
        }

        var serviceProvider : ServiceProvider? = null
        if(!assetRecord.serviceProviderNbr.isNullOrBlank()){
            serviceProvider = serviceProviderRepository.findByProviderNbr(assetRecord.serviceProviderNbr!!).get()
        }

        var site: Site? = null
        if(!assetRecord.ncrSiteId.isNullOrBlank()){
            site = siteRepository.findByNcrSiteId(assetRecord.ncrSiteId!!).get()
        }

        val asset = if (optionalAsset.isPresent) {
            val serviceSet = assetRecord.services?.map{ Service(null, it, null, optionalAsset.get().id) }?.toMutableSet()
            assetRepository.save(optionalAsset.get().toUpdatedModel(modifiedBy, AssetStatus.Initialized, assetRecord, customer, serviceProvider, site, serviceSet))
        } else {
            val assetId = UUID.randomUUID().toString()
            val serviceSet = assetRecord.services?.map{ Service(null, it, null, assetId) }?.toMutableSet()
            assetRepository.save(assetRecord.toModel(assetId, modifiedBy, AssetStatus.Initialized, customer, serviceProvider, site, serviceSet))
        }
        return asset.id!!
    }

    override fun listActivityHistoryByAsset(assetId: String, filterMap: Map<String, String>): List<AssetActivityDto> {
        var activities = assetHistoryList[UUID.fromString(assetId)]?: listOf<AssetActivityDto>()

        val customerId = filterMap["customerId"]
        if (!customerId.isNullOrBlank()) {
            activities = activities.filter { it.customer?.id == customerId }.toList()
        }

        val status = filterMap["status"]
        if (!status.isNullOrBlank()){
            activities = activities.filter { it.status == AssetStatus.valueOf(status!!) }.toList()
        }

        val serviceProviderId = filterMap["serviceProviderId"]
        if (!serviceProviderId.isNullOrBlank()){
            activities = activities.filter { it.serviceProviderId == serviceProviderId }.toList()
        }

        val softwareKeyId = filterMap["softwareKeyId"]
        if (!softwareKeyId.isNullOrBlank()){
            activities = activities.filter { it.softwareKeyId == softwareKeyId }.toList()
        }

        val siteId = filterMap["siteId"]
        if (!siteId.isNullOrBlank()){
            activities = activities.filter { it.site?.id == siteId }.toList()
        }

        val atDestination = filterMap["atDestination"]
        if (!atDestination.isNullOrBlank()){
            activities = activities.filter { it.atDestination == ImpexUtil.toBooleanVal(atDestination) }.toList()
        }

        val retired = filterMap["retired"]
        if (!retired.isNullOrBlank()){
            activities = activities.filter { it.retired == ImpexUtil.toBooleanVal(retired) }.toList()
        }

        val contractUpdated = filterMap["contractUpdated"]
        if (!contractUpdated.isNullOrBlank()){
            activities = activities.filter { it.contractUpdated == ImpexUtil.toBooleanVal(contractUpdated) }.toList()
        }

        val serviceUpdated = filterMap["serviceUpdated"]
        if (!serviceUpdated.isNullOrBlank()){
            activities = activities.filter { it.serviceUpdated == ImpexUtil.toBooleanVal(serviceUpdated) }.toList()
        }

        val ownerUpdated = filterMap["ownerUpdated"]
        if (!ownerUpdated.isNullOrBlank()){
            activities = activities.filter { it.ownerUpdated == ImpexUtil.toBooleanVal(ownerUpdated) }.toList()
        }

        val serviceMismatched = filterMap["serviceMismatched"]
        if (!serviceMismatched.isNullOrBlank()){
            activities = activities.filter { it.serviceMismatched == ImpexUtil.toBooleanVal(serviceMismatched) }.toList()
        }

        val locationUpdated = filterMap["locationUpdated"]
        if (!locationUpdated.isNullOrBlank()){
            activities = activities.filter { it.locationUpdated == ImpexUtil.toBooleanVal(locationUpdated) }.toList()
        }

        return activities
    }

}