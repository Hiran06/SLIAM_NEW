package com.r3.manawan.api.dto

import com.r3.manawan.api.client.dto.BasisTokenUploads
import com.r3.manawan.api.model.enum.Status
import java.time.LocalDate

data class CalculationDto(
    val status: Status,
    val percentage: Int,
    val created: Int,
    val refused: Int
)

fun CalculationDto.toBasisTokenUploads(id: String, createdDate: LocalDate, updatedDate: LocalDate) =
    BasisTokenUploads(
        id = id,
        status = status.toString(),
        percentComplete = percentage,
        created = created,
        refused = refused,
        createdDate = createdDate,
        updatedDate = updatedDate
    )