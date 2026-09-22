package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.repository.projections.CombinedServiceProjection

@JsonInclude(JsonInclude.Include.NON_NULL)
data class CombinedServiceDto(
    val serviceType: String?,
    val serviceDescription: String?,
    val serviceNbr: String?,
    val sublineNbr: String?,
    val contractModifier: String?,
    val contractNbr: String?,
    val serviceStatus: String?,
    val recommendedAction: String?
){
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as CombinedServiceDto

        if (serviceNbr != other.serviceNbr) return false
        if (sublineNbr != other.sublineNbr) return false
        if (contractModifier != other.contractModifier) return false
        if (contractNbr != other.contractNbr) return false

        return true
    }

    override fun hashCode(): Int {
        var result = serviceNbr?.hashCode() ?: 0
        result = 31 * result + (sublineNbr?.hashCode() ?: 0)
        result = 31 * result + (contractModifier?.hashCode() ?: 0)
        result = 31 * result + (contractNbr?.hashCode() ?: 0)
        return result
    }
}
