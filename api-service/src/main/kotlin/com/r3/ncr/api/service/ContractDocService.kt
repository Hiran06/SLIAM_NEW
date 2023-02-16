package com.r3.ncr.api.service

import com.r3.ncr.api.model.ContractDoc
import com.r3.ncr.api.repository.ContractDocRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import java.util.*

interface ContractDocService {

    fun createContractDoc(contractDoc: ContractDoc): String
    fun getContractDocById(contractDocId: String): ContractDoc
    fun listActiveContractDoc(): List<ContractDoc>
    fun deleteContractDoc(contractDocId: String)
    fun updateContractDoc(contractDocId: String, contractDoc: ContractDoc): ContractDoc
    fun getContractDocByContractId(category: String): List<ContractDoc>
}

@Service
class ContractDocServiceImpl(private val contractDocRepository: ContractDocRepository) : ContractDocService {

    override fun createContractDoc(contractDoc: ContractDoc): String {
        val uuid = UUID.randomUUID().toString()
        contractDocRepository.save(contractDoc.copy(id = uuid))
        return uuid
    }

    override fun getContractDocById(contractDocId: String): ContractDoc = contractDocRepository.findById(contractDocId).get()

    override fun getContractDocByContractId(contractId: String): List<ContractDoc> = contractDocRepository.findByContract(contractId)

    override fun listActiveContractDoc(): List<ContractDoc> {
        return contractDocRepository.listActiveContractDoc().toList()
    }

    override fun updateContractDoc(contractDocId: String, modifiedContractDoc: ContractDoc): ContractDoc {
        val contractDoc = contractDocRepository.getOne(contractDocId)

        return contractDocRepository.save(contractDoc.copy(
            contract = modifiedContractDoc.contract,
            docName = modifiedContractDoc.docName,
            docLocation = modifiedContractDoc.docLocation,
            updatedBy = modifiedContractDoc.updatedBy,
            updatedAt = LocalDateTime.now()
        ))
    }

    override fun deleteContractDoc(contractDocId: String) {
        contractDocRepository.findById(contractDocId).orElseThrow{
            error("ContractDoc Id:$contractDocId  does not exist")
        }
        contractDocRepository.deleteContractDoc(contractDocId)
    }

}