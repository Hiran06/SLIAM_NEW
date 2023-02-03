package com.r3.manawan.cordapp.services

import com.r3.manawan.cordapp.flows.localDate
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.states.ManawanToken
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
import net.corda.core.node.services.vault.Builder.max
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.serialization.SingletonSerializeAsToken

@CordaService
class CalculateCouponPaymentService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun calculateCouponPayment(token: ManawanToken, manawanAccount: UUID, investorAccount: UUID): PaymentData {

        val lastCouponPaymentDate = serviceHub.vaultService.queryBy<Payment>(
            VaultCustomQueryCriteria(
                ManawanSchemaV1.PersistentPayment::scheduledDate.max()
            ).and(
                VaultCustomQueryCriteria(
                    ManawanSchemaV1.PersistentPayment::tokenId.equal(token.id)
                )
            ).and(
                VaultCustomQueryCriteria(
                    ManawanSchemaV1.PersistentPayment::type.equal(PaymentStatus.COUPON_PAYMENT)
                )
            )
        ).otherResults

        val scheduledDate = when (lastCouponPaymentDate.firstOrNull()) {
            null -> serviceHub.localDate().plusMonths(token.couponPaymentOffset.toLong())
            else -> LocalDate.parse(lastCouponPaymentDate.first().toString()).plusMonths(1) // monthly for now
//                .plusMonths(token.couponPaymentFrequencyMonths.toLong())
        }

        return PaymentData(
            state = PaymentState.SCHEDULED,
            type = PaymentStatus.COUPON_PAYMENT,
            tokenId = token.id,
            fromAccount = manawanAccount,
            toAccount = investorAccount,
            scheduledDate = scheduledDate,
            scheduledAmount = (token.notionalValue!! * token.nominalCouponPercent * 0.01) / 12
        )

    }

}
