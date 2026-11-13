package com.r3.ncr.api.service

import com.r3.ncr.api.dto.ContractDto
import com.r3.ncr.api.dto.toServiceData
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.model.SuggestedEntitlement
import com.r3.ncr.api.model.enum.ServiceStatus
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.cordapp.states.service.EntitlementWrapper
import com.r3.ncr.cordapp.states.service.SuggestedAction
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

interface AutomationRuleHelperService {
    fun prepareAssetByAssetClassServicesAndContract(
        assetId: String,
        contracts: List<ContractDto>,
        servicesList: MutableList<EntitlementWrapper>,
        auditLogId: String,
        preloadedActiveEntitlements: List<Entitlement>? = null,
        preloadedSuggestedEntitlements: List<SuggestedEntitlement>? = null
    )
}

@Service
class AutomationRuleHelperServiceImpl(
    private val assetRepository: AssetRepository,
    private val cachingService: CachingService,
    private val serviceTypeRepository: ServiceTypeRepository,
    private val contractService: ContractService,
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
        servicesList: MutableList<EntitlementWrapper>,
        auditLogId: String,
        preloadedActiveEntitlements: List<Entitlement>?,
        preloadedSuggestedEntitlements: List<SuggestedEntitlement>?
    ) {
        val asset = fetchAsset(assetId)
        val currentActiveEntitlements = preloadedActiveEntitlements ?: entitlementRepository.findServicesByAssetId(assetId)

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

        val existingSuggestions = preloadedSuggestedEntitlements ?: suggestedEntitlementRepository.findSuggestedServicesByAssetId(assetId)
        if(hasSuggestionsUpdated(existingSuggestions, suggestedEntitlements)) {
            assetRepository.save(asset)

            // delete previous active rows, then insert refreshed rows.
            if (existingSuggestions.isNotEmpty()) {
                suggestedEntitlementRepository.deleteAssetSuggestedEntitlements(assetId)
            }
            suggestedEntitlementRepository.saveAll(
                suggestedEntitlements.map { it.copy(fileId = auditLogId) }
            )
            logger.debug(
                "New Consolidated Suggested Entitlements- {}",
                suggestedEntitlements.map { it.serviceNbr + " - " + it.recommendedAction })

            servicesList.add(
                EntitlementWrapper(
                    asset.serialNbr!!,
                    updatedEntitlements.first.map { it.toServiceData(true, SuggestedAction.ADD) },
                    updatedEntitlements.second.map { it.toServiceData(true, SuggestedAction.REMOVE) }
                )
            )
        }
    }

    private fun hasSuggestionsUpdated(existing: List<SuggestedEntitlement>, new: List<SuggestedEntitlement>): Boolean {
        if(existing.size != new.size) {
            return true
        }
        val existingSet = existing.map { it.contractId + it.serviceNbr + it.recommendedAction }.toSet()
        val newSet = new.map { it.contractId + it.serviceNbr + it.recommendedAction }.toSet()
        return !existingSet.containsAll(newSet)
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
                logger.debug("No Customer Mapping Services found for Asset Class: $assetClass")
                Pair(mutableListOf(), currentEntitlements.toMutableList())
            }
            //RULE 2 - All CFS Entitlements matches with CustomerMap Entitlements
            currentAssetServiceNbrs.containsAll(assetClassServiceMapList) -> {
                logger.debug("All map services present on the asset")
                handleCompleteMappedServices(assetClassServiceMapList,
                    currentEntitlements)
            }

            else -> {
                //RULE 3 - Partial CFS Entitlements matches with CustomerMap Entitlements
                logger.debug("Partial or no mapped services found on the asset")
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
        logger.debug("mappedServices -->{}", mappedServices)
        val suggestedEntitlements = if (mappedServices.isNotEmpty()) {
            //RULE 3.1 - Atleast One Customer MAP entitlement
            logger.debug("At least one mapped service present in the asset's services: {}", mappedServices)
            processMappedServices(assetClassServiceMapList,
                mappedServices,
                currentEntitlements,
                warrantyEntitlements,
                asset,
                assetClass)
        } else {
            //RULE 3.2 - No Customer MAP entitlements matches with CFS entitlements linked to Asset
            logger.debug("None of the expected map services present on the asset")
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
            logger.debug("No alternative contracts found for remaining services")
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
        logger.debug("Alternate Contracts linked entitlements ....{}", entitlements)
        val noAvailableContract = assetClassServiceMapList.size != result.first.size
        logger.debug("processUnmappedServices - noAvailableContract $noAvailableContract")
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
}


