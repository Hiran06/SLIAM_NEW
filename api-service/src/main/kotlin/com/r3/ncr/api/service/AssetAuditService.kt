package com.r3.ncr.api.service

import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.enum.MandatoryAssetAttribute
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.cordapp.flows.equalsIgnoreOrder
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import kotlin.reflect.KProperty1

interface AssetAuditService {

    fun auditAllAsset() : List<String>?

    fun auditSingleAsset(assetId: String): String

}

@Service
class AssetAuditServiceImpl(
    private val assetRepository: AssetRepository,
    private val contractRepository: ContractRepository,
    private val outboundApiService: OutboundApiService) : AssetAuditService{

    companion object {
        val logger: Logger = LoggerFactory.getLogger(AssetAuditServiceImpl::class.java)
    }

    @Scheduled(fixedRate = 10000)
    override fun auditAllAsset() : List<String>? {
        logger.info("Scheduler started for Audit Asset")
        val assets = assetRepository.findAll()
        assets.forEach {
            auditSingleAsset(it.id!!)
        }
        return assets.map{it.id!!}.toList()
    }

    override fun auditSingleAsset(assetId: String): String {
        performMissingDataAudit(assetId)
        performEntitlementsMismatchAudit(assetId)
        //performLocationAudit(assetId)
        return assetId
    }

    private fun performEntitlementsMismatchAudit(assetId: String) {
        val asset: Asset = assetRepository.findById(assetId).get()
        if(asset.contracts.isNotEmpty()){
            val assetServices = asset.services.map{it.serviceCategory}.toList()
            val contractIds = asset.contracts.map{it.id!!}.toList()
            val contractList: List<Contract>? = contractRepository.findByIdIn(contractIds)
            val mismatchedContract: MutableList<String> = mutableListOf()
            contractList?.forEach{ contract ->
                val contractNbr = contract.contractNbr
                val contractServices = contract.services.map{it.serviceCategory}.toList()
                if(!(assetServices equalsIgnoreOrder contractServices)){
                    mismatchedContract.add(contractNbr)
                    logger.info("contractNbr: $contractNbr contractServices: $contractServices, assetServices: $assetServices mismatched")
                }
            }

            if(mismatchedContract.isNotEmpty()){
                assetRepository.setServiceMismatchAndContractAndActionRequired(assetId,mismatchedContract.joinToString(separator = ","),
                    serviceMismatched = true,
                    actionRequired = true
                )
            }
        }
    }

    private fun performLocationAudit(assetId: String) {
        val asset: Asset = assetRepository.findById(assetId).get()
        if(asset.site != null){
            outboundApiService.validateCustomerSiteAddress(asset.site)
        }
    }

    private fun performMissingDataAudit(assetId: String){
        val asset: Asset = assetRepository.findById(assetId).get()
        val missingAttribute: MutableList<String> = mutableListOf()
        for(attribute in MandatoryAssetAttribute.values().toList()){
            val propertyValue: Any? = this.readInstanceProperty(asset, attribute.entityProperty)

            if(propertyValue == null){
                missingAttribute.add(attribute.name)
            }else if(propertyValue is String){
                if(propertyValue.isBlank()) missingAttribute.add(attribute.name)
            }
        }

        if(missingAttribute.isNotEmpty()){
            assetRepository.setMissingAttributeAndActionRequired(assetId, missingAttribute.joinToString (separator = ","),true)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun <R> readInstanceProperty(instance: Any, propertyName: String): R {
        val property = instance::class.members
            // don't cast here to <Any, R>, it would succeed silently
            .first { it.name == propertyName } as KProperty1<Any, *>
        // force a invalid cast exception if incorrect type here
        return property.get(instance) as R
    }


}