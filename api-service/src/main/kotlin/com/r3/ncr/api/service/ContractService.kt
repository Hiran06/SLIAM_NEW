package com.r3.ncr.api.service

import com.r3.ncr.api.client.dto.toContractData
import com.r3.ncr.api.dto.ContractDto
import com.r3.ncr.api.dto.toModel
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.contract.ContractIssueUpdateFlow
import com.r3.ncr.cordapp.states.contract.ContractIdentifier
import com.r3.ncr.cordapp.states.contract.ContractStatus
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.messaging.FlowHandle
import net.corda.core.utilities.getOrThrow
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.time.LocalDateTime
import java.util.*

interface ContractService {

    fun createContract(contractDto: ContractDto, createdBy: String): ContractIdentifier?
    fun proposeUpdate(contractId: String, modifiedContractDto: ContractDto, proposedBy: String): String
    fun getContractById(contractId: String): Contract
    fun listActiveContract(paramMap: Map<String, String>, pageable: Pageable): Page<Contract>
    fun deleteContract(contractId: String)
    fun onLedgerContractCreateUpdate(contract: Contract, contractId: String): ContractIdentifier

}

class ContractServiceImpl(
    private val contractRepository: ContractRepository,
    private val assetRepository: AssetRepository,
    private val customerRepository: CustomerRepository,
    private val contractDocRepository: ContractDocRepository,
    private val ncrRpcConnection: CordaRPCConnection,
    private val customerRpcConnection: CordaRPCConnection
) : ContractService {

    companion object {
        val logger: Logger = LoggerFactory.getLogger(ContractServiceImpl::class.java)
    }

    override fun createContract(contractDto: ContractDto, createdBy: String): ContractIdentifier? {
        if (contractRepository.findByContractNbr(contractDto.contractNbr!!).isPresent)
            throw DataIntegrityViolationException("Contract already exists with contractNbr ${contractDto.contractNbr}")

        val assets: MutableSet<Asset> = mutableSetOf()
        contractDto.assets.map {
            assets.add(assetRepository.findById(it.id!!).orElseThrow {
                error("Asset Id:${it.id}  does not exist")
            })
        }

        val contractUUID = UUID.randomUUID()
        val flow: FlowHandle<FlowResult<ContractIdentifier>> = ncrRpcConnection.proxy.startFlowDynamic(
            ContractIssueUpdateFlow.Initiator::class.java, contractDto.toContractData(contractUUID))
        // Wait for the flow to complete
        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code) {
            contractRepository.save(contractDto.toModel(createdBy, assets).copy(id = contractUUID.toString(), status = ContractStatus.Initialized))
            flowResult.result
        }else {
            throw DataIntegrityViolationException("Reason: Code- "+flowResult.code+" Message- "+flowResult.msg, flowResult.e)
        }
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
                entitlements = modifiedContractDto.services.map { Entitlement(it.id, it.serviceCategory, contractId, null) }.toMutableSet()?: mutableSetOf()
            )
        )

        val flow: FlowHandle<FlowResult<ContractIdentifier>> = ncrRpcConnection.proxy.startFlowDynamic(
            ContractIssueUpdateFlow.Initiator::class.java, contract.toContractData(UUID.fromString(contractId)))

        val flowResult = flow.returnValue.getOrThrow()
        var contractIdentifier: ContractIdentifier? = null
        when (flowResult.code) {
            StatusCode.SUCCESS.code -> {
                contractIdentifier = flowResult.result!!
                logger.info("Flow succeeded for contract id ${contractIdentifier.contractId}")
                contractRepository.updateStatus(contractId, contractIdentifier.status)
            }
            StatusCode.DUPLICATE_ASSET.code -> {
                logger.info("Flow aborted: ${flowResult.msg}")
                throw DataIntegrityViolationException("Reason: "+flowResult.code)
            }
            else -> {
                throw DataIntegrityViolationException("Reason: "+flowResult.code)
            }
        }

        return updatedContract.id!!
    }

    override fun getContractById(contractId: String): Contract = contractRepository.findById(contractId).get()

    override fun listActiveContract(paramMap: Map<String, String>, pageable: Pageable): Page<Contract> {
        return contractRepository.findAll(CriteriaSpecBuilderUtil.buildContractSpecification(paramMap), pageable)
    }

    override fun deleteContract(contractId: String) {
        contractRepository.findById(contractId).orElseThrow {
            error("Contract Id:$contractId  does not exist")
        }
        contractRepository.deleteContract(contractId)
    }

    override fun onLedgerContractCreateUpdate(contract: Contract, contractId: String): ContractIdentifier {
        val flow: FlowHandle<FlowResult<ContractIdentifier>> = ncrRpcConnection.proxy.startFlowDynamic(
            ContractIssueUpdateFlow.Initiator::class.java, contract.toContractData(UUID.fromString(contractId)))

        val flowResult = flow.returnValue.getOrThrow()
        var contractIdentifier: ContractIdentifier? = null
        when (flowResult.code) {
            StatusCode.SUCCESS.code -> {
                contractIdentifier = flowResult.result!!
                logger.info("Flow succeeded for contract id ${contractIdentifier.contractId}")
                contractRepository.setLedgerId(contractId, contractIdentifier.ledgerId.toString())
                contractRepository.updateStatus(contractId, contractIdentifier.status)
            }
            StatusCode.DUPLICATE_ASSET.code -> {
                logger.info("Flow aborted: ${flowResult.msg}")
                throw DataIntegrityViolationException("Reason: "+flowResult.code)
            }
            else -> {
                throw DataIntegrityViolationException("Reason: "+flowResult.code)
            }
        }

        return contractIdentifier
    }

}

