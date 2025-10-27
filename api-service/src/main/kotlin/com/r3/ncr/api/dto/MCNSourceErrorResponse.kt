package com.r3.ncr.api.dto

data class MCNSourceErrorResponse (
    val errors : Errors
)

data class Errors(
    val body: List<String>
)