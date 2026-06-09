package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.repository.projections.CombinedServiceProjection

@JsonInclude(JsonInclude.Include.NON_NULL)
data class CombinedServiceDto(
    val serviceType: String?,
    val serviceDescription: String?,
    val serviceNbr: String?,
    val contractModifier: String?,
    val contractNbr: String?,
    val serviceStatus: String?,
    val recommendedAction: String?
)

fun CombinedServiceProjection.toDto() = CombinedServiceDto(
    serviceType = serviceType,
    serviceDescription = serviceDescription,
    serviceNbr = serviceNbr,
    contractModifier = contractModifier,
    contractNbr = contractNbr,
    serviceStatus = serviceStatus,
    recommendedAction = recommendedAction
)
