package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.CodeLookup
import java.time.LocalDateTime

@JsonInclude(JsonInclude.Include.NON_NULL)
data class CodeLookupDto(

    val id: String?,
    val category: String,
    val key: String,
    val value: String,
    val seq: Int = 0,
    val createdBy: String,
    val updatedBy: String,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime,
    val active: Boolean = true
) {
    constructor(category: String, key: String, value: String) : this(
        "",
        category,
        key,
        value,
        1,
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now()
    )
}

fun CodeLookupDto.toModel(createdBy: String) = CodeLookup(
    id = id,
    category = category,
    key = key,
    value = value,
    seq = seq,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = active ?: true,
    isdeleted = false
)


fun CodeLookup.toCodeLookupDto(): CodeLookupDto = CodeLookupDto(
    id = id,
    category = category,
    key = key,
    value = value,
    seq = seq,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt,
    updatedAt = updatedAt,
    active = isactive
)