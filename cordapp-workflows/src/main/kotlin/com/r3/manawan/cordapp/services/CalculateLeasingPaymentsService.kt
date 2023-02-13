package com.r3.manawan.cordapp.services

import com.r3.manawan.cordapp.flows.localDate
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.states.BasisToken
import com.r3.manawan.cordapp.states.Payment
import com.r3.manawan.cordapp.states.PaymentData
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import java.time.LocalDate
import java.util.UUID
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.Builder.`in`
import net.corda.core.node.services.vault.Builder.notNull
import net.corda.core.node.services.vault.Builder.sum
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.serialization.SingletonSerializeAsToken

@CordaService
class CalculateLeasingPaymentsService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun calculatePerManawanTokenAndOriginator(
        manawanAccount: UUID,
        originatorId: UUID,
        tokenUpdateDate: LocalDate
    ): List<PaymentData> {

        // manawanTokenId, List<BasisTokenId>
        val tokens: MutableMap<UUID, MutableList<UUID>> = mutableMapOf()
        serviceHub.vaultService.queryBy<BasisToken>(
            criteria = VaultCustomQueryCriteria(
                ManawanSchemaV1.PersistentBasisToken::manawanToken.notNull()
            ).and(VaultCustomQueryCriteria(
                ManawanSchemaV1.PersistentBasisToken::originatorId.equal(originatorId)
            ))
        ).states.forEach {
            tokens[it.state.data.manawanTokenId!!]?.add(it.state.data.id)
            tokens.putIfAbsent(it.state.data.manawanTokenId!!, mutableListOf(it.state.data.id))
        }

        val payments = tokens.map { (manawanToken, basisTokens) ->
            val inputCriteria = VaultCustomQueryCriteria(
                ManawanSchemaV1.PersistentPayment::tokenId.`in`(basisTokens)
            )
            // TODO must make sure the flow runs after the basisTokens update
            // LocalDate.now() - must make sure the flow runs after the basisTokens update
            val datesCriteria = VaultCustomQueryCriteria(
                ManawanSchemaV1.PersistentPayment::paidDate.equal(tokenUpdateDate)
            )
            val sumCriteria = VaultCustomQueryCriteria(
                ManawanSchemaV1.PersistentPayment::paidAmount.sum()
            )
            val sumAmount = serviceHub.vaultService.queryBy<Payment>(
                inputCriteria.and(sumCriteria).and(datesCriteria)
            ).otherResults

            PaymentData(
                state = PaymentState.SCHEDULED,
                type = PaymentStatus.LEASING_PAYMENT,
                tokenId = manawanToken,
                fromAccount = originatorId,
                toAccount = manawanAccount,
                scheduledDate = serviceHub.localDate(),
                scheduledAmount = sumAmount[0].toString().toDouble()
            )
        }

        return payments
    }
}
