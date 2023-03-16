package com.r3.ncr.api.service

import com.r3.ncr.api.dto.filter.ContractRequestFilter
import com.r3.ncr.api.exception.ContractNotExistException
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.ContractDoc
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import java.util.*

interface ContractService {

    fun createContract(contract: Contract): String
    fun createContractDoc(contractDoc: ContractDoc): String
    fun getContractById(contractId: String): Contract
    fun getContractDocById(contractDocId: String): ContractDoc
    fun listActiveContract(contractRequestFilter: ContractRequestFilter?, pageable: Pageable): Page<Contract>
    fun deleteContract(contractId: String)
    fun updateContract(contractId: String, contract: Contract): Contract
    fun getContractByCustomer(customerId: String, pageable: Pageable): Page<Contract>
    fun listContractDocs(contractId: String): List<ContractDoc>
    fun deleteContractDoc(contractDocId: String)

}

@Service
class ContractServiceImpl(
    private val contractRepository: ContractRepository,
    private val serviceRepository: ServiceRepository,
    private val contractDocRepository: ContractDocRepository,
    private val assetRepository: AssetRepository
) : ContractService {

    override fun createContract(contract: Contract): String {
        if (contractRepository.findByContractNbr(contract.contractNbr).isPresent)
            throw DataIntegrityViolationException("Contract already exists with contractNbr ${contract.contractNbr}")

        val uuid = UUID.randomUUID().toString()
        contractRepository.save(contract.copy(id = uuid))
        return uuid
    }

    override fun getContractById(contractId: String): Contract = contractRepository.findById(contractId).get()

    override fun getContractDocById(contractDocId: String): ContractDoc = contractDocRepository.findById(contractDocId).get()

    override fun listActiveContract(contractRequestFilter: ContractRequestFilter?, pageable: Pageable): Page<Contract> {
        return contractRepository.findAll(CriteriaSpecBuilderUtil.buildContractSpecification(contractRequestFilter), pageable)
    }

    override fun updateContract(contractId: String, modifiedContract: Contract): Contract {
        val contract = contractRepository.getOne(contractId)

        return contractRepository.save(
            contract.copy(
                category = modifiedContract.category?:contract.category,
                ncrId = modifiedContract.ncrId?:contract.ncrId,
                status = modifiedContract.status?:contract.status,
                startDate = modifiedContract.startDate?:contract.startDate,
                endDate = modifiedContract.endDate?:contract.endDate,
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

    override fun createContractDoc(contractDoc: ContractDoc): String {
        contractDocRepository.save(contractDoc)
        return contractDoc.id!!
    }

    override fun listContractDocs(contractId: String): List<ContractDoc> =
        contractDocRepository.listActiveContractDoc(contractId)

    override fun deleteContractDoc(contractDocId: String) {
        contractDocRepository.findById(contractDocId).orElseThrow {
            error("ContractDoc Id:$contractDocId  does not exist")
        }
        contractDocRepository.deleteContractDoc(contractDocId)
    }

}