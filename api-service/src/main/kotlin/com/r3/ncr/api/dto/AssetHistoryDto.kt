package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.client.dto.ScanInfo
import com.r3.ncr.cordapp.states.asset.AssetLocationVerificationStatus
import com.r3.ncr.cordapp.states.asset.AssetStatus
import com.r3.ncr.cordapp.states.asset.ContractUniqueId
import net.corda.core.identity.CordaX500Name
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.*

@JsonInclude(JsonInclude.Include.NON_NULL)
data class AssetHistoryDto (
    val historyStateId: String? = null,

    val assetId: String? = null,
    val status: AssetStatus,
    val customer: CustomerDto?,
    val site: SiteDto?,
    val serviceProviderId: String? = null,
    val softwareKeyId: String?,
    val actionOwner: String? = null,
    val updatedAt: LocalDateTime? = null,
    val evolvedBy: String? = null,
    val previousCustomerNbr: String? = null,
    val previousSite: SiteDto? = null,

    val retired: Boolean = false,
    val services: List<String> = emptyList(),
    val addedServices: List<String>? = emptyList(),
    val removedServices: List<String>? = emptyList(),
    val contracts: List<ContractUniqueId>? = emptyList(),
    val atDestination: Boolean = false,
    val autoUpdated: Boolean = false,
    val autoMoved: Boolean = false,
    val locationUpdated: Boolean = false,
    val contractUpdated: Boolean = false,
    val serviceUpdated: Boolean = false,
    val ownerUpdated: Boolean = false,
    val otherUpdated: Boolean = false,
    val locationVerificationStatus: AssetLocationVerificationStatus? = null,
    val lastScannedTimeStamp: LocalDate? = null,
    val scanLatitude: String? = null,
    val scanLongitude: String? = null,
    val scanInfo: List<ScanInfo>? = null
)