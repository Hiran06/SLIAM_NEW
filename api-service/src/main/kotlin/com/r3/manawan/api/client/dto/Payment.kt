package com.r3.manawan.api.client.dto

import com.r3.manawan.cordapp.states.DefaultPaymentData
import com.r3.manawan.cordapp.states.InsurancePaymentData
import com.r3.manawan.cordapp.states.Payment
import com.r3.manawan.cordapp.states.PaymentData
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import net.corda.core.contracts.StateAndRef

data class CreatePaymentsDto(val payments: List<CreatePaymentDto>)

data class CreatePaymentDto(
    val type: PaymentStatus,
    val tokenId: UUID,
    val fromAccount: UUID,
    val toAccount: UUID?, // nullable, as the accountId won't be known for investment payments (it's Manawan's account)
    val scheduledDate: LocalDate,
    val scheduledAmount: Double
)

data class PaymentDto(
    val type: PaymentStatus,
    val tokenId: UUID,
    val fromAccount: UUID,
    val toAccount: UUID,
    val scheduledDate: LocalDate,
    val scheduledAmount: Double,
    val id: UUID,
    val state: PaymentState,
    val paidDate: LocalDate?,
    val paidAmount: Double,
    val confirmedByUsername: String?,
    val createdDate: LocalDate,
    val updatedDate: LocalDate
)

fun List<StateAndRef<Payment>>.toDto() = map {
    with(it.state.data) {
        PaymentDto(
            type = PaymentStatus.valueOf(type.name),
            tokenId = tokenId,
            fromAccount = fromAccount,
            toAccount = toAccount,
            scheduledDate = scheduledDate,
            scheduledAmount = scheduledAmount,
            id = id,
            state = PaymentState.valueOf(state.name),
            paidDate = paidDate,
            paidAmount = paidAmount,
            confirmedByUsername = confirmedByUsername,
            createdDate = createdDate,
            updatedDate = updatedDate
        )
    }
}

fun CreatePaymentDto.toPaymentData() =
    PaymentData(
        type = type,
        tokenId = tokenId,
        fromAccount = fromAccount,
        toAccount = toAccount!!,
        scheduledDate = scheduledDate,
        scheduledAmount = scheduledAmount
    )


data class DefaultPaymentDto (
    val originatorAccountId: UUID,
    val basisTokenId: UUID,
    val paymentAmount: BigDecimal
)


fun List<DefaultPaymentDto>.toDefaultPaymentData() = map()
     {
        DefaultPaymentData(
            it.originatorAccountId,
            it.basisTokenId,
            it.paymentAmount
        )
    }

data class InsurancePaymentDto(
    val originatorAccountId: UUID,
    val basisTokenId: UUID,
    val paymentAmount: BigDecimal
)

fun List<InsurancePaymentDto>.toInsurancePaymentData() = map() {
    InsurancePaymentData(
        it.originatorAccountId,
        it.basisTokenId,
        it.paymentAmount
    )
}