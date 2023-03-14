package com.r3.ncr.api.service

import com.r3.ncr.api.repository.*
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import java.util.*

interface ServiceService {

    fun createService(service: com.r3.ncr.api.model.Service): String
    fun getServiceById(serviceId: String): com.r3.ncr.api.model.Service
    fun findServiceByContract(contractId: String): List<com.r3.ncr.api.model.Service>
    fun findServiceByAsset(assetId: String): List<com.r3.ncr.api.model.Service>
    fun listService(): List<com.r3.ncr.api.model.Service>
    fun deleteService(serviceId: String)
    fun updateService(
        serviceId: String,
        modifiedService: com.r3.ncr.api.model.Service
    ): com.r3.ncr.api.model.Service

}

@Service
class ServiceServiceImpl (private val serviceRepository: ServiceRepository) : ServiceService {

    override fun createService(service: com.r3.ncr.api.model.Service): String {
        var uuid = ""
        var serviceList : List<com.r3.ncr.api.model.Service>? = null

        if(service.asset?.id != null && service.serviceCategory != null){
            serviceList = serviceRepository.findByAssetAndServiceCategory(service.asset.id, service.serviceCategory)
        }

        if(service.contract?.id != null && service.serviceCategory != null){
            serviceList = serviceRepository.findByContractAndServiceCategory(service.contract.id, service.serviceCategory)
        }

        if(serviceList == null || serviceList.isEmpty()){
            uuid = UUID.randomUUID().toString()
            serviceRepository.save(service.copy(id = uuid))
            return uuid
        }else{
            uuid = serviceList.first().id.toString()
        }
        return uuid
    }

    override fun getServiceById(serviceId: String): com.r3.ncr.api.model.Service = serviceRepository.findById(serviceId).get()

    override fun listService(): List<com.r3.ncr.api.model.Service> {
        return serviceRepository.listActiveService().toList()
    }

    override fun updateService(
        serviceId: String,
        modifiedService: com.r3.ncr.api.model.Service
    ): com.r3.ncr.api.model.Service {
        val service = serviceRepository.getOne(serviceId)

        return serviceRepository.save(
            service.copy(
                serviceCategory = modifiedService.serviceCategory?: service.serviceCategory,
                serviceNbr = modifiedService.serviceNbr?: service.serviceNbr,
                serviceDesc = modifiedService.serviceDesc?: service.serviceDesc,
                contract = modifiedService.contract?: service.contract,
                updatedBy = modifiedService.updatedBy,
                updatedAt = LocalDateTime.now()
            )
        )
    }

    override fun findServiceByContract(contractId: String): List<com.r3.ncr.api.model.Service> {
        return serviceRepository.findByContract(contractId).toList()
    }

    override fun findServiceByAsset(assetId: String): List<com.r3.ncr.api.model.Service> {
        return serviceRepository.findByAsset(assetId).toList()
    }

    override fun deleteService(serviceId: String) {
        serviceRepository.findById(serviceId).orElseThrow {
            error("Service Id:$serviceId  does not exist")
        }
        serviceRepository.deleteService(serviceId)
    }

}