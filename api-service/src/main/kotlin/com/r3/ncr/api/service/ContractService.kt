package com.r3.ncr.api.service

import com.r3.ncr.api.client.dto.AssetDataWrapper
//import com.r3.ncr.api.client.dto.toContractData
import com.r3.ncr.api.client.dto.toContractDto
import com.r3.ncr.api.client.dto.toContractHistoryDto
import com.r3.ncr.api.dto.*
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.EntitlementRepository
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.contract.ContractIssueUpdateFlow
import com.r3.ncr.cordapp.flows.equalsIgnoreOrder
import com.r3.ncr.cordapp.flows.query.ContractQueryFlows
import com.r3.ncr.cordapp.flows.toBooleanVal
import com.r3.ncr.cordapp.states.asset.IBStatus
import com.r3.ncr.cordapp.states.contract.ContractData
import com.r3.ncr.cordapp.states.contract.ContractIdentifier
import com.r3.ncr.cordapp.states.contract.ContractState
import com.r3.ncr.cordapp.states.contract.ContractStatus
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
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor
import java.time.Duration
import java.time.LocalDateTime
import java.util.*
import java.util.concurrent.Future

interface ContractService {

    fun getContractById(contractId: String): ContractDto

    fun getContractByIdForAudit(contract: ContractDto): ContractDto

    fun getContractFromOffLedgerById(contractId: String): Contract?

    fun getContractsForAsset(assetId: String): List<Contract>

    fun getContractFromLedger(contractIdentifier: String): ContractState

    fun listContract(paramMap: Map<String, String>, pageable: Pageable): Page<ContractDto>

    fun onLedgerContractCreateUpdate(
        contracts: List<Contract>, assetEntitlementsMap: Map<String, MutableSet<Entitlement>> = emptyMap()
    )

    fun listActivityHistoryByContract(
        contractId: String, filterMap: Map<String, String>, pageable: Pageable
    ): Page<ContractHistoryDto>

}

