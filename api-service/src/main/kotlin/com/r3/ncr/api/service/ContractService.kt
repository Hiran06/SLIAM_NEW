package com.r3.ncr.api.service

import com.r3.ncr.api.client.dto.toContractData
import com.r3.ncr.api.corda.NodeRPCConnection
import com.r3.ncr.api.dto.ContractDto
import com.r3.ncr.api.dto.toModel
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.ContractDoc
import com.r3.ncr.api.model.Service
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import com.r3.ncr.api.service.import.data.ContractRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdateModel
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.contract.subflow.AutomatedContractIssueFlow
import com.r3.ncr.cordapp.flows.contract.AutomatedContractIssueUpdateFlow
import com.r3.ncr.cordapp.states.contract.ContractData
import com.r3.ncr.cordapp.states.contract.ContractStatus
import net.corda.core.messaging.FlowHandle
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.time.LocalDateTime
import java.util.*

interface ContractService {

    fun createContract(contractDto: ContractDto, createdBy: String): String
    fun createContractDoc(contractDoc: ContractDoc): String
    fun getContractById(contractId: String): Contract
    fun getContractDocById(contractDocId: String): ContractDoc
    fun listActiveContract(paramMap: Map<String, String>, pageable: Pageable): Page<Contract>
    fun deleteContract(contractId: String)
    fun getContractByCustomer(customerId: String, pageable: Pageable): Page<Contract>
    fun listContractDocs(contractId: String): List<ContractDoc>
    fun deleteContractDoc(contractDocId: String)
    fun proposeUpdate(contractId: String, modifiedContractDto: ContractDto, proposedBy: String): String
    fun listOpenProposal(contractId: String, contractDto: ContractDto): Page<Contract>
    fun acceptContractProposal(contractId: String, proposalId: String, updatedBy: String): Unit
    fun rejectUpdateProposal(contractId: String, proposalId: String, updatedBy: String, rejectionReason: String?): Unit
    fun reProposeUpdate(proposalId: String, modifiedContractDto: ContractDto): Unit
    fun automatedContractCreateUpdate(contractRecord: ContractRecord, modifiedBy: String): String

}

