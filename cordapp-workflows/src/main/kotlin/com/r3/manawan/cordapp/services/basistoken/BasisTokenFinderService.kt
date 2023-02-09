package com.r3.manawan.cordapp.services.basistoken

import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.states.BasisToken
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
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.node.services.vault.builder
import net.corda.core.serialization.SingletonSerializeAsToken

@CordaService
class BasisTokenFinderService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun findOldestScheduledPaymentById(id: UUID): StateAndRef<Payment>? {
        val inputCriteria = builder {
            VaultCustomQueryCriteria(
                ManawanSchemaV1.PersistentPayment::tokenId.equal(id)
            ).and(
                VaultCustomQueryCriteria(
                    ManawanSchemaV1.PersistentPayment::state.equal(PaymentState.SCHEDULED)
                )
            )
        }

        val scheduledPayments = serviceHub.vaultService.queryBy<Payment>(inputCriteria).states

        val earliestPayment =
            scheduledPayments.stream().map { it.state.data.scheduledDate }.min(LocalDate::compareTo).get()
        return scheduledPayments.firstOrNull { it.state.data.scheduledDate == earliestPayment }
    }

    fun findNumberOfOutstandingPayments(id: UUID): Int {
        val inputCriteria = builder {
            VaultCustomQueryCriteria(
                ManawanSchemaV1.PersistentPayment::tokenId.equal(id)
            ).and(
                VaultCustomQueryCriteria(
                    ManawanSchemaV1.PersistentPayment::state.equal(PaymentState.SCHEDULED)
                )
            )
        }

        val scheduledPayments = serviceHub.vaultService.queryBy<Payment>(inputCriteria).states

        return scheduledPayments.size
    }

    fun findScheduledLeasingPaymentsById(id: UUID): List<StateAndRef<Payment>> {
        val inputCriteria = builder {
            VaultCustomQueryCriteria(
                ManawanSchemaV1.PersistentPayment::tokenId.equal(id)
            ).and(
                VaultCustomQueryCriteria(
                    ManawanSchemaV1.PersistentPayment::state.equal(PaymentState.SCHEDULED)
                )
            ).and(
                VaultCustomQueryCriteria(
                    ManawanSchemaV1.PersistentPayment::type.equal(PaymentStatus.LEASING_PAYMENT)
                )
            )
        }

        return serviceHub.vaultService.queryBy<Payment>(inputCriteria).states
    }

    fun getBasisTokenState(ledgerId: String): BasisToken? {
        val inputCriteria = VaultCustomQueryCriteria(
            ManawanSchemaV1.PersistentBasisToken::uuid.equal(UUID.fromString(ledgerId))
        )

        return serviceHub.vaultService.queryBy<BasisToken>(inputCriteria).states.map { it.state.data }.singleOrNull()
    }

}