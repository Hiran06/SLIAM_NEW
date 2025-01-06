package com.r3.ncr.api.service

import com.r3.ncr.api.client.dto.AssetDataWrapper
import com.r3.ncr.api.config.SYSTEM_USER
import com.r3.ncr.api.dto.ContractDto
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.ContractAssets
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.model.SuggestedEntitlement
import com.r3.ncr.api.model.enum.RecommendedEntitlementAction
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.support.CachingService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import java.time.LocalDate

interface AutomationRuleHelperService {
    fun prepareAssetByAssetClassServicesAndContract(
        assetId: String,
        contracts: List<ContractDto>,
        assetMap: MutableMap<String, AssetDataWrapper>
    )
}

@Service
class AutomationRuleHelperServiceImpl(
    private val assetRepository: AssetRepository,
    private val cachingService: CachingService,
    private val serviceTypeRepository: ServiceTypeRepository,
    private val contractService: ContractService,
    private val contractAssetsRepository: ContractAssetsRepository,
    private val entitlementRepository: EntitlementRepository,
    private val suggestedEntitlementRepository: SuggestedEntitlementRepository
) : AutomationRuleHelperService, AutomationRuleBase(cachingService = cachingService,
    contractService = contractService,
    assetRepository = assetRepository,
    entitlementRepository = entitlementRepository,
    serviceTypeRepository = serviceTypeRepository
) {

    companion object {
        val logger: Logger = LoggerFactory.getLogger(AutomationRuleHelperServiceImpl::class.java)
    }

    private val slmServices = mutableListOf<String>()

    @Value("\${asset_scanned_in_the_last_number_of_days:60}")
    private val assetScannedIntheLastNdays: Long = 60

    override fun prepareAssetByAssetClassServicesAndContract(
        assetId: String,
        contracts: List<ContractDto>,
        assetMap: MutableMap<String, AssetDataWrapper>
    ) {
        var asset = fetchAsset(assetId)
        val customerNbr = fetchCustomerNbr(asset)
        val assetClass = fetchAssetClass(asset)
        val existingActiveEntitlements = asset.entitlements
        val assetClassServiceMapList = getAssetClassServiceMap(customerNbr, assetClass, asset.productId!!)

        // Fetch entitlements and log details
        val (currentEntitlements, warrantyEntitlements, currentAssetServiceNbrs) = fetchEntitlements(asset)
        logAssetEntitlementsDetails(asset,
            currentEntitlements,
            warrantyEntitlements,
            currentAssetServiceNbrs as List<String>,
            assetClassServiceMapList)

        // Initialize SLM Services
        initializeSlmServices()

        // Determine updated entitlements based on rules
        val updatedEntitlements = determineUpdatedEntitlements(assetClassServiceMapList,
            currentAssetServiceNbrs,
            contracts,
            warrantyEntitlements,
            assetId,
            asset,
            assetClass)
        logUpdatedEntitlements(existingActiveEntitlements, asset.suggestedEntitlements, updatedEntitlements, asset)

        // Handle suggested entitlements if entitlement updates exists
  /*      val suggestedEntitlements = if (updatedEntitlements.isNotEmpty()) {
            if (asset.suggestedEntitlements.isNotEmpty()) {
                suggestedEntitlementRepository.deleteAssetSuggestedEntitlements(assetId)
            }
            constructSuggestedEntitlements(updatedEntitlements, existingActiveEntitlements,asset,assetId)
        } else {
            logger.info("updatedEntitlements is empty")
            asset.suggestedEntitlements
        }*/

        val suggestedEntitlements =  constructSuggestedEntitlements(updatedEntitlements, existingActiveEntitlements,asset,assetId)
        //Delete old suggested entitlements (iactive=false)
        if (asset.suggestedEntitlements.isNotEmpty()) {
            suggestedEntitlementRepository.deleteAssetSuggestedEntitlements(assetId)
        }
        logger.info("New Suggested Entitlements- ${suggestedEntitlements.mapNotNull { it.serviceNbr }}")

        var suggestedServicesToAdd = filterSuggestedServices(suggestedEntitlements, RecommendedEntitlementAction.ADD)
        val suggestedServicesToRemove =
            filterSuggestedServices(suggestedEntitlements, RecommendedEntitlementAction.REMOVE)
        logger.info("New suggestedServicesToAdd:$suggestedServicesToAdd")
        logger.info("New suggestedServicesToRemove:$suggestedServicesToRemove")

        // RULE - Add Customer Map entitlements without contract
       /* val nacServicesToBeIncluded = deriveNACServicesForAssetClass(
            assetClass = assetClass,
            productId = asset.productId ?: "",
            customerNbr = customerNbr,
            existingActiveEntitlements = existingActiveEntitlements,
            assetId = assetId,
            slmServices = slmServices
        )
        logger.info("nacServicesToBeIncluded - $nacServicesToBeIncluded")*/


        // Update asset and asset map
        asset = asset.copy(requireContract = false,
            updatedBy = SYSTEM_USER,
            updatedAt = LocalDateTime.now(),
            autoUpdated = true,
            //entitlements = updatedEntitlements
            entitlements = existingActiveEntitlements, // Keep CFS entitlements(Active) unmodified
            suggestedEntitlements = suggestedEntitlements, // Persist Suggested entitlements in new recommended_entitlements table
            suggestedServicesToAdd = suggestedServicesToAdd, //mapped to 'addedServices' column in on-ledger table asset_states
            suggestedServicesToRemove = suggestedServicesToRemove //mapped to 'removedServices' column in on-ledger table asset_states
            ) // stored in off-ledger assets table

        assetMap[asset.itemInstance!!] =
            AssetDataWrapper(asset = asset, isServiceUpdate = true, isContractUpdate = true)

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
        currentAssetServiceNbrs: List<String>,
        contracts: List<ContractDto>,
        warrantyEntitlements: List<Entitlement>,
        assetId: String,
        asset: Asset,
        assetClass: String
    ): MutableSet<Entitlement> {
        return when {
            //RULE 1 - Empty CustomerMap Entitlements
            assetClassServiceMapList.isEmpty() -> {
                logger.info("No Customer Mapping Services found for Asset Class: $assetClass")
                addWarrantyEntitlements(warrantyEntitlements, contracts, assetId)
            }
            //RULE 2 - All CFS Entitlements matches with CustomerMap Entitlements
            currentAssetServiceNbrs.containsAll(assetClassServiceMapList) -> {
                logger.info("All map services present on the asset")
                handleCompleteMappedServices(assetClassServiceMapList,
                    currentAssetServiceNbrs,
                    contracts,
                    warrantyEntitlements,
                    assetId)
            }
            else -> {
                //RULE 3 - Partial CFS Entitlements matches with CustomerMap Entitlements
                logger.info("Partial or no mapped services found on the asset")
                handlePartialMappedServices(assetClassServiceMapList,
                    currentAssetServiceNbrs,
                    contracts,
                    warrantyEntitlements,
                    assetId,
                    asset)
            }
        }
    }


    private fun logUpdatedEntitlements(
        existingActiveEntitlements: Set<Entitlement>,
        currentSuggestedEntitlements: Set<SuggestedEntitlement>,
        updatedEntitlements: Set<Entitlement>,
        asset: Asset
    ) {
        logger.info("Current CFS entitlements: ${existingActiveEntitlements.mapNotNull { it.serviceNbr }}")
        logger.info("Current Suggested Entitlements: ${currentSuggestedEntitlements.mapNotNull { it.serviceNbr }}")
        logger.info("Updated Entitlements: ${updatedEntitlements.mapNotNull { it.serviceNbr }}")
        logger.info("Final Contracts Assets: ${asset.contractAssets} and noAvailableContract: ${asset.noAvailableContract}")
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
            Entitlement(serviceNbr = warrantyService.serviceNbr, assetId = assetId, autoUpdate = true)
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
        currentAssetServiceNbrs: List<String>,
        contracts: List<ContractDto>,
        warrantyEntitlements: List<Entitlement>,
        assetId: String
    ): MutableSet<Entitlement> {
        val additionalServicesInAsset = currentAssetServiceNbrs.minus(assetClassServiceMapList.toSet())
        if (additionalServicesInAsset.isNotEmpty()) {
            logger.info("Removing additional services: $additionalServicesInAsset")
        }
        val mappedServices = assetClassServiceMapList.mapTo(mutableSetOf()) { serviceNbr ->
            contracts.forEach { contract ->
                if (contract.services.any { it.serviceNbr == serviceNbr }) {
                    populateContractMap(contract)
                }
            }
            Entitlement(serviceNbr = serviceNbr, assetId = assetId, autoUpdate = true)
        }

        mappedServices.addAll(addWarrantyEntitlements(warrantyEntitlements, contracts, assetId))
        return mappedServices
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
        currentAssetServiceNbrs: List<String>,
        contracts: List<ContractDto>,
        warrantyEntitlements: List<Entitlement>,
        assetId: String,
        asset: Asset
    ): MutableSet<Entitlement> {

        val mappedServices = assetClassServiceMapList.intersect(currentAssetServiceNbrs.toSet())
        val assetClass = asset.assetClass ?: asset.productId!!.split("-")[0]
        logger.info("mappedServices -->${mappedServices}")
        val entitlements = if (mappedServices.isNotEmpty()) {
            //RULE 3.1 - Atleast One Customer MAP entitlement
            logger.info("At least one mapped service present in the asset's services: $mappedServices")
            processMappedServices(assetClassServiceMapList,
                mappedServices,
                warrantyEntitlements,
                contracts,
                assetId,
                asset,
                assetClass)
        } else {
            //RULE 3.2 - No Customer MAP entitlements matches with CFS entitlements linked to Asset
            logger.info("None of the expected map services present on the asset")
            processUnmappedServices(assetClassServiceMapList,
                warrantyEntitlements,
                contracts,
                assetId,
                asset,
                assetClass)
        }
        return entitlements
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
        warrantyEntitlements: List<Entitlement>,
        contracts: List<ContractDto>,
        assetId: String,
        asset: Asset,
        assetClass: String
    ): MutableSet<Entitlement> {
        val slmServices = fetchSLMServices()
        val updatedCustomerMap = if (warrantyEntitlements.isNotEmpty()) {
            assetClassServiceMapList.minus(slmServices.toSet())
        } else {
            assetClassServiceMapList
        }

        val existingContractAssets = gatherContractAssets(mappedServices, contracts, assetId)
        val storeExisting = asset.entitlements.filter { mappedServices.contains(it.serviceNbr) }
        val remainingServices = updatedCustomerMap.minus(mappedServices)

        val result = processAlternativeContracts(remainingServices,
            asset.id!!,
            asset.customer!!.customerNbr!!,
            asset.itemInstance!!,
            assetClass)

        val entitlements = result.first
        if (entitlements.isNotEmpty()) {
            val updatedContracts = result.second
            val updatedContractAssets = updatedContracts.map {
                val contractAsset = contractAssetsRepository.findContractAssetsByContractId(it).last()
                contractAsset.copy(id = null, assetId = null, itemInstanceNbr = null)
            }
            existingContractAssets.addAll(updatedContractAssets)
            asset.contractAssets = existingContractAssets.toMutableSet()
        } else {
            logger.info("No alternative contracts found for remaining services")
            asset.noAvailableContract = true
        }

        entitlements.addAll(storeExisting)
        entitlements.addAll(addWarrantyEntitlements(warrantyEntitlements, contracts, assetId))
        return entitlements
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
        warrantyEntitlements: List<Entitlement>,
        contracts: List<ContractDto>,
        assetId: String,
        asset: Asset,
        assetClass: String
    ): MutableSet<Entitlement> {
        return if (isAssetRecentlyScanned(asset)) {

            logger.info("Asset last scanned on: ${asset.lastScannedTimeStamp} : Before days: $assetScannedIntheLastNdays")
            val slmServices = fetchSLMServices()
            val updatedMapServices = if (warrantyEntitlements.isNotEmpty()) {
                assetClassServiceMapList.minus(slmServices.toSet())
            } else {
                assetClassServiceMapList
            }

            val result = processAlternativeContracts(updatedMapServices,
                asset.id!!,
                asset.customer!!.customerNbr!!,
                asset.itemInstance!!,
                assetClass)

            val entitlements = result.first
            logger.info("Alternate Contracts linked entitlements ....${entitlements}")
            val noAvailableContract = assetClassServiceMapList.size != result.first.size
            logger.info("processUnmappedServices - noAvailableContract $noAvailableContract")
            asset.noAvailableContract = noAvailableContract
            if (entitlements.isNotEmpty()) {
                val updatedContracts = result.second
                val updatedContractAssets = updatedContracts.map {
                    val contractAsset = contractAssetsRepository.findContractAssetsByContractId(it).last()
                    contractAsset.copy(id = null, assetId = null, itemInstanceNbr = null)
                }.toMutableSet()
                asset.contractAssets = updatedContractAssets
            }

            entitlements.addAll(addWarrantyEntitlements(warrantyEntitlements, contracts, assetId))
            entitlements
        } else {
            logger.info("Asset last time scan is not qualified as recent scan $assetId")
            mutableSetOf()
        }
    }

    /**
     * Scanned date range check
     *
     * @param asset
     * @return
     */
    private fun isAssetRecentlyScanned(asset: Asset): Boolean {
        return asset.lastScannedTimeStamp != null && asset.lastScannedTimeStamp!!.isAfter(LocalDate.now()
            .minusDays(assetScannedIntheLastNdays))
    }


    /**
     * Initialize the SLM services
     *
     */
    private fun initializeSlmServices() {
        if (slmServices.isEmpty()) {
            slmServices.addAll(serviceTypeRepository.findSLMServices())
        }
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
        assetId: String
    ): MutableList<ContractAssets> {
        val existingContractAssets = mutableListOf<ContractAssets>()
        mappedServices.forEach { serviceNbr ->
            contracts.forEach { contract ->
                val contractServices = contract.services.filter { it.serviceNbr == serviceNbr }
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
