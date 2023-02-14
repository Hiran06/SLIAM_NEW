package com.r3.ncr.api.service

import com.r3.ncr.api.model.Contractservice
import com.r3.ncr.api.repository.ContractserviceRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import java.util.*

interface ContractserviceService {
    fun createContractservice(contractservice: Contractservice): String
    fun getContractserviceById(contractserviceId: String): Contractservice
    fun listActiveContractservice(): List<Contractservice>
    fun deleteContractservice(contractserviceId: String)
    fun updateContractservice(contractserviceId: String, contractservice: Contractservice): Contractservice
    fun findByContractId(contractId: String): List<Contractservice>
}

@Service
class ContractserviceServiceImpl(private val contractserviceRepository: ContractserviceRepository) : ContractserviceService {

    override fun createContractservice(contractservice: Contractservice): String {
        if (contractserviceRepository.findByServiceNbr(contractservice.serviceNbr).isPresent)
            throw DataIntegrityViolationException("Contractservice already exists with contractserviceNbr ${contractservice.serviceNbr}")

        val uuid = UUID.randomUUID().toString()
        contractserviceRepository.save(contractservice.copy(id = uuid))
        return uuid
    }

    override fun getContractserviceById(id: String): Contractservice = contractserviceRepository.findById(id).get()

    override fun listActiveContractservice(): List<Contractservice> {
        return contractserviceRepository.listActiveContractservice().toList()
    }

    override fun updateContractservice(contractserviceId: String, modifiedContractservice: Contractservice): Contractservice {
        val contractService = contractserviceRepository.getOne(contractserviceId)

        return contractserviceRepository.save(contractService.copy(
            serviceCategory = modifiedContractservice.serviceCategory,
            serviceNbr = modifiedContractservice.serviceNbr,
            serviceDesc = modifiedContractservice.serviceDesc,
            contract = modifiedContractservice.contract,
            updatedBy = modifiedContractservice.updatedBy,
            updatedAt = LocalDateTime.now()
        ))
    }

    override fun findByContractId(contractId: String): List<Contractservice> {
        return contractserviceRepository.findByContract(contractId).toList()
    }


    override fun deleteContractservice(contractserviceId: String) {
        contractserviceRepository.findById(contractserviceId).orElseThrow{
            error("Contract Service Id:$contractserviceId  does not exist")
        }
        contractserviceRepository.deleteContractservice(contractserviceId)
    }

}