package com.r3.ncr.api.service.import.data

import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.model.enum.ContractCategory
import com.r3.ncr.cordapp.states.contract.ContractStatus
import java.time.LocalDate
import java.time.LocalDateTime

data class ContractRecord(

    val contractNbr: String? = null,
    val category: ContractCategory? = null,
    val customerNbr: String? = null,
    val ncrId: String? = null,
    val status: ContractStatus? = null,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val assets: List<String> = emptyList(),
    val services: List<String> = emptyList()

)


fun ContractRecord.toModel(id: String, createdBy: String, status: ContractStatus, customer: Customer, contractAssets: MutableSet<Asset>?, entitlements: MutableSet<Entitlement>?, fileId: String) = Contract(
    id = id,
    contractNbr = contractNbr!!,
    contractModifier = null,
    category = category!!,
    ncrId = ncrId,
    status = status,
    startDate = startDate,
    endDate = endDate,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = LocalDateTime.now(),
    updatedAt = LocalDateTime.now(),
    isactive = true,
    isdeleted = false,
    customer = customer,
    assets = contractAssets?:mutableSetOf(),
    entitlements = entitlements?:mutableSetOf(),
    fileId = fileId
)

fun Contract.toUpdatedModel(modifiedBy: String, status: ContractStatus, contractRecord: ContractRecord, contractAssets: MutableSet<Asset>?, entitlements: MutableSet<Entitlement>?, fileId: String) = this.copy(
    category = contractRecord.category?:ContractCategory.service,
    status = status,
    updatedBy = modifiedBy,
    updatedAt = updatedAt ?: LocalDateTime.now(),
    assets = contractAssets?:mutableSetOf(),
    entitlements = entitlements?:mutableSetOf(),
    fileId = fileId
)