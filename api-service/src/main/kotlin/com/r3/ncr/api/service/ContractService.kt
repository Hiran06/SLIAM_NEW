package com.r3.ncr.api.service

import com.r3.ncr.api.client.dto.toContractData
import com.r3.ncr.api.client.dto.toContractHistoryDto
import com.r3.ncr.api.dto.ContractHistoryDto
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.contract.ContractIssueUpdateFlow
import com.r3.ncr.cordapp.flows.query.AssetQueryFlows
import com.r3.ncr.cordapp.flows.query.ContractQueryFlows
import com.r3.ncr.cordapp.states.contract.ContractIdentifier
import com.r3.ncr.cordapp.states.contract.ContractState
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.messaging.FlowHandle
import net.corda.core.utilities.getOrThrow
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.util.*

interface ContractService {

    fun getContractById(contractId: String): Contract
    fun listContract(paramMap: Map<String, String>, pageable: Pageable): Page<Contract>
    fun onLedgerContractCreateUpdate(contract: Contract, contractId: String): ContractIdentifier
    fun listActivityHistoryByContract(contractId: String, filterMap: Map<String, String>): List<ContractHistoryDto>

}

class ContractServiceImpl(
    private val contractRepository: ContractRepository,
    private val ncrRpcConnection: CordaRPCConnection
) : ContractService {

    companion object {
        val logger: Logger = LoggerFactory.getLogger(ContractServiceImpl::class.java)
    }

    override fun getContractById(contractId: String): Contract = contractRepository.findById(contractId).get()

    override fun listContract(paramMap: Map<String, String>, pageable: Pageable): Page<Contract> {
        return contractRepository.findAll(CriteriaSpecBuilderUtil.buildContractSpecification(paramMap), pageable)
    }

    override fun onLedgerContractCreateUpdate(contract: Contract, contractId: String): ContractIdentifier {
        val flow: FlowHandle<FlowResult<ContractIdentifier>> = ncrRpcConnection.proxy.startFlowDynamic(
            ContractIssueUpdateFlow.Initiator::class.java, contract.toContractData(UUID.fromString(contractId))
        )

        val flowResult = flow.returnValue.getOrThrow()
        var contractIdentifier: ContractIdentifier? = null
        when (flowResult.code) {
            StatusCode.SUCCESS.code -> {
                contractIdentifier = flowResult.result!!
                logger.info("Flow succeeded for contract id ${contractIdentifier.contractId}")
                contractRepository.saveAndFlush(contract.copy(ledgerId = contractIdentifier.ledgerId.toString()))
            }

            StatusCode.DUPLICATE_CONTRACT.code -> {
                logger.info("Flow aborted: ${flowResult.msg}")
                throw DataIntegrityViolationException("Reason: " + flowResult.code)
            }

            else -> {
                throw DataIntegrityViolationException("Reason: " + flowResult.code+" Message: "+flowResult.msg)
            }
        }

        return contractIdentifier
    }

    override fun listActivityHistoryByContract(
        contractId: String,
        filterMap: Map<String, String>
    ): List<ContractHistoryDto> {
        val flow: FlowHandle<FlowResult<List<ContractState>>> = ncrRpcConnection.proxy
            .startFlowDynamic(ContractQueryFlows.ListActivityHistoryByContractId::class.java, contractId, filterMap)
        // Wait for the flow to complete
        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code) {
            flowResult.result!!.map { it.toContractHistoryDto() }
        } else {
            throw DataIntegrityViolationException(
                "Reason: Code- " + flowResult.code + " Message- " + flowResult.msg,
                flowResult.e!!
            )
        }
    }

}

class StubContractService(
    private val contractRepository: ContractRepository,
    private val assetRepository: AssetRepository,
    private val customerRepository: CustomerRepository
) : ContractService {

    override fun getContractById(contractId: String): Contract = contractRepository.findById(contractId).get()

    override fun listContract(paramMap: Map<String, String>, pageable: Pageable): Page<Contract> {
        return contractRepository.findAll(CriteriaSpecBuilderUtil.buildContractSpecification(paramMap), pageable)
    }

    override fun onLedgerContractCreateUpdate(contract: Contract, contractId: String): ContractIdentifier {
        contractRepository.saveAndFlush(contract)
        return ContractIdentifier(UUID.fromString(contractId), UUID.randomUUID(), contract.status!!)
    }

    override fun listActivityHistoryByContract(
        contractId: String,
        filterMap: Map<String, String>
    ): List<ContractHistoryDto> {
        TODO("Not yet implemented")
    }

}