class ContractServiceImpl(
    private val contractRepository: ContractRepository,
    private val assetRepository: AssetRepository,
    private val customerRepository: CustomerRepository,
    private val contractDocRepository: ContractDocRepository,
    private val connectionWrap: NodeRPCConnection
) : ContractService {

    override fun createContract(contractDto: ContractDto, createdBy: String): String {
        if (contractRepository.findByContractNbr(contractDto.contractNbr!!).isPresent)
            throw DataIntegrityViolationException("Contract already exists with contractNbr ${contractDto.contractNbr}")

        val assets: MutableSet<Asset> = mutableSetOf()
        contractDto.assets.map {
            assets.add(assetRepository.findById(it.id!!).orElseThrow {
                error("Asset Id:${it.id}  does not exist")
            })
        }

        //val uuid = UUID.randomUUID().toString()
        val flow: FlowHandle<FlowResult<UUID>> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(
            AutomatedContractIssueFlow.Initiator::class.java, contractDto.toContractData())
        // Wait for the flow to complete
        val uuid = flow.returnValue.get()

        contractRepository.save(contractDto.toModel(createdBy, assets).copy(id = uuid.toString(), status = ContractStatus.PendingApproval))
        return uuid.toString()
    }

    override fun getContractById(contractId: String): Contract = contractRepository.findById(contractId).get()

    override fun getContractDocById(contractDocId: String): ContractDoc = contractDocRepository.findById(contractDocId).get()

    override fun listActiveContract(paramMap: Map<String, String>, pageable: Pageable): Page<Contract> {
        return contractRepository.findAll(CriteriaSpecBuilderUtil.buildContractSpecification(paramMap), pageable)
    }

    override fun getContractByCustomer(customerId: String, pageable: Pageable): Page<Contract> {
        return contractRepository.findByCustomerIdWithPagination(customerId, pageable)
    }


    override fun deleteContract(contractId: String) {
        contractRepository.findById(contractId).orElseThrow {
            error("Contract Id:$contractId  does not exist")
        }
        contractRepository.deleteContract(contractId)
    }

    override fun createContractDoc(contractDoc: ContractDoc): String {
        contractDocRepository.save(contractDoc)
        return contractDoc.id!!
    }

    override fun listContractDocs(contractId: String): List<ContractDoc> =
        contractDocRepository.listActiveContractDoc(contractId)

    override fun deleteContractDoc(contractDocId: String) {
        contractDocRepository.findById(contractDocId).orElseThrow {
            error("ContractDoc Id:$contractDocId  does not exist")
        }
        contractDocRepository.deleteContractDoc(contractDocId)
    }

    override fun proposeUpdate(contractId: String, modifiedContractDto: ContractDto, proposedBy: String): String {
        val contract = contractRepository.getOne(contractId)

        val updatedContract = contractRepository.save(
            contract.copy(
                category = modifiedContractDto.category?:contract.category,
                ncrId = modifiedContractDto.ncrId?:contract.ncrId,
                status = ContractStatus.PendingApproval,
                startDate = modifiedContractDto.startDate?:contract.startDate,
                endDate = modifiedContractDto.endDate?:contract.endDate,
                updatedBy = modifiedContractDto.updatedBy,
                updatedAt = LocalDateTime.now(),
                services = modifiedContractDto.services.map { Service(it.id, it.serviceCategory, contractId, null) }.toMutableSet()?: mutableSetOf()
            )
        )
        return updatedContract.id!!
    }

    override fun listOpenProposal(contractId: String, contractDto: ContractDto): Page<Contract> {
        TODO("Not yet implemented")
    }

    override fun acceptContractProposal(contractId: String, proposalId: String, updatedBy: String) {
        TODO("Not yet implemented")
    }

    override fun rejectUpdateProposal(contractId: String, proposalId: String, updatedBy: String, rejectionReason: String?) {
        TODO("Not yet implemented")
    }

    override fun reProposeUpdate(proposalId: String, modifiedContractDto: ContractDto) {
        TODO("Not yet implemented")
    }

    override fun automatedContractCreateUpdate(contractRecord: ContractRecord, modifiedBy: String): String {
        val customer = customerRepository.findByCustomerNbr(contractRecord.customerNbr!!).orElseThrow {
            error("Customer doesn't exist. customerNo: ${contractRecord.customerNbr}")
        }
        val assetList = assetRepository.findBySerialNbrIn(contractRecord.assets!!)

        //TODO :: Call to CorDapp flow to create/update
        val contractData: ContractData = contractRecord.toContractData(customer?.id)

        val flow: FlowHandle<FlowResult<UUID>> = connectionWrap.getNodeConnectionNodeByRole().proxy.startFlowDynamic(
            AutomatedContractIssueUpdateFlow.Initiator::class.java, contractData)
        val uuid = flow.returnValue.get().toString()
        val optionalContract = contractRepository.findById(uuid)

        val contract = if (optionalContract.isPresent) {
            val serviceSet = contractRecord.services.map{ Service(null, it, optionalContract.get().id, null) }.toMutableSet()
            contractRepository.save(optionalContract.get().toUpdateModel(modifiedBy, ContractStatus.Initialized, contractRecord, customer, assetList.toMutableSet(), serviceSet))
        } else {
            val contractId = UUID.randomUUID().toString()
            val serviceSet = contractRecord.services.map{ Service(null, it, contractId, null) }.toMutableSet()
            contractRepository.save(contractRecord.toModel(contractId, modifiedBy, ContractStatus.Initialized, customer, assetList.toMutableSet(), serviceSet))
        }
        return contract.id!!
    }

}

