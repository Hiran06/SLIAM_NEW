package com.r3.ncr.api.service

import com.r3.ncr.api.dto.ContractDto
import com.r3.ncr.api.dto.toServiceData
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.ContractAssets
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.model.SuggestedEntitlement
import com.r3.ncr.api.model.enum.RecommendedEntitlementAction
import com.r3.ncr.api.model.enum.ServiceStatus
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.cordapp.states.service.EntitlementWrapper
import com.r3.ncr.cordapp.states.service.SuggestedAction
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.time.LocalDate

interface AutomationRuleHelperService {
    fun prepareAssetByAssetClassServicesAndContract(
        assetId: String,
        contracts: List<ContractDto>,
        servicesList: MutableList<EntitlementWrapper>
    )
}

@Service
class AutomationRuleHelperServiceImpl(
    private val assetRepository: AssetRepository,
    private val cachingService: CachingService,
    private val serviceTypeRepository: ServiceTypeRepository,
    private val contractService: ContractService,
    private val contractAssetsRepository: ContractAssetsRepository,
    private val contractRepository: ContractRepository,
    private val entitlementRepository: EntitlementRepository,
    private val suggestedEntitlementRepository: SuggestedEntitlementRepository
) : AutomationRuleHelperService, AutomationRuleBase(cachingService = cachingService,
    contractService = contractService,
    assetRepository = assetRepository,
    entitlementRepository = entitlementRepository,
    serviceTypeRepository = serviceTypeRepository,
    contractRepository = contractRepository
) {

    companion object {
        val logger: Logger = LoggerFactory.getLogger(AutomationRuleHelperServiceImpl::class.java)
    }

    @Value("\${asset_scanned_in_the_last_number_of_days:60}")
    private val assetScannedIntheLastNdays: Long = 60

    override fun prepareAssetByAssetClassServicesAndContract(
        assetId: String,
        contracts: List<ContractDto>,
        servicesList: MutableList<EntitlementWrapper>
    ) {
        var asset = fetchAsset(assetId)
        val currentActiveEntitlements = entitlementRepository.findServicesByAssetId(assetId)

        // Skip Asset if there are not active entitlements and asset not scanned
        if(currentActiveEntitlements.none { it.serviceStatus == ServiceStatus.ACTIVE }
            && !isAssetRecentlyScanned(asset)) {
            return
        }

        val customerNbr = fetchCustomerNbr(asset)
        val assetClass = fetchAssetClass(asset)
        val existingActiveEntitlements = currentActiveEntitlements.filter { it.serviceStatus == ServiceStatus.ACTIVE }.toMutableSet()
        val assetClassServiceMapList = getAssetClassServiceMap(customerNbr, assetClass, asset.productId!!)

        // Fetch entitlements and log details
        val (currentEntitlements, warrantyEntitlements) = fetchEntitlements(existingActiveEntitlements)
        logAssetEntitlementsDetails(asset,
            currentEntitlements,
            warrantyEntitlements,
            assetClassServiceMapList)

        // Determine updated entitlements based on rules
        val updatedEntitlements = determineUpdatedEntitlements(assetClassServiceMapList,
            currentEntitlements,
            contracts,
            warrantyEntitlements,
            assetId,
            asset,
            assetClass)

        //Derive Suggested Entitlements
        val suggestedEntitlements =  buildSuggestedEntitlementsForAsset(
            updatedEntitlements.first,
            updatedEntitlements.second,
            asset.autoMoved,
            assetClassServiceMapList,
            currentEntitlements,
            warrantyEntitlements
        )

        //Delete old suggested entitlements (iactive=false)
        if (asset.suggestedEntitlements.isNotEmpty()) {
            suggestedEntitlementRepository.deleteAssetSuggestedEntitlements(assetId)
        }
        suggestedEntitlementRepository.saveAll(suggestedEntitlements)
        logger.info("New Consolidated Suggested Entitlements- ${suggestedEntitlements.map { it.serviceNbr + " - " + it.recommendedAction }}")

        servicesList.add(
            EntitlementWrapper(
                asset.serialNbr!!,
                updatedEntitlements.first.map { it.toServiceData(true, SuggestedAction.ADD) },
                updatedEntitlements.second.map { it.toServiceData(true, SuggestedAction.REMOVE) }
            )
        )

    }

    /**
     * Determine the updated Entitlements
     *
     * @param assetClassServiceMapList
     * @param currentAssetServiceNbrs
     * @param contracts
     * @param warrantyEntitlements
     * @param assetId
     * @param asset
     * @param assetClass
     * @return
     */
    private fun determineUpdatedEntitlements(
        assetClassServiceMapList: List<String>,
        currentEntitlements: List<Entitlement>,
        contracts: List<ContractDto>,
        warrantyEntitlements: List<Entitlement>,
        assetId: String,
        asset: Asset,
        assetClass: String
    ): Pair<MutableList<Entitlement>, MutableList<Entitlement>> {
        val currentAssetServiceNbrs = currentEntitlements.mapNotNull { it.serviceNbr }
        return when {
            //RULE 1 - Empty CustomerMap Entitlements
            // All Active entitlements should be proposed to remove except warranty entitlements
            assetClassServiceMapList.isEmpty() -> {
                logger.info("No Customer Mapping Services found for Asset Class: $assetClass")
                Pair(mutableListOf(), currentEntitlements.toMutableList())
            }
            //RULE 2 - All CFS Entitlements matches with CustomerMap Entitlements
            currentAssetServiceNbrs.containsAll(assetClassServiceMapList) -> {
                logger.info("All map services present on the asset")
                handleCompleteMappedServices(assetClassServiceMapList,
                    currentEntitlements)
            }

            else -> {
                //RULE 3 - Partial CFS Entitlements matches with CustomerMap Entitlements
                logger.info("Partial or no mapped services found on the asset")
                handlePartialMappedServices(assetClassServiceMapList,
                    currentEntitlements,
                    currentAssetServiceNbrs,
                    contracts,
                    warrantyEntitlements,
                    assetId,
                    asset)
            }
        }
    }


    private fun filterSuggestedServices(
        suggestedEntitlements: Set<SuggestedEntitlement>,
        action: RecommendedEntitlementAction
    ): List<String> {
        return suggestedEntitlements.filter { it.isactive && it.recommendedAction == action }
            .mapNotNull { it.serviceNbr }
    }

    /**
     * Populate Warranty Entitlements
     *
     * @param warrantyEntitlements
     * @param contracts
     * @param assetId
     * @return
     */
    private fun addWarrantyEntitlements(
        warrantyEntitlements: List<Entitlement>, contracts: List<ContractDto>, assetId: String
    ): MutableSet<Entitlement> {
        return warrantyEntitlements.map { warrantyService ->
            contracts.forEach { contract ->
                if (contract.services.any { it.serviceNbr == warrantyService.serviceNbr }) {
                    populateContractMap(contract)
                }
            }
            Entitlement(serviceNbr = warrantyService.serviceNbr, subLineNbr = warrantyService.subLineNbr) //, assetId = assetId, autoUpdate = true)
        }.toMutableSet()
    }

    /**
     * RULE 2 - All CFS Entitlements matches with CustomerMap Entitlements
     *
     * @param assetClassServiceMapList
     * @param currentAssetServiceNbrs
     * @param contracts
     * @param warrantyEntitlements
     * @param assetId
     * @return
     */
    private fun handleCompleteMappedServices(
        assetClassServiceMapList: List<String>,
        currentEntitlements: List<Entitlement>
    ): Pair<MutableList<Entitlement>, MutableList<Entitlement>> {
        val suggestedEntitlements = Pair(mutableListOf<Entitlement>(), mutableListOf<Entitlement>())

        // All current entitlements which are not in customer map should be proposed for removal except warranty entitlements
        currentEntitlements.filter {
            !assetClassServiceMapList.contains(it.serviceNbr)
        }.forEach {
            suggestedEntitlements.second.add(it)
        }
        return suggestedEntitlements
    }

    /**
     * RULE 3 - Partial CFS Entitlements matches with CustomerMap Entitlements
     *
     * @param assetClassServiceMapList
     * @param currentAssetServiceNbrs
     * @param contracts
     * @param warrantyEntitlements
     * @param assetId
     * @param asset
     * @return
     */
    private fun handlePartialMappedServices(
        assetClassServiceMapList: List<String>,
        currentEntitlements: List<Entitlement>,
        currentAssetServiceNbrs: List<String>,
        contracts: List<ContractDto>,
        warrantyEntitlements: List<Entitlement>,
        assetId: String,
        asset: Asset
    ): Pair<MutableList<Entitlement>, MutableList<Entitlement>> {

        val mappedServices = assetClassServiceMapList.intersect(currentAssetServiceNbrs.toSet())
        val assetClass = asset.assetClass ?: asset.productId!!.split("-")[0]
        logger.info("mappedServices -->${mappedServices}")
        val suggestedEntitlements = if (mappedServices.isNotEmpty()) {
            //RULE 3.1 - Atleast One Customer MAP entitlement
            logger.info("At least one mapped service present in the asset's services: $mappedServices")
            processMappedServices(assetClassServiceMapList,
                mappedServices,
                currentEntitlements,
                warrantyEntitlements,
                asset,
                assetClass)
        } else {
            //RULE 3.2 - No Customer MAP entitlements matches with CFS entitlements linked to Asset
            logger.info("None of the expected map services present on the asset")
            processUnmappedServices(assetClassServiceMapList,
                currentEntitlements,
                warrantyEntitlements,
                asset,
                assetClass)
        }
        return suggestedEntitlements
    }


    /**
     * Process alternate contracts for non-mapped services
     *
     * @param assetClassServiceMapList
     * @param mappedServices
     * @param warrantyEntitlements
     * @param contracts
     * @param assetId
     * @param asset
     * @param assetClass
     * @return
     */
    private fun processMappedServices(
        assetClassServiceMapList: List<String>,
        mappedServices: Set<String>,
        currentEntitlements: List<Entitlement>,
        warrantyEntitlements: List<Entitlement>,
        asset: Asset,
        assetClass: String
    ): Pair<MutableList<Entitlement>, MutableList<Entitlement>> {
        val suggestedEntitlements = Pair(mutableListOf<Entitlement>(), mutableListOf<Entitlement>())

        val slmServices = fetchSLMServices()
        val updatedCustomerMap = if (warrantyEntitlements.isNotEmpty()) {
            assetClassServiceMapList.minus(slmServices.toSet())
        } else {
            assetClassServiceMapList
        }

        val remainingServices = updatedCustomerMap.minus(mappedServices)

        val result = processAlternativeContracts(remainingServices,
            asset,
            asset.customer!!.customerNbr!!,
            assetClass)

        val entitlements = result.first
        if (entitlements.isNotEmpty()) {
            suggestedEntitlements.first.addAll(entitlements)
        } else {
            logger.info("No alternative contracts found for remaining services")
            asset.noAvailableContract = true
        }

        currentEntitlements.filter {
            !assetClassServiceMapList.contains(it.serviceNbr)
        }.forEach {
            suggestedEntitlements.second.add(it)
        }

        return suggestedEntitlements
    }

    /**
     * Process alternate contracts based on last scanned date
     *
     * @param assetClassServiceMapList
     * @param warrantyEntitlements
     * @param contracts
     * @param assetId
     * @param asset
     * @param assetClass
     * @return
     */
    private fun processUnmappedServices(
        assetClassServiceMapList: List<String>,
        currentEntitlements: List<Entitlement>,
        warrantyEntitlements: List<Entitlement>,
        asset: Asset,
        assetClass: String
    ): Pair<MutableList<Entitlement>, MutableList<Entitlement>> {
        val suggestedEntitlements = Pair(mutableListOf<Entitlement>(), mutableListOf<Entitlement>())

        logger.info("Asset last scanned on: ${asset.lastScannedTimeStamp} : Before days: $assetScannedIntheLastNdays")
        val slmServices = fetchSLMServices()
        val updatedMapServices = if (warrantyEntitlements.isNotEmpty()) {
            assetClassServiceMapList.minus(slmServices.toSet())
        } else {
            assetClassServiceMapList
        }

        val result = processAlternativeContracts(updatedMapServices,
            asset,
            asset.customer!!.customerNbr!!,
            assetClass)

        val entitlements = result.first
        logger.info("Alternate Contracts linked entitlements ....${entitlements}")
        val noAvailableContract = assetClassServiceMapList.size != result.first.size
        logger.info("processUnmappedServices - noAvailableContract $noAvailableContract")
        //asset.noAvailableContract = noAvailableContract
        if (entitlements.isNotEmpty()) {
            suggestedEntitlements.first.addAll(entitlements)
        }
        suggestedEntitlements.second.addAll(currentEntitlements)

        return suggestedEntitlements
    }

    /**
     * Scanned date range check
     *
     * @param asset
     * @return
     */
    private fun isAssetRecentlyScanned(asset: Asset): Boolean {
        return asset.lastScannedTimeStamp != null && asset.lastScannedTimeStamp.isAfter(LocalDate.now()
            .minusDays(assetScannedIntheLastNdays))
    }

    /**
     * fetch the contract Assets
     *
     * @param mappedServices
     * @param contracts
     * @param assetId
     * @return
     */
    private fun gatherContractAssets(
        mappedServices: Set<String>,
        contracts: List<ContractDto>,
        assetId: String,
        warrantyServices: List<String> = emptyList()
    ): MutableList<ContractAssets> {
        val existingContractAssets = mutableListOf<ContractAssets>()
        val allServices = mappedServices + warrantyServices
        allServices.forEach { serviceNbr ->
            contracts.forEach { contract ->
                val contractServices = contract.services.filter { it.serviceNbr == serviceNbr && it.serviceStatus == ServiceStatus.ACTIVE}
                if (contractServices.isNotEmpty()) {
                    populateContractMap(contract)
                    val contractAssets =
                        contractAssetsRepository.findContractAssetsByContractIdAndAssetId(contract.id!!, assetId)
                    existingContractAssets.addAll(contractAssets)
                }
            }
        }
        return existingContractAssets
    }

}
