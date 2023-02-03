package com.r3.manawan.cordapp.services.payment

import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.states.Payment
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import java.time.LocalDate
import java.util.UUID
import net.corda.core.contracts.StateAndRef
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.Builder.greaterThanOrEqual
import net.corda.core.node.services.vault.Builder.`in`
import net.corda.core.node.services.vault.Builder.lessThanOrEqual
import net.corda.core.node.services.vault.Builder.sum
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.serialization.SingletonSerializeAsToken

@CordaService
class PaymentFinderService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun findPaymentByTokenIdAndStatus(tokenId: UUID, status: PaymentStatus): List<StateAndRef<Payment>> {
        val inputCriteria = VaultCustomQueryCriteria(
            ManawanSchemaV1.PersistentPayment::tokenId.equal(tokenId)
        ).and(
            VaultCustomQueryCriteria(ManawanSchemaV1.PersistentPayment::type.equal(status))
        )

        return serviceHub.vaultService.queryBy<Payment>(inputCriteria).states
    }

    fun findPaymentByTokenIdAndStatusAndState(tokenId: UUID, status: PaymentStatus, state: PaymentState): List<StateAndRef<Payment>> {
        val inputCriteria = VaultCustomQueryCriteria(
            ManawanSchemaV1.PersistentPayment::tokenId.equal(tokenId)
        ).and(
            VaultCustomQueryCriteria(ManawanSchemaV1.PersistentPayment::type.equal(status))
        ).and(
            VaultCustomQueryCriteria(ManawanSchemaV1.PersistentPayment::state.equal(state))
        )

        return serviceHub.vaultService.queryBy<Payment>(inputCriteria).states
    }

    fun findPaymentByTokenIdAndStatus(
        tokenId: UUID,
        status: PaymentStatus,
        state: PaymentState
    ): StateAndRef<Payment>? {
        val inputCriteria = VaultCustomQueryCriteria(
            ManawanSchemaV1.PersistentPayment::tokenId.equal(tokenId)
        ).and(
            VaultCustomQueryCriteria(ManawanSchemaV1.PersistentPayment::type.equal(status))
        ).and(
            VaultCustomQueryCriteria(ManawanSchemaV1.PersistentPayment::state.equal(state))
        )

        return serviceHub.vaultService.queryBy<Payment>(inputCriteria).states.singleOrNull()
    }

    fun findPaymentByTokenIdAndState(tokenId: UUID, state: PaymentState): List<Payment> {
        val inputCriteria = VaultCustomQueryCriteria(
            ManawanSchemaV1.PersistentPayment::tokenId.equal(tokenId)
        ).and(
            VaultCustomQueryCriteria(ManawanSchemaV1.PersistentPayment::state.equal(state))
        )

        return serviceHub.vaultService.queryBy<Payment>(inputCriteria).states.map { it.state.data }
    }

    fun findInvestmentForBasisTokens(manawanTokenId: UUID, from: LocalDate, to: LocalDate): Payment =
        serviceHub.vaultService.queryBy<Payment>(
            criteria = VaultCustomQueryCriteria(ManawanSchemaV1.PersistentPayment::tokenId.equal(manawanTokenId))
                .and(
                    VaultCustomQueryCriteria(
                        ManawanSchemaV1.PersistentPayment::updatedDate.greaterThanOrEqual(from)
                    )
                )
                .and(
                    VaultCustomQueryCriteria(
                        ManawanSchemaV1.PersistentPayment::updatedDate.lessThanOrEqual(to)
                    )
                )
                .and(VaultCustomQueryCriteria(ManawanSchemaV1.PersistentPayment::state.equal(PaymentState.CONFIRMED)))
                .and(VaultCustomQueryCriteria(ManawanSchemaV1.PersistentPayment::type.equal(PaymentStatus.INVESTMENT_PAYMENT)))
        ).states.single().state.data

    fun sumAmortizationsByInvestmentId(manawanTokenId: UUID, investmentPaymentId: UUID): Double =
        serviceHub.vaultService.queryBy<Payment>(
            criteria = VaultCustomQueryCriteria(ManawanSchemaV1.PersistentPayment::tokenId.equal(manawanTokenId))
                .and(
                    VaultCustomQueryCriteria(
                        ManawanSchemaV1.PersistentPayment::investmentId.equal(
                            investmentPaymentId
                        )
                    )
                )
                .and(VaultCustomQueryCriteria(ManawanSchemaV1.PersistentPayment::state.equal(PaymentState.CONFIRMED)))
                .and(VaultCustomQueryCriteria(ManawanSchemaV1.PersistentPayment::type.equal(PaymentStatus.AMORTISATION_PAYMENT)))
                .and(VaultCustomQueryCriteria(ManawanSchemaV1.PersistentPayment::paidAmount.sum()))
        ).otherResults.singleOrNull()?.toString()?.toDouble() ?: 0.0

    fun sumDefaultOrEarlyPayments(basisTokensIds: List<UUID>, type: PaymentStatus): Double =
        serviceHub.vaultService.queryBy<Payment>(
            criteria = VaultCustomQueryCriteria(
                ManawanSchemaV1.PersistentPayment::tokenId.`in`(
                    basisTokensIds
                )
            )
                // TODO: are those payments confirmed or stays with status [PaymentState.PROCESSING]
                .and(VaultCustomQueryCriteria(ManawanSchemaV1.PersistentPayment::state.equal(PaymentState.CONFIRMED)))
                .and(VaultCustomQueryCriteria(ManawanSchemaV1.PersistentPayment::type.equal(type)))
                .and(VaultCustomQueryCriteria(ManawanSchemaV1.PersistentPayment::paidAmount.sum()))
        ).otherResults.singleOrNull()?.toString()?.toDouble() ?: 0.0

}