package com.r3.ncr.api.repository

import com.r3.ncr.api.model.CodeLookup
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.*

@Repository
interface CodeLookupRepository : JpaRepository<CodeLookup, String?> {

    fun findByCategory(category: String): List<CodeLookup>

    fun findByCategoryAndKey(category: String, key: String): Optional<CodeLookup>

    @Query("select u from CodeLookup u where u.isactive = true and isdeleted = false")
    fun listActiveCodeLookup(): List<CodeLookup>

    @Modifying
    @Transactional
    @Query("update CodeLookup set isdeleted = true, isactive = false where id = :lookupId")
    fun deleteCodeLookup(lookupId: String)

}
