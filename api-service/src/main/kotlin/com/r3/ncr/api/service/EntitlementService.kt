package com.r3.ncr.api.service

import com.r3.ncr.api.repository.*
import org.springframework.stereotype.Service
import java.time.LocalDateTime

interface EntitlementService {

    fun createService(entitlement: com.r3.ncr.api.model.Entitlement): String
    fun getServiceById(serviceId: String): com.r3.ncr.api.model.Entitlement
    fun findServiceByContract(contractId: String): List<com.r3.ncr.api.model.Entitlement>
    fun findServiceByAsset(assetId: String): List<com.r3.ncr.api.model.Entitlement>
    fun listService(): List<com.r3.ncr.api.model.Entitlement>
    fun deleteService(serviceId: String)
    fun updateService(
        serviceId: String,
        modifiedEntitlement: com.r3.ncr.api.model.Entitlement
    ): com.r3.ncr.api.model.Entitlement

}

@Service
class EntitlementServiceImpl (private val entitlementRepository: EntitlementRepository) : EntitlementService {

    override fun createService(entitlement: com.r3.ncr.api.model.Entitlement): String {
        var savedEntitlement : com.r3.ncr.api.model.Entitlement? = null
        var isPresent = false
        if(entitlement.serviceCategory != null){
            if(entitlement.assetId != null){
                isPresent = entitlementRepository.findOneByAssetAndServiceCategory(entitlement.assetId, entitlement.serviceCategory).isPresent
            }

            if(entitlement.contractId != null){
                isPresent = entitlementRepository.findOneByContractAndServiceCategory(entitlement.contractId, entitlement.serviceCategory).isPresent
            }

            if(!isPresent){
                savedEntitlement = entitlementRepository.save(entitlement)
            }
        }

        return savedEntitlement?.id.toString()
    }

    override fun getServiceById(serviceId: String): com.r3.ncr.api.model.Entitlement = entitlementRepository.findById(serviceId).get()

    override fun listService(): List<com.r3.ncr.api.model.Entitlement> {
        return entitlementRepository.listActiveAssetContractEntitlement().toList()
    }

    override fun updateService(
        serviceId: String,
        modifiedEntitlement: com.r3.ncr.api.model.Entitlement
    ): com.r3.ncr.api.model.Entitlement {
        val service = entitlementRepository.getOne(serviceId)

        return entitlementRepository.save(
            service.copy(
                serviceCategory = modifiedEntitlement.serviceCategory?: service.serviceCategory,
                serviceNbr = modifiedEntitlement.serviceNbr?: service.serviceNbr,
                serviceDesc = modifiedEntitlement.serviceDesc?: service.serviceDesc,
                contractId = modifiedEntitlement.contractId?: service.contractId,
                assetId = modifiedEntitlement.assetId?: service.assetId,
                updatedBy = modifiedEntitlement.updatedBy,
                updatedAt = LocalDateTime.now()
            )
        )
    }

    override fun findServiceByContract(contractId: String): List<com.r3.ncr.api.model.Entitlement> {
        return entitlementRepository.findByContract(contractId).toList()
    }

    override fun findServiceByAsset(assetId: String): List<com.r3.ncr.api.model.Entitlement> {
        return entitlementRepository.findByAsset(assetId).toList()
    }

    override fun deleteService(serviceId: String) {
        entitlementRepository.findById(serviceId).orElseThrow {
            error("Service Id:$serviceId  does not exist")
        }
        entitlementRepository.deleteAssetContractEntitlement(serviceId)
    }

}