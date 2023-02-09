package com.r3.manawan.api.dto

import com.r3.manawan.api.client.dto.CreatePaymentDto
import com.r3.manawan.cordapp.states.PaymentStatus
import java.time.LocalDate
import java.util.UUID

data class CreateInvestmentPaymentsDto(val payments: List<CreateInvestmentPaymentDto>)

data class CreateInvestmentPaymentDto(
    val type: PaymentStatus,
    val tokenId: UUID,
    val fromAccount: UUID,
    val scheduledDate: LocalDate,
    val scheduledAmount: Double
)

fun CreateInvestmentPaymentsDto.toCreatePaymentDtos() : List<CreatePaymentDto> =
    payments.map { CreatePaymentDto(
        type = it.type,
        tokenId =  it.tokenId,
        fromAccount = it.fromAccount,
        toAccount = null,
        scheduledDate = it.scheduledDate,
        scheduledAmount = it.scheduledAmount
    )  }


