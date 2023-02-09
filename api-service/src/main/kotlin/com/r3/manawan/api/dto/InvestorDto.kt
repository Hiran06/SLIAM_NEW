package com.r3.manawan.api.dto

import com.r3.manawan.api.model.Investor
import java.time.LocalDate

data class InvestorDto(
    val investorName: String,
    val investorType: String,
    val country: String,
    val investorLEI: String,
    val calculatedRiskLevel: String,
    val investorAddress: String,
    val primaryContactName: String,
    val investorPrimaryPhone: String,
    val investorPrimaryEmail: String,
    val state: String? = null,
    val createdDate: LocalDate? = null
)

fun InvestorDto.toModel(createdBy: String) =
    Investor(
        investorName = investorName,
        investorType = investorType,
        country = country,
        investorLEI = investorLEI,
        calculatedRiskLevel = calculatedRiskLevel,
        investorAddress = investorAddress,
        primaryContactName = primaryContactName,
        investorPrimaryPhone = investorPrimaryPhone,
        investorPrimaryEmail = investorPrimaryEmail,
        state = state,
        createdBy = createdBy,
        createdDate = createdDate ?: LocalDate.now()
    )