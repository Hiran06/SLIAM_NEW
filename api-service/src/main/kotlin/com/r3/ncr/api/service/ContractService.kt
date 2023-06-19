package com.r3.ncr.api.service

import com.r3.ncr.api.client.dto.toContractData
import com.r3.ncr.api.client.dto.toContractHistoryDto
import com.r3.ncr.api.dto.*
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractAssetsRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.contract.ContractIssueUpdateFlow
import com.r3.ncr.cordapp.flows.equalsIgnoreOrder
import com.r3.ncr.cordapp.flows.query.ContractQueryFlows
import com.r3.ncr.cordapp.flows.toBooleanVal
import com.r3.ncr.cordapp.states.asset.AssetStatus
import com.r3.ncr.cordapp.states.contract.ContractIdentifier
import com.r3.ncr.cordapp.states.contract.ContractState
import com.r3.ncr.cordapp.states.contract.ContractStatus
import com.r3.ncr.cordapp.util.Parties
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
        var contractIdentifier: ContractIdentifier
        when (flowResult.code) {
            StatusCode.SUCCESS.code -> {
                contractIdentifier = flowResult.result!!
                logger.info("Flow succeeded for contract id ${contractIdentifier.contractId}")
                contractRepository.saveAndFlush(contract.copy(ledgerId = contractIdentifier.ledgerId.toString()))
            }

            StatusCode.NOTHING_TO_UPDATE.code -> {
                logger.info("Flow aborted: ${flowResult.msg}")
                contractIdentifier = flowResult.result!!
                contractRepository.saveAndFlush(contract.copy(ledgerId = contractIdentifier.ledgerId.toString()))
            }

            StatusCode.DUPLICATE_CONTRACT.code -> {
                logger.info("Flow aborted: ${flowResult.msg}")
                throw DataIntegrityViolationException("Reason: " + flowResult.code + " Message: " + flowResult.msg + " " + flowResult.e?.formatMessage())
            }

            else -> {
                throw DataIntegrityViolationException("Reason: " + flowResult.code + " Message: " + flowResult.msg)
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
            throw DataIntegrityViolationException("Reason: " + flowResult.code + " Message: " + flowResult.msg + " " + flowResult.e?.formatMessage())
        }
    }

}

class StubContractService(
    private val contractRepository: ContractRepository,
    private val contractAssetRepository: ContractAssetsRepository,
    private val assetRepository: AssetRepository,
    private val customerRepository: CustomerRepository
) : ContractService {

    private val contractHistoryMap: MutableMap<UUID, MutableList<ContractHistoryDto>> = HashMap()

    override fun getContractById(contractId: String): Contract = contractRepository.findById(contractId).get()

    override fun listContract(paramMap: Map<String, String>, pageable: Pageable): Page<Contract> {
        return contractRepository.findAll(CriteriaSpecBuilderUtil.buildContractSpecification(paramMap), pageable)
    }

    override fun onLedgerContractCreateUpdate(modifiedContract: Contract, contractId: String): ContractIdentifier {
        var assetUpdated = false
        var serviceUpdated = false
        var customer: CustomerDto? = modifiedContract.customer?.toCustomerDto()

        val oldContractOptional: Optional<Contract> = contractRepository.findById(contractId)
        if (oldContractOptional.isPresent) {
            val oldContract = oldContractOptional.get()
            serviceUpdated = !(modifiedContract.entitlements.map { it.serviceNbr }
                .toList() equalsIgnoreOrder oldContract.entitlements.map { it.serviceNbr }.toList())

        }

        val contractHistoryDto = ContractHistoryDto(
            historyStateId = UUID.randomUUID().toString(),
            services = if (serviceUpdated) modifiedContract.entitlements.map { it.serviceNbr!! } else null,
            actionOwner = Parties.NCR.partyName,
            status = modifiedContract.status,
            updatedAt = LocalDateTime.now(),
            customer = customer,
            serviceUpdated = serviceUpdated,
            assetUpdated = assetUpdated
        )

        addToHistory(UUID.fromString(contractId), contractHistoryDto)
        contractRepository.saveAndFlush(modifiedContract.copy(ledgerId = UUID.randomUUID().toString()))
        return ContractIdentifier(UUID.fromString(contractId), UUID.randomUUID(), modifiedContract.status!!)
    }

    override fun listActivityHistoryByContract(
        contractId: String,
        filterMap: Map<String, String>
    ): List<ContractHistoryDto> {
        var history = contractHistoryMap[UUID.fromString(contractId)] ?: listOf<ContractHistoryDto>()

        val customerId = filterMap["customerId"]
        if (!customerId.isNullOrBlank()) {
            history = history.filter { it.customer?.id == customerId }.toList()
        }

        val status = filterMap["status"]
        if (!status.isNullOrBlank()) {
            history = history.filter { it.status == ContractStatus.valueOf(status!!) }.toList()
        }

        val serviceUpdated = filterMap["serviceUpdated"]
        if (!serviceUpdated.isNullOrBlank()) {
            history = history.filter { it.serviceUpdated == serviceUpdated!!.toBooleanVal() }.toList()
        }

        return history
    }

    private fun addToHistory(contractId: UUID, contractHistoryDto: ContractHistoryDto) {
        val historyList = contractHistoryMap[contractId] ?: mutableListOf()
        historyList.add(contractHistoryDto)
        contractHistoryMap[contractId] = historyList
    }

}