class StubContractService(
    private val contractRepository: ContractRepository,
    private val assetRepository: AssetRepository,
    private val customerRepository: CustomerRepository,
    private val contractDocRepository: ContractDocRepository
) : ContractService {

    override fun createContract(contractDto: ContractDto, createdBy: String): String {
        if (contractRepository.findByContractNbr(contractDto.contractNbr!!).isPresent)
            throw DataIntegrityViolationException("Contract already exists with contractNbr ${contractDto.contractNbr}")

        val assets: MutableSet<Asset> = mutableSetOf()
        contractDto.assets.map {
            assets.add(assetRepository.findById(it.id!!).orElseThrow {
                error("Asset Id:${it.id}  does not exist")
            })
        }
        val uuid = UUID.randomUUID().toString()
        contractRepository.save(contractDto.toModel(createdBy, assets).copy(id = uuid, status = ContractStatus.PendingApproval))
        return uuid
    }

    override fun getContractById(contractId: String): Contract = contractRepository.findById(contractId).get()

    override fun getContractDocById(contractDocId: String): ContractDoc = contractDocRepository.findById(contractDocId).get()

    override fun listActiveContract(paramMap: Map<String, String>, pageable: Pageable): Page<Contract> {
        return contractRepository.findAll(CriteriaSpecBuilderUtil.buildContractSpecification(paramMap), pageable)
    }

    override fun getContractByCustomer(customerId: String, pageable: Pageable): Page<Contract> {
        return contractRepository.findByCustomerIdWithPagination(customerId, pageable)
    }


    override fun deleteContract(contractId: String) {
        contractRepository.findById(contractId).orElseThrow {
            error("Contract Id:$contractId  does not exist")
        }
        contractRepository.deleteContract(contractId)
    }

    override fun createContractDoc(contractDoc: ContractDoc): String {
        contractDocRepository.save(contractDoc)
        return contractDoc.id!!
    }

    override fun listContractDocs(contractId: String): List<ContractDoc> =
        contractDocRepository.listActiveContractDoc(contractId)

    override fun deleteContractDoc(contractDocId: String) {
        contractDocRepository.findById(contractDocId).orElseThrow {
            error("ContractDoc Id:$contractDocId  does not exist")
        }
        contractDocRepository.deleteContractDoc(contractDocId)
    }

    override fun proposeUpdate(contractId: String, modifiedContractDto: ContractDto, proposedBy: String): String {
        val contract = contractRepository.getOne(contractId)

        val contractUpdated = contractRepository.save(
            contract.copy(
                category = modifiedContractDto.category?:contract.category,
                ncrId = modifiedContractDto.ncrId?:contract.ncrId,
                status = modifiedContractDto.status?:contract.status,
                startDate = modifiedContractDto.startDate?:contract.startDate,
                endDate = modifiedContractDto.endDate?:contract.endDate,
                updatedBy = proposedBy,
                updatedAt = LocalDateTime.now(),
                services = modifiedContractDto.services.map { Service(it.id, it.serviceCategory, contractId, null) }.toMutableSet()?: mutableSetOf()
            )
        )
        return contractUpdated.id!!
    }

    override fun listOpenProposal(contractId: String, contractDto: ContractDto): Page<Contract> {
        TODO("Not yet implemented")
    }

    override fun acceptContractProposal(contractId: String, proposalId: String, updatedBy: String) {
        TODO("Not yet implemented")
    }

    override fun rejectUpdateProposal(contractId: String, proposalId: String, updatedBy: String, rejectionReason: String?) {
        TODO("Not yet implemented")
    }

    override fun reProposeUpdate(proposalId: String, modifiedContractDto: ContractDto) {
        TODO("Not yet implemented")
    }

    override fun automatedContractCreateUpdate(contractRecord: ContractRecord, modifiedBy: String): String {
        val customer = customerRepository.findByCustomerNbr(contractRecord.customerNbr!!).orElseThrow {
            error("Customer doesn't exist. customerNo: ${contractRecord.customerNbr}")
        }
        val assetList = assetRepository.findBySerialNbrIn(contractRecord.assets!!)
        val optionalContract = contractRepository.findByContractNbr(contractRecord.contractNbr!!)
        val contract = if (optionalContract.isPresent) {
            val serviceSet = contractRecord.services.map{ Service(null, it, optionalContract.get().id, null) }.toMutableSet()
            contractRepository.save(optionalContract.get().toUpdateModel(modifiedBy, ContractStatus.Initialized, contractRecord, customer, assetList.toMutableSet(), serviceSet))
        } else {
            val contractId = UUID.randomUUID().toString()
            val serviceSet = contractRecord.services.map{ Service(null, it, contractId, null) }.toMutableSet()
            contractRepository.save(contractRecord.toModel(contractId, modifiedBy, ContractStatus.Initialized, customer, assetList.toMutableSet(), serviceSet))
        }
        return contract.id!!
    }

}