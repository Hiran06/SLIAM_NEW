package com.r3.ncr.api.service

import com.r3.ncr.api.model.CodeLookup
import com.r3.ncr.api.repository.CodeLookupRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import java.util.*

interface CodeLookupService {

    fun createCodeLookup(codeLookup: CodeLookup): String
    fun getCodeLookupById(codeLookupId: String): CodeLookup
    fun listActiveCodeLookup(): List<CodeLookup>
    fun deleteCodeLookup(codeLookupId: String)
    fun updateCodeLookup(codeLookupId: String, codeLookup: CodeLookup): CodeLookup
    fun getCodeLookupByCategory(category: String): List<CodeLookup>
}

@Service
class CodeLookupServiceImpl(private val codeLookupRepository: CodeLookupRepository) : CodeLookupService {

    override fun createCodeLookup(codeLookup: CodeLookup): String {
        if (codeLookupRepository.findByCategoryAndKey(codeLookup.category, codeLookup.key).isPresent)
            throw DataIntegrityViolationException("CodeLookup either deleted or exists with Category: ${codeLookup.category} and Key: ${codeLookup.key}")

        val uuid = UUID.randomUUID().toString()
        codeLookupRepository.save(codeLookup.copy(id = uuid))
        return uuid
    }

    override fun getCodeLookupById(codeLookupId: String): CodeLookup = codeLookupRepository.findById(codeLookupId).get()

    override fun getCodeLookupByCategory(category: String): List<CodeLookup> =
        codeLookupRepository.findByCategory(category)

    override fun listActiveCodeLookup(): List<CodeLookup> {
        return codeLookupRepository.listActiveCodeLookup().toList()
    }

    override fun updateCodeLookup(codeLookupId: String, modifiedCodeLookup: CodeLookup): CodeLookup {
        val codeLookup = codeLookupRepository.getOne(codeLookupId)

        return codeLookupRepository.save(
            codeLookup.copy(
                category = modifiedCodeLookup.category,
                key = modifiedCodeLookup.key,
                value = modifiedCodeLookup.value,
                seq = modifiedCodeLookup.seq,
                updatedAt = LocalDateTime.now()
            )
        )
    }

    override fun deleteCodeLookup(codeLookupId: String) {
        codeLookupRepository.findById(codeLookupId).orElseThrow {
            error("CodeLookup record Id:$codeLookupId  does not exist")
        }
        codeLookupRepository.deleteCodeLookup(codeLookupId)
    }

}