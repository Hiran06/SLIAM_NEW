package com.r3.ncr.api.dto

import com.r3.ncr.api.model.ServiceType
import javax.persistence.Column

class ServiceTypeDto (
    val id: String? = null,
    val serviceNbr: String? = null,
    val serviceType: String? = null,
    val serviceDescription: String? = null
)

fun ServiceType.toDto() = ServiceTypeDto(
    id = id,
    serviceNbr = serviceNbr,
    serviceType = serviceType,
    serviceDescription = serviceDescription,
)