package com.r3.ncr.api.service

import com.r3.ncr.api.dto.AssetDto
import com.r3.ncr.api.dto.ContractDto
import com.r3.ncr.api.dto.toSuggestedEntitlement
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.model.SuggestedEntitlement
import com.r3.ncr.api.model.enum.RecommendedEntitlementAction
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.EntitlementRepository
import com.r3.ncr.api.repository.ServiceTypeRepository
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.cordapp.states.ServiceCategory
import com.r3.ncr.cordapp.states.asset.AssetServiceStatus
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.time.LocalDate


open class AutomationRuleBase(
    private val cachingService: CachingService,
    private val contractService: ContractService,
    private val assetRepository: AssetRepository,
    private val entitlementRepository: EntitlementRepository,
    private val serviceTypeRepository: ServiceTypeRepository,
    private val contractRepository: ContractRepository
) {

    companion object {
        val logger: Logger = LoggerFactory.getLogger(AutomationRuleHelperServiceImpl::class.java)
    }

    private val contractMap: MutableMap<String, ContractDto> = mutableMapOf()

    /**
     * Get the Customer AssetClass ServiceMap based on assetClass & productId
     *
     * @param customerNbr
     * @param assetClass
     * @param productId
     * @return
     */

    protected fun getAssetClassServiceMap(customerNbr: String, assetClass: String, productId: String): List<String> {
        val assetClassProductIdServicesMap = cachingService.getCustomerAssetClassProductIdAllServiceCache(customerNbr)
        if (assetClassProductIdServicesMap != null) {
            if (assetClassProductIdServicesMap.isEmpty()) return emptyList()
        }
        val productSpecificKey = "${assetClass}_${productId}"
        return assetClassProductIdServicesMap?.get(productSpecificKey)?.map { it.serviceNbr }
            ?: assetClassProductIdServicesMap?.get(assetClass)?.map { it.serviceNbr } ?: emptyList()
    }


    /**
     * Populate ContractMap
     *
     * @param activeContract
     */
    protected fun populateContractMap(activeContract: ContractDto) {
        val contractNbrModifier = activeContract.contractNbr + "-" + activeContract.contractModifier
        contractMap[contractNbrModifier] =
            contractMap[contractNbrModifier] ?: contractService.getContractByIdForAudit(activeContract)
    }

    /**
     * Fetch asset details using assetId
     *
     * @param assetId
     * @return
     */
    protected fun fetchAsset(assetId: String): Asset {
        return assetRepository.findById(assetId).orElseThrow { error("Asset doesn't exist") }
    }

    protected fun fetchCustomerNbr(asset: Asset): String {
        return  asset.customer?.customerNbr ?: throw IllegalStateException("Customer number missing")
    }

    protected fun fetchAssetClass(asset: Asset): String {
        return   asset.assetClass ?: asset.productId!!.split("-")[0]
    }

    protected fun fetchSLMServices(): List<String>{
       return serviceTypeRepository.findSLMServices()
    }


    protected fun processAlternativeContracts(
        assetClassServiceMapList: List<String>,
        asset: Asset,
        customerNbr: String,
        assetClass: String
    ): Pair<MutableSet<Entitlement>, MutableSet<String>> {
        logger.debug("Processing alternative contracts for asset: ${asset.id} and customerNbr: $customerNbr")

        val entitlements = mutableSetOf<Entitlement>()
        val contractIds = mutableSetOf<String>()

        assetClassServiceMapList.forEach { serviceNbr ->
            logger.debug("Evaluating service number $serviceNbr for asset class $assetClass")

            val contracts = findAlternativeContracts(asset.id!!,
                customerNbr,
                serviceNbr,
                assetClass).map { createPotentialContract(it) }

            val potentialContract = determinePotentialContract(contracts)
            if(potentialContract!=null){
                contractIds.add(potentialContract.id)
                val identifier = "${potentialContract.contractNumber}-${potentialContract.contractModifier}"
                logger.debug("Contract Identifier: $identifier")
                val pContract = contractRepository.getReferenceById(potentialContract.id)
                entitlements.add(Entitlement(serviceNbr = serviceNbr, assetId = asset, autoUpdate = true, contractId = pContract))
            }else{
                entitlements.add(Entitlement(serviceNbr = serviceNbr, assetId = asset, autoUpdate = true, contractId = null))
            }
        }

        return entitlements to contractIds
    }


    private fun findAlternativeContracts(
        assetId: String,
        customerNbr: String,
        serviceNbr: String,
        assetClass: String
    ): Set<Array<Any>> {
        return entitlementRepository.findAlternativeContractsForAssetClassAndService(assetId,
            customerNbr,
            serviceNbr,
            assetClass).toSet()
    }

    private fun createPotentialContract(contractData: Array<Any>): PotentialContract {
        return PotentialContract(id = contractData[2].toString(),
            contractNumber = contractData[0].toString(),
            contractModifier = contractData[1].toString(),
            assetCount = contractData[3].toString().toInt())
    }

    private fun determinePotentialContract(contracts: List<PotentialContract>): PotentialContract? {
        if (contracts.isEmpty()) {
            return null
        }

        if (contracts.size == 1) {
            logger.debug("One contract found: ${contracts.first().contractNumber}-${contracts.first().contractModifier}")
            return contracts.first()
        }

        logger.debug("Multiple contracts found ({}): {}", contracts.size, contracts)

        val maxAssets = contracts.maxOfOrNull { it.assetCount }
        logger.debug("Maximum Number of Assets found in the Contracts: $maxAssets")

        val contractsWithMaxAssets = contracts.filter { it.assetCount == maxAssets }
        if (contractsWithMaxAssets.size == 1) {
            logger.debug("Selected contract with maximum assets: {}", contractsWithMaxAssets.first())
            return contractsWithMaxAssets.first()
        }

        val highestContractNumber =
            contractsWithMaxAssets.maxOfOrNull { it.contractNumber.toInt() }.toString()
        val contractsWithHighestNumber = contractsWithMaxAssets.filter { it.contractNumber == highestContractNumber }
        if (contractsWithHighestNumber.size == 1) {
            logger.debug("Selected contract with the highest number: {}", contractsWithHighestNumber.first())
            return contractsWithHighestNumber.first()
        }

        logger.debug("Resolving contract using the modifier")
        return resolveContractByModifier(contractsWithHighestNumber)
    }

    private fun resolveContractByModifier(contracts: List<PotentialContract>): PotentialContract? {
        return try {
            val contractsWithModifiers = contracts.map {
                it.copy(modifierValue = it.contractModifier.substring(1).toInt())
            }
            val chosenOne = contractsWithModifiers.maxBy { it.modifierValue!! }
            logger.debug("Chosen Contract based on Contract Modifier: {}", chosenOne)
            chosenOne
        } catch (e: Exception) {
            logger.error("Error processing contract modifier: ${e.message}")
            null
        }
    }

    protected fun logAssetEntitlementsDetails(
        asset: Asset,
        currentEntitlements: List<Entitlement>,
        warrantyEntitlements: List<Entitlement>,
        assetClassServiceMapList: List<String>
    ) {
        logger.debug("Sync Asset Entitlements & Contract by Asset Class:(ProductId, SerialNbr): (${asset.productId}, ${asset.serialNbr})")
        logger.debug("Active Entitlements: {}", currentEntitlements.map { it.serviceNbr })
        logger.debug("Active Warranty Entitlements: {}", warrantyEntitlements.map { it.serviceNbr })
        logger.debug("Current Customer map services: {}", assetClassServiceMapList)
        logger.debug("Current CFS services: {}", currentEntitlements.map { it.serviceNbr })
    }


    /**
     * Construct the desired entitlements from asset
     *
     * @param asset
     * @return
     */
    protected fun fetchEntitlements(activeEntitlements: Set<Entitlement>): Pair<List<Entitlement>, List<Entitlement>> {
        val currentEntitlements =
            activeEntitlements.filter { it.isactive && it.serviceCategory != ServiceCategory.WARRANTY }
        val warrantyEntitlements =
            activeEntitlements.filter { it.isactive && it.serviceCategory == ServiceCategory.WARRANTY }
        if (logger.isDebugEnabled) {
            logger.debug("Active Entitlements: $currentEntitlements")
            logger.debug("Active Warranty Entitlements: $warrantyEntitlements")
        }
        return Pair(currentEntitlements, warrantyEntitlements)
    }

    protected fun buildSuggestedEntitlementsForAsset(
        addEntitlements: List<Entitlement>,
        removeEntitlements: List<Entitlement>,
        autoMoved: Boolean = false,
        assetClassServiceMapList: List<String>,
        currentEntitlements: List<Entitlement>,
        warrantyEntitlements: List<Entitlement>
    ): MutableList<SuggestedEntitlement> {
        val suggestedEntitlements = mutableListOf<SuggestedEntitlement>()

        addEntitlements.mapTo(suggestedEntitlements) { it.toSuggestedEntitlement(RecommendedEntitlementAction.ADD, false) }
        removeEntitlements.mapTo(suggestedEntitlements) { it.toSuggestedEntitlement(RecommendedEntitlementAction.REMOVE, false) }

        if (autoMoved) {
            addSuggestedEntitlementForAutoMoved(autoMoved, suggestedEntitlements, assetClassServiceMapList, currentEntitlements, warrantyEntitlements)
        }

        return suggestedEntitlements
    }

    private fun addSuggestedEntitlementForAutoMoved(
        autoMoved: Boolean,
        suggestedEntitlements: MutableList<SuggestedEntitlement>,
        assetClassServiceMapList: List<String>,
        currentEntitlements: List<Entitlement>,
        warrantyEntitlements: List<Entitlement>
    ){
        if(!autoMoved) return

        val mappedEntitlements = currentEntitlements.filter {
            it.isactive && !it.serviceNbr.isNullOrBlank()  && assetClassServiceMapList.contains(it.serviceNbr)
        }

        mappedEntitlements.mapTo(suggestedEntitlements) {it.toSuggestedEntitlement(RecommendedEntitlementAction.ADD, false, false)}
        mappedEntitlements.mapTo(suggestedEntitlements) {it.toSuggestedEntitlement(RecommendedEntitlementAction.REMOVE, false, false)}
        warrantyEntitlements.mapTo(suggestedEntitlements) {it.toSuggestedEntitlement(RecommendedEntitlementAction.ADD, false, false)}
        warrantyEntitlements.mapTo(suggestedEntitlements) {it.toSuggestedEntitlement(RecommendedEntitlementAction.REMOVE, false, false)}

    }

}

