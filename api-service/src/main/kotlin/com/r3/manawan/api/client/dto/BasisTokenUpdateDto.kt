package com.r3.manawan.api.client.dto

import com.r3.manawan.api.model.MonthlyReport
import com.r3.manawan.cordapp.states.BasisTokenUpdate
import java.time.LocalDate
import java.util.UUID

data class BasisTokenUpdateDto (
    val originatorAccountId: UUID,
    val basisTokenId: UUID,
    val basisTokenUpdate: BasisTokenUpdate,
    val updateDate: LocalDate? = null
)

fun MonthlyReport.toBasisTokenUpdateDto(basisTokenId: UUID): BasisTokenUpdateDto =
    BasisTokenUpdateDto(
        originatorAccountId = UUID.fromString(originatorId),
        basisTokenId = basisTokenId,
        basisTokenUpdate = BasisTokenUpdate(
            paymentAmount = payableRate,
            paymentLateDays = delayInPaymentDays,
            earlyTermination = earlyTermination
        )
    )