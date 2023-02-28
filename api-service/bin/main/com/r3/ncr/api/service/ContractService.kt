package com.r3.ncr.api.service

import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.ContractDoc
import com.r3.ncr.api.repository.ContractDocRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.ServiceRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import java.time.LocalDateTime
import java.util.*

interface ContractService {

    fun createContract(contract: Contract): String
    fun getContractById(contractId: String): Contract
    fun listActiveContract(pageable: Pageable): Page<Contract>
    fun deleteContract(contractId: String)
    fun updateContract(contractId: String, contract: Contract): Contract
    fun getContractByCustomer(customerId: String, pageable: Pageable): Page<Contract>
    fun createContractService(service: com.r3.ncr.api.model.Service): String
    fun getContractServiceById(contractServiceId: String): com.r3.ncr.api.model.Service
    fun listActiveContractService(): List<com.r3.ncr.api.model.Service>
    fun deleteContractService(contractServiceId: String)
    fun updateContractService(
        contractServiceId: String,
        service: com.r3.ncr.api.model.Service
    ): com.r3.ncr.api.model.Service

    fun findByContractId(contractId: String): List<com.r3.ncr.api.model.Service>
    fun createContractDoc(contractId: String, contractDocFile: MultipartFile): String
    fun deleteContractDoc(contractDocId: String)
    fun getContractDocByContractId(contractId: String): List<ContractDoc>
}

@Service
class ContractServiceImpl(
    private val contractRepository: ContractRepository,
    private val serviceRepository: ServiceRepository,
    private val contractDocRepository: ContractDocRepository
) : ContractService {

    override fun createContract(contract: Contract): String {
        if (contractRepository.findByContractNbr(contract.contractNbr).isPresent)
            throw DataIntegrityViolationException("Contract already exists with contractNbr ${contract.contractNbr}")

        val uuid = UUID.randomUUID().toString()
        contractRepository.save(contract.copy(id = uuid))
        return uuid
    }

    override fun getContractById(contractId: String): Contract = contractRepository.findById(contractId).get()

    override fun listActiveContract(pageable: Pageable): Page<Contract> {
        return contractRepository.listActiveContractWithPagination(pageable)
    }

    override fun updateContract(contractId: String, modifiedContract: Contract): Contract {
        val contract = contractRepository.getOne(contractId)

        return contractRepository.save(
            contract.copy(
                category = modifiedContract.category,
                ncrId = modifiedContract.ncrId,
                status = modifiedContract.status,
                startDate = modifiedContract.startDate,
                endDate = modifiedContract.endDate,
                updatedBy = modifiedContract.updatedBy,
                updatedAt = LocalDateTime.now()
            )
        )
    }

    override fun getContractByCustomer(customerId: String, pageable: Pageable): Page<Contract> {
        return contractRepository.findByCustomerIdWithPagination(customerId, pageable)
    }


    override fun deleteContract(contractId: String) {
        contractRepository.findById(contractId).orElseThrow {
            error("Contract Id:$contractId  does not exist")
        }
        contractRepository.deleteContract(contractId)
    }

    override fun createContractService(service: com.r3.ncr.api.model.Service): String {
        if (serviceRepository.findByServiceNbr(service.serviceNbr).isPresent)
            throw DataIntegrityViolationException("ContractService already exists with contractServiceNbr ${service.serviceNbr}")

        val uuid = UUID.randomUUID().toString()
        serviceRepository.save(service.copy(id = uuid))
        return uuid
    }

    override fun getContractServiceById(id: String): com.r3.ncr.api.model.Service = serviceRepository.findById(id).get()

    override fun listActiveContractService(): List<com.r3.ncr.api.model.Service> {
        return serviceRepository.listActiveContractservice().toList()
    }

    override fun updateContractService(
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

    override fun findByContractId(contractId: String): List<com.r3.ncr.api.model.Service> {
        return serviceRepository.findByContract(contractId).toList()
    }

    override fun deleteContractService(contractserviceId: String) {
        serviceRepository.findById(contractserviceId).orElseThrow {
            error("Contract Service Id:$contractserviceId  does not exist")
        }
        serviceRepository.deleteContractservice(contractserviceId)
    }

    override fun createContractDoc(contractId: String, contractDocFile: MultipartFile): String {
        val uuid = UUID.randomUUID().toString()
        //TODO:: Upload Contract Doc and log it into db or On leadger db


        //contractDocRepository.save(contractDoc.copy(id = uuid))
        return uuid
    }

    override fun getContractDocByContractId(contractId: String): List<ContractDoc> =
        contractDocRepository.findByContract(contractId)

    override fun deleteContractDoc(contractDocId: String) {
        contractDocRepository.findById(contractDocId).orElseThrow {
            error("ContractDoc Id:$contractDocId  does not exist")
        }
        contractDocRepository.deleteContractDoc(contractDocId)
    }

}