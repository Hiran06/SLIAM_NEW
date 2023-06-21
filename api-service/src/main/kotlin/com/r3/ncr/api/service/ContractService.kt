package com.r3.ncr.api.service

import com.r3.ncr.api.client.dto.*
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
import com.r3.ncr.cordapp.states.contract.ContractIdentifier
import com.r3.ncr.cordapp.states.contract.ContractState
import com.r3.ncr.cordapp.states.contract.ContractStatus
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
import java.time.LocalDateTime
import java.util.*

interface ContractService {

    fun getContractById(contractId: String): ContractDto
    fun listContract(paramMap: Map<String, String>, pageable: Pageable): Page<ContractDto>
    fun onLedgerContractCreateUpdate(contract: Contract, contractId: String): ContractIdentifier
    fun listActivityHistoryByContract(
        contractId: String,
        filterMap: Map<String, String>,
        pageable: Pageable
    ): Page<ContractHistoryDto>

}

class ContractServiceImpl(
    private val contractRepository: ContractRepository,
    private val customerRepository: CustomerRepository,
    private val ncrRpcConnection: CordaRPCConnection
) : ContractService {

    companion object {
        val logger: Logger = LoggerFactory.getLogger(ContractServiceImpl::class.java)
    }

    override fun getContractById(contractId: String): ContractDto {
        val nodeRpcConnection = ncrRpcConnection
        val flow: FlowHandle<FlowResult<ContractState?>> = nodeRpcConnection.proxy.startFlowDynamic(
            ContractQueryFlows.GetContractById::class.java,
            contractId
        )

        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code && flowResult.result != null) {

            val contractDto = flowResult.result!!.customerId.let { customerNbr ->
                val customer = customerRepository.findByCustomerNbr(customerNbr)
                flowResult.result!!.toContractDto().copy(customer = customer?.toCustomerDto())
            }

            contractRepository.findByContractNbrAndContractModifier(
                contractDto.contractNbr!!,
                contractDto.contractModifier!!
            )?.let { contract ->
                contractDto.copy(
                    category = contract.category,
                    ncrId = contract.ncrId,
                    startDate = contract.startDate,
                    endDate = contract.endDate
                )
            } ?: contractDto
        } else {
            throw DataIntegrityViolationException(
                "Reason: Code- " + flowResult.code + " Message- " + flowResult.msg,
                flowResult.e
            )
        }
    }

    override fun listContract(filterMap: Map<String, String>, pageable: Pageable): Page<ContractDto> {
        val flow: FlowHandle<FlowResult<Vault.Page<ContractState>>> = ncrRpcConnection.proxy
            .startFlowDynamic(
                ContractQueryFlows.ListContractsByFilters::class.java, filterMap,
                PageSpecification(pageNumber = pageable.pageNumber + 1, pageSize = pageable.pageSize)
            )
        // Wait for the flow to complete
        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code) {
            val results = flowResult.result?.states?.map { it.state.data.toContractDto() } ?: emptyList()
            PageImpl<ContractDto>(results, pageable, flowResult.result?.totalStatesAvailable ?: 0L)
        } else {
            throw DataIntegrityViolationException("Reason: " + flowResult.code + " Message: " + flowResult.msg + " " + flowResult.e?.formatMessage())
        }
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
        filterMap: Map<String, String>,
        pageable: Pageable
    ): Page<ContractHistoryDto> {
        val flow: FlowHandle<FlowResult<Vault.Page<ContractState>>> = ncrRpcConnection.proxy
            .startFlowDynamic(
                ContractQueryFlows.ListActivityHistoryByContractId::class.java, contractId, filterMap,
                PageSpecification(pageNumber = pageable.pageNumber + 1, pageSize = pageable.pageSize)
            )
        // Wait for the flow to complete
        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code) {
            val results = flowResult.result?.states?.map { it.state.data.toContractHistoryDto() } ?: emptyList()
            PageImpl<ContractHistoryDto>(results, pageable, flowResult.result?.totalStatesAvailable ?: 0L)
        } else {
            throw DataIntegrityViolationException("Reason: " + flowResult.code + " Message: " + flowResult.msg + " " + flowResult.e?.formatMessage())
        }
    }

}

class StubContractService(
    private val contractRepository: ContractRepository
) : ContractService {

    private val contractHistoryMap: MutableMap<UUID, MutableList<ContractHistoryDto>> = HashMap()

    override fun getContractById(contractId: String): ContractDto =
        contractRepository.findById(contractId).get().toContractDto()

    override fun listContract(paramMap: Map<String, String>, pageable: Pageable): Page<ContractDto> {
        val contractPage =
            contractRepository.findAll(CriteriaSpecBuilderUtil.buildContractSpecification(paramMap), pageable)
        return PageImpl<ContractDto>(
            contractPage.content.map { it.toContractDto() },
            pageable,
            contractPage.count().toLong()
        )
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
        filterMap: Map<String, String>,
        pageable: Pageable
    ): Page<ContractHistoryDto> {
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

        val totalItems: Int = history.count()
        val fromIndex: Int = pageable.pageNumber * pageable.pageSize
        var toIndex: Int = fromIndex + pageable.pageSize
        val pageElements = if (fromIndex <= totalItems) {
            if (toIndex > totalItems) {
                toIndex = totalItems
            }
            history.subList(fromIndex, toIndex)
        } else {
            Collections.emptyList()
        }
        return PageImpl<ContractHistoryDto>(pageElements, pageable, pageElements.count().toLong())
    }

    private fun addToHistory(contractId: UUID, contractHistoryDto: ContractHistoryDto) {
        val historyList = contractHistoryMap[contractId] ?: mutableListOf()
        historyList.add(contractHistoryDto)
        contractHistoryMap[contractId] = historyList
    }

}