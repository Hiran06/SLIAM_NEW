package com.r3.ncr.api.dto.filter

import com.r3.ncr.api.dto.CustomerDto
import com.r3.ncr.api.model.enum.AssetStatus
import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.api.model.enum.ContractCategory
import com.r3.ncr.api.model.enum.ContractStatus
import java.time.LocalDate
import java.time.LocalDateTime

data class ContractRequestFilter(
    val searchKeyword: String?,
    val contractNbr: String?,
    val assetSerialNbr: String?,
    val category: ContractCategory? = ContractCategory.service,
    val ncrId: String?,
    val status: ContractStatus?,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    val customerId: String?,
    val assetId: String?,
    val service: String?,

    val createdBy: String?,
    val createdAtFrom: LocalDateTime?,
    val createdAtTo: LocalDateTime?,
    val updatedAtFrom: LocalDateTime?,
    val updatedAtTo: LocalDateTime?,
    val active: Boolean?,

    val sort: List<String>?
){
    constructor(status: ContractStatus?, assetId: String?, customerId: String?): this(
        null,
        null,
        null,
        null,
        null,
        status,
        null,
        null,
        customerId,
        assetId,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null
    )
}
