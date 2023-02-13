package com.r3.manawan.api.dto

import com.r3.manawan.api.model.Originator
import java.time.LocalDate

data class OriginatorDto(
    val originatorName: String,
    val legalEntity: String,
    val country: String,
    val tradeRegisterNumber: String,
    val licenceType: String,
    val regulator: String,
    val address: String,
    val legalRepresentative: String,
    val businessActivityType: String,
    val incorporationDate: String,
    val primaryPhone: String,
    val primaryEmail: String,
    val state: String? = null,
    val createdDate: LocalDate? = null
)

fun OriginatorDto.toModel(createdBy: String) =
    Originator(
        originatorName = originatorName,
        legalEntity = legalEntity,
        country = country,
        tradeRegisterNumber = tradeRegisterNumber,
        licenceType = licenceType,
        regulator = regulator,
        address = address,
        legalRepresentative = legalRepresentative,
        businessActivityType = businessActivityType,
        incorporationDate = incorporationDate,
        primaryEmail = primaryPhone,
        primaryPhone = primaryEmail,
        state = state,
        createdBy = createdBy,
        createdDate = createdDate ?: LocalDate.now()
    )