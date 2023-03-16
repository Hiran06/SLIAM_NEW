package com.r3.ncr.api.service.import.data

import com.r3.ncr.api.dto.ServiceDto
import com.r3.ncr.api.model.*
import com.r3.ncr.api.model.enum.ServiceCategory
import java.time.LocalDateTime

data class ServiceRecord (

    val serviceNbr: String,
    val serviceCategory: ServiceCategory,
    val serviceDesc: String,
    val contractNbr: String,
    val assetSerialNo: String

)

fun ServiceRecord.toModel(modifiedBy: String, assetId: String?, contractId: String?) = Service(
    serviceNbr = serviceNbr,
    serviceCategory = serviceCategory,
    serviceDesc = serviceDesc,
    createdBy = modifiedBy,
    updatedBy = modifiedBy,
    createdAt = LocalDateTime.now(),
    updatedAt = LocalDateTime.now(),
    isactive = true,
    isdeleted = false,
    assetId = assetId,
    contractId = contractId
)

fun Service.toUpdateModel(modifiedBy: String, serviceRecord: ServiceRecord, assetId: String?, contractId: String?) = Service(
    id = id,
    serviceNbr = serviceRecord.serviceNbr,
    serviceCategory = serviceRecord.serviceCategory,
    serviceDesc = serviceRecord.serviceDesc,
    createdBy = modifiedBy,
    updatedBy = modifiedBy,
    createdAt = LocalDateTime.now(),
    updatedAt = LocalDateTime.now(),
    isactive = true,
    isdeleted = false,
    assetId = assetId,
    contractId = contractId
)
