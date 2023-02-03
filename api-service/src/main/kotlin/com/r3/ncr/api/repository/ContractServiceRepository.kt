package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Contractservice
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.User
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.*

@Repository
interface ContractServiceRepository : JpaRepository<Contractservice, String?>{

    //fun findByEmail(email: String): Optional<User>
    @Query("select u from User u where u.isactive = true")
    fun listActiveUser(): List<User>

    @Modifying
    @Transactional
    @Query("update User set isdeleted = true where id = :userId")
    fun deleteUser(userId: Int)

}
