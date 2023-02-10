package com.r3.ncr.api.service

import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.repository.ContractRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import java.util.*

interface ContractService {

    fun createContract(contract: Contract): String
    fun getContractById(contractId: String): Contract
    fun listActiveContract(): List<Contract>
    fun deleteContract(contractId: String)
    fun updateContract(contractId: String, contract: Contract): Contract
    fun getContractByCustomer(customerId: String): List<Contract>
}

@Service
class ContractServiceImpl(private val contractRepository: ContractRepository) : ContractService {

    override fun createContract(contract: Contract): String {
        if (contractRepository.findByContractNbr(contract.contractNbr).isPresent)
            throw DataIntegrityViolationException("Contract already exists with contractNbr ${contract.contractNbr}")

        val uuid = UUID.randomUUID().toString()
        contractRepository.save(contract.copy(id = uuid))
        return uuid
    }

    override fun getContractById(id: String): Contract = contractRepository.findById(id).get()

    override fun listActiveContract(): List<Contract> {
        return contractRepository.listActiveContract().toList()
    }

    override fun updateContract(contractId: String, modifiedContract: Contract): Contract {
        val contract = contractRepository.getOne(contractId)

        return contractRepository.save(contract.copy(
            category = modifiedContract.category,
            ncrId = modifiedContract.ncrId,
            status = modifiedContract.status,
            startDate = modifiedContract.startDate,
            endDate = modifiedContract.endDate,
            updatedBy = modifiedContract.updatedBy,
            updatedAt = LocalDateTime.now()
        ))
    }

    override fun getContractByCustomer(customerId: String): List<Contract> {
        return contractRepository.findByCustomer(customerId).toList()
    }


    override fun deleteContract(contractId: String) {
        contractRepository.findById(contractId).orElseThrow{
            error("Contract Id:$contractId  does not exist")
        }
        contractRepository.deleteContract(contractId)
    }

}