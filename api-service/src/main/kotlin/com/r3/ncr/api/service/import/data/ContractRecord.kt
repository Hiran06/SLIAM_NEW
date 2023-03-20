package com.r3.ncr.api.service.import.data

import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.ContractAsset
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.enum.ContractCategory
import com.r3.ncr.cordapp.states.contract.ContractStatus
import java.time.LocalDate
import java.time.LocalDateTime

data class ContractRecord(

    val contractNbr: String?,
    val category: ContractCategory?,
    val customerNbr: String?,
    val ncrId: String?,
    val status: ContractStatus?,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val assets: Array<String>?,
    val services: Array<String>?

)


fun ContractRecord.toModel(id: String, createdBy: String, customer: Customer, contractAssets: Set<ContractAsset>?) = Contract(
    id = id,
    contractNbr = contractNbr!!,
    category = category!!,
    ncrId = ncrId,
    status = status!!,
    startDate = startDate,
    endDate = endDate,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = LocalDateTime.now(),
    updatedAt = LocalDateTime.now(),
    isactive = true,
    isdeleted = false,
    customer = customer,
    assets = contractAssets,
    services = null
)

fun Contract.toUpdateModel(createdBy: String, contractRecord: ContractRecord, customer: Customer, contractAssets: Set<ContractAsset>?) = Contract(
    id = id,
    contractNbr = contractRecord.contractNbr!!,
    category = contractRecord.category?:ContractCategory.service,
    ncrId = contractRecord.ncrId,
    status = contractRecord.status,
    startDate = contractRecord.startDate,
    endDate = contractRecord.endDate,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt,
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = true,
    isdeleted = false,
    customer = customer,
    assets = contractAssets,
    services = null
)