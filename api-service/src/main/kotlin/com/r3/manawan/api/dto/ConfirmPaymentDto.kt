package com.r3.manawan.api.dto

import java.time.LocalDate

data class ConfirmPaymentDto(
    val paidDate: LocalDate,
    val paidAmount: Double,
    val paymentLateDays: Int = 0
)