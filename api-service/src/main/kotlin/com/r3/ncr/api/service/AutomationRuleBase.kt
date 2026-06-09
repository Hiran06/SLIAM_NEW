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
        logger.info("Processing alternative contracts for asset: ${asset.id} and customerNbr: $customerNbr")

        val entitlements = mutableSetOf<Entitlement>()
        val contractIds = mutableSetOf<String>()

        assetClassServiceMapList.forEach { serviceNbr ->
            logger.info("Evaluating service number $serviceNbr for asset class $assetClass")

            val contracts = findAlternativeContracts(asset.id!!,
                customerNbr,
                serviceNbr,
                assetClass).map { createPotentialContract(it) }

            val potentialContract = determinePotentialContract(contracts)
            if(potentialContract!=null){
                contractIds.add(potentialContract.id)
                val identifier = "${potentialContract.contractNumber}-${potentialContract.contractModifier}"
                logger.info("Contract Identifier: $identifier")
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

    private fun updateContractWithAsset(
        identifier: String,
        contract: PotentialContract,
        assetId: String,
        assetItemInstance: String
    ): ContractDto {
        val existingContract = contractMap[identifier] ?: contractService.getContractById(contract.id)
        val updatedAssetList = existingContract.assets + createAssetDto(assetId, existingContract, assetItemInstance)
        return existingContract.copy(assets = updatedAssetList, assetUpdated = true)
    }

    private fun createAssetDto(assetId: String, contract: ContractDto, assetItemInstance: String): AssetDto {
        return AssetDto(id = assetId,
            contracts = listOf(contract),
            itemInstance = assetItemInstance,
            assetServiceStatus = AssetServiceStatus.ACTIVE,
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusYears(1))
    }

    private fun determinePotentialContract(contracts: List<PotentialContract>): PotentialContract? {
        if (contracts.isEmpty()) {
            return null
        }

        if (contracts.size == 1) {
            logger.debug("One contract found: ${contracts.first().contractNumber}-${contracts.first().contractModifier}")
            return contracts.first()
        }

        logger.debug("Multiple contracts found (${contracts.size}): $contracts")

        val maxAssets = contracts.map { it.assetCount }.max()
        logger.debug("Maximum Number of Assets found in the Contracts: $maxAssets")

        val contractsWithMaxAssets = contracts.filter { it.assetCount == maxAssets }
        if (contractsWithMaxAssets.size == 1) {
            logger.debug("Selected contract with maximum assets: ${contractsWithMaxAssets.first()}")
            return contractsWithMaxAssets.first()
        }

        val highestContractNumber =
            contractsWithMaxAssets.map { it.contractNumber.toInt() }.max().toString()
        val contractsWithHighestNumber = contractsWithMaxAssets.filter { it.contractNumber == highestContractNumber }
        if (contractsWithHighestNumber.size == 1) {
            logger.debug("Selected contract with the highest number: ${contractsWithHighestNumber.first()}")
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
            logger.debug("Chosen Contract based on Contract Modifier: $chosenOne")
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
        logger.info("Sync Asset Entitlements & Contract by Asset Class:(ProductId, SerialNbr): (${asset.productId}, ${asset.serialNbr})")
        logger.info("Active Entitlements: ${currentEntitlements.map { it.serviceNbr }}")
        logger.info("Active Warranty Entitlements: ${warrantyEntitlements.map { it.serviceNbr }}")
        logger.info("Current Customer map services: $assetClassServiceMapList")
        logger.info("Current CFS services: ${currentEntitlements.map { it.serviceNbr }}")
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

    /**
     * Build Suggested Entitlements object with 'Recommended Action'
     * @param updatedEntitlements (latest derived from automation Rule)
     * @param currentActiveEntitlements (current CFS entitlements)
     */
    protected fun constructSuggestedEntitlements(
        assetClassServiceMapList: List<String>,
        updatedEntitlements: Set<Entitlement>,
        currentActiveEntitlements: MutableSet<Entitlement>,
        warrantyEntitlements:List<Entitlement>,
        asset: Asset,
        assetId: String
    ): MutableSet<SuggestedEntitlement> {
        logger.info("Inside constructSuggestedEntitlements()...")
        // Deriving Active Service Nbr lists
        val currentActiveServiceNbrList = currentActiveEntitlements
            .filter { it.isactive }
            .mapNotNull { it.serviceNbr }
            .toSet()

        val updatedServiceNbrList = updatedEntitlements
            .mapNotNull { it.serviceNbr }
            .toSet()

        val suggestedEntitlements = mutableSetOf<SuggestedEntitlement>()

        // Suggested Entitlements to ADD
        addSuggestedEntitlementsToAdd(updatedEntitlements, currentActiveServiceNbrList, suggestedEntitlements)
        logger.info("Suggested Entitlements to Add : $suggestedEntitlements")

        // Suggested Entitlements to REMOVE
        val servicesToRemove = currentActiveServiceNbrList - updatedServiceNbrList
        logger.info("Services to remove: $servicesToRemove")
        addSuggestedEntitlementsToRemove(currentActiveEntitlements, servicesToRemove, suggestedEntitlements)

        // Add Suggestions for Auto-moved Asset
        //addSuggestedEntitlementForAutoMoved(asset.autoMoved, suggestedEntitlements, assetClassServiceMapList, asset.entitlements.toList(), warrantyEntitlements)
        
        logger.info("Suggested Entitlements excluding NAC Services: ${suggestedEntitlements.mapNotNull { it.serviceNbr }}}")

        //Derive NAC Customer MAP services & add to suggested Entitlements
        val nacServicesToBeAdded = deriveNACServicesForAssetClass(
            fetchAssetClass(asset),
            asset.productId.orEmpty(),
            fetchCustomerNbr(asset),
            currentActiveEntitlements,
            warrantyEntitlements,
            assetId
        )
        logger.info("NAC Services to add: ${nacServicesToBeAdded.mapNotNull { it.serviceNbr }}")
        nacServicesToBeAdded.mapTo(suggestedEntitlements){ it.toSuggestedEntitlement(RecommendedEntitlementAction.ADD,true) }
        logger.info("Suggested Entitlements including NAC Services:  ${suggestedEntitlements.mapNotNull { it.serviceNbr }}}")

        return suggestedEntitlements
    }

    /**
     * Derive NAC Entitlements from Customer MAP
     *
     * @param assetClass
     * @param productId
     * @param customerNbr
     * @param excludeServices
     * @return
     */
   /* protected fun deriveNACServicesForAssetClass(
        assetClass: String,
        productId: String,
        customerNbr: String,
        existingActiveEntitlements: MutableSet<Entitlement>,
        slmServices: MutableList<String>
    ): List<String> {
        val allServicesFromCMAP = cachingService.getCustomerAssetClassProductIdAllServiceCache(customerNbr) ?: return emptyList()
        val servicesToBeExcluded = existingActiveEntitlements.mapNotNull { it.serviceNbr } + slmServices

        // Try to get services for the specific assetClass and productId combination
        val mappedServices = allServicesFromCMAP[assetClass + "_" + productId]?.map { it.serviceNbr }
            ?: allServicesFromCMAP[assetClass]?.map { it.serviceNbr }
            ?: emptyList()

        // Exclude CFS + SLM services
        return mappedServices - servicesToBeExcluded.toSet()
    }*/

    private fun deriveNACServicesForAssetClass(
        assetClass: String,
        productId: String,
        customerNbr: String,
        existingActiveEntitlements: MutableSet<Entitlement>,
        warrantyEntitlements: List<Entitlement>,
        assetId: String
    ): MutableSet<Entitlement> {
        logger.info("Inside deriveNACServicesForAssetClass ")
        val slmServices = if (warrantyEntitlements.isNotEmpty()) fetchSLMServices() else emptyList()
        logger.info("new slmServices -->$slmServices")
        val allServicesFromCMAP = cachingService.getCustomerAssetClassProductIdAllServiceCache(customerNbr) ?: return mutableSetOf()
        val servicesToBeExcluded = existingActiveEntitlements.mapNotNull { it.serviceNbr } + slmServices
        logger.info("servicesToBeExcluded ..$servicesToBeExcluded")

        // Try to get services for the specific assetClass and productId combination
        val mappedServices = allServicesFromCMAP[assetClass + "_" + productId]?.map { it.serviceNbr }
            ?: allServicesFromCMAP[assetClass]?.map { it.serviceNbr }
            ?: emptyList()
        logger.info("mappedServices ..$mappedServices")

        // Exclude CFS + SLM services
        val nacCMAPServicesToBeAdded = mappedServices - servicesToBeExcluded.toSet()
        logger.info("nacCMAPServicesToBeAdded ..$nacCMAPServicesToBeAdded")
        return nacCMAPServicesToBeAdded.mapTo(mutableSetOf()) { serviceNbr ->
            Entitlement(
                serviceNbr = serviceNbr,
                //assetId = assetId,
                autoUpdate = true
            )
        }
    }

    // Helper function to add suggested entitlements for ADD
    private fun addSuggestedEntitlementsToAdd(
        updatedEntitlements: Set<Entitlement>,
        currentActiveServiceNbrList: Set<String>,
        suggestedEntitlements: MutableSet<SuggestedEntitlement>
    ) {
        updatedEntitlements.filter { it.serviceNbr !in currentActiveServiceNbrList }
            .mapTo(suggestedEntitlements) { it.toSuggestedEntitlement(RecommendedEntitlementAction.ADD, false) }
    }
    // Helper function to add suggested entitlements for REMOVE
    private fun addSuggestedEntitlementsToRemove(
        currentActiveEntitlements: Set<Entitlement>,
        servicesToRemove: Set<String>,
        suggestedEntitlements: MutableSet<SuggestedEntitlement>
    ) {
        currentActiveEntitlements.filter { it.serviceNbr in servicesToRemove }
            .mapTo(suggestedEntitlements) { it.toSuggestedEntitlement(RecommendedEntitlementAction.REMOVE, false) }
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

