package com.r3.manawan.api.repository

import com.r3.manawan.api.model.BasisToken
import com.r3.manawan.api.model.enum.Status
import com.r3.manawan.cordapp.states.PaymentStateStatus
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
interface BasisTokenRepository : JpaRepository<BasisToken, String?>, JpaSpecificationExecutor<BasisToken> {

    @Modifying
    @Transactional
    @Query("update BasisToken set status = :status where id = :basisTokenId")
    fun setStatus(basisTokenId: String, status: Status)

    @Modifying
    @Transactional
    @Query("update BasisToken set ledgerId = :ledgerId, manawanTokenId = :manawanTokenId where id = :basisTokenId")
    fun setLedgerIds(basisTokenId: String, ledgerId: String, manawanTokenId: String)

    @Modifying
    @Transactional
    @Query("update BasisToken set manawanTokenId = :manawanTokenId where id = :basisTokenId")
    fun setManawanTokenId(basisTokenId: String, manawanTokenId: String)

    @Query("select f.basisTokens from FileStorage f where f.id = :id")
    fun getAllBasisTokensByFileStorage(id: String): List<BasisToken>

    @Query("select b from BasisToken b where b.fileStorage.id = :fileId and b.status = :status")
    fun getAllBasisTokensByFileStorageAndStatus(fileId: String, status: Status): List<BasisToken>

    @Query("select b from BasisToken b where b.originatorId = :originatorId and b.contractNumber = :contractNumber")
    fun getAllBasisTokensByOriginatorAndContractNumber(originatorId: String, contractNumber: Int) : List<BasisToken?>

    @Query("select manawanTokenId from BasisToken where originatorId = :originatorId")
    fun getManawanTokenIdsByOriginatorId(originatorId: String): List<String>

    @Query("select b from BasisToken b where b.ledgerId = :ledgerId")
    fun getBasisTokenByLedgerId(ledgerId: String): BasisToken

    @Modifying
    @Transactional
    @Query("update BasisToken set paymentState = :paymentStateStatus where id = :basisTokenId")
    fun updateStatusPayment(basisTokenId: String, paymentStateStatus: PaymentStateStatus)
}
