package com.r3.ncr.api.service

import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.repository.EntitlementRepository
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import java.time.LocalDateTime

interface EntitlementService {

    fun createEntitlement(entitlement: Entitlement): String
    fun getEntitlementById(serviceId: String): Entitlement
    fun listEntitlement(paramMap: Map<String, String>, pageable: Pageable): Page<Entitlement>
    fun deleteEntitlement(serviceId: String)
    fun updateEntitlement(
        entitlementId: String,
        modifiedEntitlement: Entitlement
    ): Entitlement

}

@Service
class EntitlementServiceImpl (private val entitlementRepository: EntitlementRepository) : EntitlementService {

    override fun createEntitlement(entitlement: Entitlement): String {
        var savedEntitlement : Entitlement? = null
        var isPresent = false
        if(entitlement.serviceNbr != null){
            if(entitlement.assetId != null){
                isPresent = entitlementRepository.findOneByAssetAndServiceNbr(entitlement.assetId, entitlement.serviceNbr).isPresent
            }

            if(entitlement.contractId != null){
                isPresent = entitlementRepository.findOneByContractAndServiceNbr(entitlement.contractId, entitlement.serviceNbr).isPresent
            }

            if(!isPresent){
                savedEntitlement = entitlementRepository.save(entitlement)
            }
        }

        return savedEntitlement?.id.toString()
    }

    override fun getEntitlementById(serviceId: String): Entitlement = entitlementRepository.findById(serviceId).get()

    override fun listEntitlement(paramMap: Map<String, String>, pageable: Pageable): Page<Entitlement> {
        return entitlementRepository.findAll(CriteriaSpecBuilderUtil.buildEntitlementSpecification(paramMap), pageable)
    }

    override fun updateEntitlement(
        entitlementId: String,
        modifiedEntitlement: Entitlement
    ): Entitlement {
        val service = entitlementRepository.getReferenceById(entitlementId)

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

    override fun deleteEntitlement(serviceId: String) {
        entitlementRepository.findById(serviceId).orElseThrow {
            error("Service Id:$serviceId  does not exist")
        }
        entitlementRepository.deleteAssetContractEntitlement(serviceId)
    }

}