package com.r3.ncr.api.service.import.data

import com.r3.ncr.api.extensions.toAssetClass
import com.r3.ncr.api.extensions.toLocalDateTime
import com.r3.ncr.api.model.*
import com.r3.ncr.api.model.enum.ServiceStatus
import com.r3.ncr.cordapp.states.contract.ContractStatus
import com.r3.ncr.cordapp.states.contract.ContractCategory
import java.time.LocalDateTime

data class ContractRecord(

    val contractNbr: String? = null,
    val contractModifier: String? = null,
    val category: ContractCategory? = null,
    val customerNbr: String? = null,
    val ncrId: String? = null,
    val contractStatus: String? = null,
    val contractStartDate: String? = null,
    val contractEndDate: String? = null,

    val serviceNbr: String? = null,
    val serviceLineNbr: String? = null,
    val serviceStatus: String? = null,

    val subLineProductId: String? = null,
    val subLineNbr: String? = null,
    val subLineDescription: String? = null,
    val subLineStatus: String? = null,
    val subLineSerialNbr: String? = null,
    val subLineItemInstanceNbr: String? = null,
    val subLineExternalRefNbr: String? = null,
    val subLineInstalledSiteNbr: String? = null,
    val subLineStartDate: String? = null,
    val subLineEndDate: String? = null,
    val subLineTerminationDate: String? = null,
    val subLinePreviousCustomerNbr: String? = null,
    val subLinePreviousSiteNbr: String? = null,
    val softwareKeyId: String? = null,
    val country: String? = null,

    val assets: List<String> = emptyList(),
    val services: List<String> = emptyList()

)


fun ContractRecord.toModel(
    id: String,
    status: ContractStatus,
    createdBy: String,
    customer: Customer,
    contractAssets: MutableSet<ContractAssets>? = null,
    entitlements: MutableSet<Entitlement>? = null,
    fileId: String
) = Contract(
    id = id,
    contractNbr = contractNbr!!,
    contractModifier = contractModifier!!,
    category = category,
    ncrId = ncrId,
    status = status,
    startDate = contractStartDate?.toLocalDateTime()?.toLocalDate()!!,
    endDate = contractEndDate?.toLocalDateTime()?.toLocalDate()!!,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = LocalDateTime.now(),
    updatedAt = LocalDateTime.now(),
    isactive = (status == ContractStatus.ACTIVE),
    isdeleted = false,
    customer = customer,
    assets = contractAssets ?: mutableSetOf(),
    entitlements = entitlements ?: mutableSetOf(),
    fileId = fileId,
    recent = true
)

fun ContractRecord.toAssetModel(
    createdBy: String,
    customer: Customer,
    site: Site? = null,
    fileId: String
) = Asset(
    productId =  subLineProductId!!,
    assetClass = subLineProductId.toAssetClass(),
    assetDescription = subLineDescription,
    serialNbr = subLineSerialNbr,
    itemInstance = subLineItemInstanceNbr,
    externalRefNbr = subLineExternalRefNbr,
    customer = customer,
    site = site,
    previousCustomerNbr = subLinePreviousCustomerNbr,
    previousSiteNbr = subLinePreviousSiteNbr,
    softwareKeyId = softwareKeyId,
    createdBy = createdBy,
    createdAt = LocalDateTime.now(),
    updatedBy = createdBy,
    updatedAt = LocalDateTime.now(),
    fileId = fileId
)

fun ContractRecord.toAssetServicesRawModel(
    id: String, createdAt: LocalDateTime? = null , quoteNbr: String?=null,
    serviceStatus: ServiceStatus, isProcessed: Boolean, annualRate: String? = null
) = AssetServicesRaw(
    id = id,
    itemInstance = subLineItemInstanceNbr,
    contractNbr = contractNbr,
    contractModifier = contractModifier,
    contractCategory = category,
    serviceStatus = serviceStatus,
    customerNbr = customerNbr,
    country = country,
    serviceLineNbr = serviceLineNbr,
    serviceNbr = serviceNbr,
    ncrSiteId = subLineInstalledSiteNbr,
    productId =  subLineProductId!!,
    sublineNbr = subLineNbr,
    serialNbr = subLineSerialNbr,
    subLineStartDate = subLineStartDate?.toLocalDateTime()?.toLocalDate(),
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = LocalDateTime.now(),
    quoteNbr = quoteNbr,
    isProcessed =isProcessed,
    annualRate = annualRate
)