class ContractServiceImpl(
    private val contractRepository: ContractRepository,
    private val assetRepository: AssetRepository,
    private val customerRepository: CustomerRepository,
    private val entitlementRepository: EntitlementRepository,
    private val ncrRpcConnection: CordaRPCConnection,
    private val assetService: AssetService,
    private val threadPoolTaskExecutor: ThreadPoolTaskExecutor,
    private val assetFlowBatchCount: Int
) : ContractService {

    companion object {
        val logger: Logger = LoggerFactory.getLogger(this::class.java)
    }

    override fun getContractFromOffLedgerById(contractId: String): Contract? =
        contractRepository.findByContractId(contractId)

    override fun getContractsForAsset(assetId: String): List<Contract> {
        return contractRepository.findContractForAsset(assetId)
    }

    override fun getContractFromLedger(contractIdentifier: String): ContractState {
        val parts = contractIdentifier.split("-")
        val contractModifier = parts[0]
        val contractNumber = parts[1]

        val nodeRpcConnection = ncrRpcConnection
        val flow: FlowHandle<FlowResult<ContractState?>> = nodeRpcConnection.proxy.startFlowDynamic(
            ContractQueryFlows.GetContractByContractNbrAndModifier::class.java,
            contractNumber, contractModifier
        )
        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code && flowResult.result != null) {
            flowResult.result!!
        } else {
            throw DataIntegrityViolationException(
                "Reason: Code- " + flowResult.code + " Message- " + flowResult.msg, flowResult.e
            )
        }
    }

    override fun getContractById(contractId: String): ContractDto {
        val contract = contractRepository.findByContractId(contractId)
        val services = entitlementRepository.findDistinctServicesByContractId(contractId)
        val assets = services.mapNotNull { it.assetId }.toSet()
        
        val contractIdentifier = "${contract?.contractNbr}-${contract?.contractModifier}"

        if(contract == null){
            throw DataIntegrityViolationException(
                " Message- Contract does not exists"
            )
        }else{
            return contract.toContractDto().copy(
                services = services.map { it.toEntitlementDto().copy(contractIdentifier = contractIdentifier) },
                assets = assets.map { it.toAssetDto() }
            )
        }
    }

    override fun getContractByIdForAudit(contract: ContractDto): ContractDto{
        val nodeRpcConnection = ncrRpcConnection
        val flow: FlowHandle<FlowResult<ContractState?>> = nodeRpcConnection.proxy.startFlowDynamic(
            ContractQueryFlows.GetContractById::class.java, contract.id!!
        )

        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code && flowResult.result != null) {
            val assets =  flowResult.result!!.assets.map {
                AssetDto(
                    id = it.assetId,
                    itemInstance = it.itemInstanceNbr,
                    assetServiceStatus = it.status,
                    endDate = it.endDate
                )
            }
            val contractIdentifier = "${contract.contractNbr}-${contract.contractModifier}"
            val updatedServices = contract.services.map { it.copy(contractIdentifier = contractIdentifier) }
            contract.copy(assets = assets, services = updatedServices)
        } else {
            throw DataIntegrityViolationException(
                "Reason: Code- " + flowResult.code + " Message- " + flowResult.msg, flowResult.e
            )
        }
    }

    override fun listContract(paramMap: Map<String, String>, pageable: Pageable): Page<ContractDto> {
        val contractPage = contractRepository.findAll(
            CriteriaSpecBuilderUtil.buildContractSpecification(paramMap), 
            pageable
        )
        return PageImpl<ContractDto>(
            contractPage.content.map { it.toContractDto() }, 
            pageable, 
            contractPage.totalElements
        )
    }

    override fun onLedgerContractCreateUpdate(
        contracts: List<Contract>, assetEntitlementsMap: Map<String, MutableSet<Entitlement>>
    ) {
        val startTimeStamp = LocalDateTime.now()

        val contractDataMap = contracts.associateBy { it.contractModifier + it.contractNbr }
        val contractDataList = emptyList<ContractData>()//contracts.map { it.toContractData() }

        val flow: FlowHandle<List<FlowResult<ContractIdentifier>>> = ncrRpcConnection.proxy.startFlowDynamic(
            ContractIssueUpdateFlow.Initiator::class.java, contractDataList
        )

        val flowResults = flow.returnValue.getOrThrow()
        val contractList = mutableListOf<Contract>()

        flowResults.forEach { flowResult ->
            val contractIdentifier = flowResult.result
            if (contractIdentifier != null) {
                handleFlowResult(
                    flowResult, contractIdentifier, contractDataMap, contracts, contractList, assetEntitlementsMap
                )
            } else {
                handleFlowError(flowResult)
            }
        }

        if (contracts.size > 1) {
            contractRepository.saveAll(contractList)
            contractRepository.flush()
        }

        logExecutionTime(startTimeStamp)
    }

    private fun handleFlowResult(
        flowResult: FlowResult<ContractIdentifier>,
        contractIdentifier: ContractIdentifier,
        contractDataMap: Map<String, Contract>,
        contracts: List<Contract>,
        contractList: MutableList<Contract>,
        assetEntitlementsMap: Map<String, MutableSet<Entitlement>>
    ) {
        val contract = contractDataMap[contractIdentifier.contractModifier + contractIdentifier.contractNbr]!!
        val updatedContract = contract.copy(
            id = contractIdentifier.contractId.toString(),
            ledgerId = contractIdentifier.ledgerId.toString(),
            updatedAt = LocalDateTime.now()
        )

        when (flowResult.code) {
            StatusCode.SUCCESS.code, StatusCode.NOTHING_TO_UPDATE.code -> {
                logger.info("Flow response: ${flowResult.msg} for contract ${contractIdentifier.contractNbr}-${contractIdentifier.contractModifier}")
                if (contracts.size > 1) {
                    contractList.add(updatedContract)
                } else {
                    saveAndProcessContract(updatedContract, assetEntitlementsMap)
                }
            }
            StatusCode.DUPLICATE_CONTRACT.code -> {
                logger.error("Flow aborted for contract ${contractIdentifier.contractNbr}-${contractIdentifier.contractModifier}: ${flowResult.msg}")
            }
            else -> {
                logger.error("Reason: ${flowResult.code} Message: ${flowResult.msg}")
            }
        }
    }

    private fun saveAndProcessContract(
        contract: Contract,
        assetEntitlementsMap: Map<String, MutableSet<Entitlement>>
    ) {
        val savedContract = contractRepository.saveAndFlush(contract)
        logger.info("Contract ${contract.contractNbr}-${contract.contractModifier} saved and processed.")
        updateOnLedgerAssetServiceContract(savedContract, assetEntitlementsMap)
    }

    private fun handleFlowError(flowResult: FlowResult<ContractIdentifier>) {
        logger.error("Flow failed: ${flowResult.msg} Reason: ${flowResult.code}, Error: ${flowResult.e?.formatMessage()}")
    }

    private fun logExecutionTime(startTimeStamp: LocalDateTime) {
        val executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
        logger.debug("onLedgerContractCreateUpdate() successful, took $executionTime ms")
    }


    private fun updateOnLedgerAssetServiceContract(
        contract: Contract, assetEntitlementsMap: Map<String, MutableSet<Entitlement>>
    ) {
        if (assetEntitlementsMap.isNotEmpty()) {
            logger.info("Update onLedger Asset Service Contract: ${contract.contractNbr} - ${contract.contractModifier}")
            val assetMap: MutableMap<String, AssetDataWrapper> = mutableMapOf()
            val futures = mutableListOf<Future<*>>()
            //Persist Asset entitlements and update the Active Contract if new active Contract discovered
            assetEntitlementsMap.forEach { (itemInstanceNbr, entitlements) ->
                var asset = assetRepository.findByItemInstanceNoCache(itemInstanceNbr)!!
                asset = asset.copy(
                    updatedBy = contract.updatedBy,
                    updatedAt = contract.updatedAt,
                    fileId = contract.fileId
                )

                asset = if (contract.status == ContractStatus.ACTIVE) {
                    asset.copy(
                        requireContract = false,
                        contractUpdated = true,
                        updateFrozen = false
                    )
                } else {
                    asset.copy(
                        requireContract = false, contractUpdated = false, updateFrozen = false
                    )
                }

                assetMap[asset.itemInstance!!] = AssetDataWrapper(
                    asset = asset, isServiceUpdate = true, isContractUpdate = true
                )

                if (assetMap.size % assetFlowBatchCount == 0) {
                    //Process ledger updates asynchronously
                    futures.add(onLedgerAssetCreateUpdateAsync(assetMap.toMutableMap()))
                    assetMap.clear()
                }
            }

            futures.add(onLedgerAssetCreateUpdateAsync(assetMap.toMutableMap()))
            waitForOnLedgerAssetCreateUpdate(futures)
        }
    }

    private fun onLedgerAssetCreateUpdateAsync(assetMap: MutableMap<String, AssetDataWrapper>): Future<*>{
        return threadPoolTaskExecutor.submit{
            try {
                assetService.onLedgerAssetCreateUpdate(assetMap)
            }catch (e: Exception) {
                logger.error("Error occurred while processing onLedgerAssetCreateUpdate: ${e.message}", e)
            }
        }
    }

    private fun waitForOnLedgerAssetCreateUpdate(futures: MutableList<Future<*>>){
        futures.forEach { it.get() }
    }

    override fun listActivityHistoryByContract(
        contractId: String, filterMap: Map<String, String>, pageable: Pageable
    ): Page<ContractHistoryDto> {
        val flow: FlowHandle<FlowResult<Vault.Page<ContractState>>> = ncrRpcConnection.proxy.startFlowDynamic(
            ContractQueryFlows.ListActivityHistoryByContractId::class.java,
            contractId,
            filterMap,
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
    private val contractRepository: ContractRepository,
    private val assetRepository: AssetRepository,
    private val assetService: AssetService
) : ContractService {

    val logger: Logger = LoggerFactory.getLogger(this::class.java)

    private val contractHistoryMap: MutableMap<UUID, MutableList<ContractHistoryDto>> = HashMap()

    override fun getContractById(contractId: String): ContractDto {
        val contract = contractRepository.findByContractId(contractId)
        return contract!!.toContractDto()
    }

    override fun getContractByIdForAudit(contract: ContractDto): ContractDto {
        val contract = contractRepository.findByContractId(contract.id!!)
        return contract!!.toContractDto()
    }

    override fun getContractFromOffLedgerById(contractId: String): Contract? =
        contractRepository.findByContractId(contractId)

    override fun getContractsForAsset(assetId: String): List<Contract> {
        return contractRepository.findContractForAsset(assetId)
    }

    override fun getContractFromLedger(contractIdentifier: String): ContractState {
        TODO("Not yet implemented")
    }

    override fun listContract(paramMap: Map<String, String>, pageable: Pageable): Page<ContractDto> {
        val contractPage =
            contractRepository.findAll(CriteriaSpecBuilderUtil.buildContractSpecification(paramMap), pageable)
        return PageImpl<ContractDto>(
            contractPage.content.map { it.toContractDto() }, pageable, contractPage.count().toLong()
        )
    }

    override fun onLedgerContractCreateUpdate(
        contracts: List<Contract>, assetEntitlementsMap: Map<String, MutableSet<Entitlement>>
    ) {}

    private fun updateOnLedgerAssetServiceContract(
        contract: Contract, assetEntitlementsMap: Map<String, MutableSet<Entitlement>>
    ) {
        val assetMap: MutableMap<String, AssetDataWrapper> = mutableMapOf()
        //Persist Asset entitlements and update the Active Contract if new active Contract discovered
        assetEntitlementsMap.forEach { (itemInstanceNbr, entitlements) ->
            var asset = assetRepository.findAssetAndContractAssetsByItemInstance(itemInstanceNbr)!!
            asset = asset.copy(
                updatedBy = contract.updatedBy,
                updatedAt = contract.updatedAt,
                fileId = contract.fileId
            )

            assetMap[asset.itemInstance!!] = AssetDataWrapper(
                asset = asset, isServiceUpdate = true, isContractUpdate = true
            )
        }
        assetService.onLedgerAssetCreateUpdate(assetMap)
    }

    override fun listActivityHistoryByContract(
        contractId: String, filterMap: Map<String, String>, pageable: Pageable
    ): Page<ContractHistoryDto> {
        var history = (contractHistoryMap[UUID.fromString(contractId)] ?: listOf<ContractHistoryDto>()).reversed()

        val customerId = filterMap["customerId"]
        if (!customerId.isNullOrBlank()) {
            history = history.filter { it.customer?.id == customerId }.toList()
        }

        val status = filterMap["status"]
        if (!status.isNullOrBlank()) {
            history = history.filter { it.status == ContractStatus.valueOf(status) }.toList()
        }

        val serviceUpdated = filterMap["serviceUpdated"]
        if (!serviceUpdated.isNullOrBlank()) {
            history = history.filter { it.serviceUpdated == serviceUpdated.toBooleanVal() }.toList()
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

}