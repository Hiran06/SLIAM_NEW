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

fun ServiceRecord.toModel(id: String, modifiedBy: String, asset: Asset?, contract: Contract?) = Service(
    id = id,
    serviceNbr = serviceNbr!!,
    serviceCategory = serviceCategory,
    serviceDesc = serviceDesc,
    createdBy = modifiedBy,
    updatedBy = modifiedBy,
    createdAt = LocalDateTime.now(),
    updatedAt = LocalDateTime.now(),
    isactive = true,
    isdeleted = false,
    asset = asset,
    contract = contract
)

fun Service.toUpdateModel(modifiedBy: String, serviceRecord: ServiceRecord, asset: Asset?, contract: Contract?) = Service(
    id = id,
    serviceNbr = serviceRecord.serviceNbr!!,
    serviceCategory = serviceRecord.serviceCategory,
    serviceDesc = serviceRecord.serviceDesc,
    createdBy = modifiedBy,
    updatedBy = modifiedBy,
    createdAt = LocalDateTime.now(),
    updatedAt = LocalDateTime.now(),
    isactive = true,
    isdeleted = false,
    asset = asset,
    contract = contract
)
