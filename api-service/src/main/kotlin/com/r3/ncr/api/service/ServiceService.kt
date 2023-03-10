package com.r3.ncr.api.service

import com.r3.ncr.api.repository.*
import org.springframework.dao.DataIntegrityViolationException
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
        if (serviceRepository.findByServiceNbr(service.serviceNbr).isPresent)
            throw DataIntegrityViolationException("ContractService either deleted or exists with serviceNbr: ${service.serviceNbr}")

        val uuid = UUID.randomUUID().toString()
        serviceRepository.save(service.copy(id = uuid))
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
        val contractService = serviceRepository.getOne(serviceId)

        return serviceRepository.save(
            contractService.copy(
                serviceCategory = modifiedService.serviceCategory,
                serviceNbr = modifiedService.serviceNbr,
                serviceDesc = modifiedService.serviceDesc,
                contract = modifiedService.contract,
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
            error("Contract Service Id:$serviceId  does not exist")
        }
        serviceRepository.deleteService(serviceId)
    }

}