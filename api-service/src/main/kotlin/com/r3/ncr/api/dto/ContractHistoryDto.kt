package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.cordapp.states.contract.ContractAssetRecord
import com.r3.ncr.cordapp.states.contract.ContractStatus
import com.r3.ncr.cordapp.states.contract.EntitlementRecord
import net.corda.core.identity.CordaX500Name
import java.time.LocalDateTime
import java.util.*

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ContractHistoryDto(
    val historyStateId: String? = null,

    val contractId: String? = null,
    val contractNbr: String,
    val contractModifier: String,
    val status: ContractStatus? = null,
    val customer: CustomerDto? = null,
    val actionOwner: String? = null,
    val updatedAt: LocalDateTime?,
    val evolvedBy: String? = null,

    val assets: List<ContractAssetRecord> = emptyList(),
    val services: List<EntitlementRecord>? = emptyList(),

    val autoUpdated: Boolean = false,
    val assetUpdated: Boolean = false,
    val serviceUpdated: Boolean = false,
    val statusUpdated: Boolean = false

)