class StubContractService(
    private val contractRepository: ContractRepository,
    private val assetRepository: AssetRepository,
    private val customerRepository: CustomerRepository,
    private val contractDocRepository: ContractDocRepository
) : ContractService {

    override fun createContract(contractDto: ContractDto, createdBy: String): ContractIdentifier {
        if (contractRepository.findByContractNbr(contractDto.contractNbr!!).isPresent)
            throw DataIntegrityViolationException("Contract already exists with contractNbr ${contractDto.contractNbr}")

        val assets: MutableSet<Asset> = mutableSetOf()
        contractDto.assets.map {
            assets.add(assetRepository.findById(it.id!!).orElseThrow {
                error("Asset Id:${it.id}  does not exist")
            })
        }
        val contractUUID = UUID.randomUUID()
        contractRepository.save(contractDto.toModel(createdBy, assets).copy(id = contractUUID.toString(), status = ContractStatus.Initialized))
        return ContractIdentifier(contractUUID, UUID.randomUUID(), ContractStatus.Initialized)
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
                entitlements = modifiedContractDto.services.map { Entitlement(it.id, it.serviceCategory, contractId, null) }.toMutableSet()?: mutableSetOf()
            )
        )
        return contractUpdated.id!!
    }

    override fun getContractById(contractId: String): Contract = contractRepository.findById(contractId).get()

    override fun listActiveContract(paramMap: Map<String, String>, pageable: Pageable): Page<Contract> {
        return contractRepository.findAll(CriteriaSpecBuilderUtil.buildContractSpecification(paramMap), pageable)
    }

    override fun deleteContract(contractId: String) {
        contractRepository.findById(contractId).orElseThrow {
            error("Contract Id:$contractId  does not exist")
        }
        contractRepository.deleteContract(contractId)
    }

    override fun onLedgerContractCreateUpdate(contract: Contract, contractId: String): ContractIdentifier {
        val status = when (contract.status) {
            ContractStatus.OffLedgerCreated -> {
                ContractStatus.Initialized
            }
            ContractStatus.OffLedgerUpdated -> {
                ContractStatus.Updated
            }
            else -> {
                throw DataIntegrityViolationException("contract not in valid Status ${contract.status}")
            }
        }

        contractRepository.updateStatus(contractId, status)
        return ContractIdentifier(UUID.fromString(contractId), UUID.randomUUID(), status)
    }

}