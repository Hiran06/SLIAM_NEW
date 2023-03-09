package com.r3.ncr.api.service.import.data

import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.enum.ContractCategory
import com.r3.ncr.api.model.enum.ContractStatus
import java.time.LocalDate
import java.time.LocalDateTime

data class ContractRecord(

    val contractNbr: String?,
    val category: String,
    val customerNbr: String?,
    val ncrId: String?,
    val status: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val assets: List<AssetRecord>?,
    val services: List<ServiceRecord>?

)