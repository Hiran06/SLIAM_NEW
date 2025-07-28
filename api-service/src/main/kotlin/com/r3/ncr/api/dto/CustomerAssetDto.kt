package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonInclude.Include
import com.r3.ncr.api.model.Asset
import net.corda.core.serialization.CordaSerializable
import java.time.format.DateTimeFormatter

@JsonInclude(Include.NON_NULL)
data class CustomerAssetDto(
    val assetId: String? = null,
    val addressLine1: String? = null,
    val addressLine2: String? = null,
    val city: String? = null,
    val state: String? = null,
    val siteName: String? = null,
    val ncrSiteId: String? = null,
    val serialNbr: String? = null,
    val productId: String? = null,
    val installedTs: String? = null,
    val serviceTag: String? = null,
    val customerNbr: String? = null,
    val serviceTagUpdateStatus: ServiceTagUpdateStatus? = null,
    val entitlement: Boolean = false
)

fun Asset.toCustomerAssetDto() = CustomerAssetDto(
    assetId = id ?: "",
    addressLine1 = site?.addressLine1 ?: "",
    addressLine2 = site?.addressLine2 ?: "",
    city = site?.city ?: "",
    state = site?.state ?: "",
    siteName = site?.name ?: "",
    ncrSiteId = site?.ncrSiteId ?: "",
    serialNbr = serialNbr ?: "",
    productId = productId ?: "",
    installedTs = if(installedTs != null) installedTs.format(DateTimeFormatter.ofPattern("MM/dd/yyyy")) else "",
    serviceTag = serviceTag ?: "",
    customerNbr = customer?.customerNbr ?: "",
    entitlement = if (entitlements.isNotEmpty()) true else false
)


@CordaSerializable
enum class ServiceTagUpdateStatus {
    PendingSync,
    RecentlyUpdated,
    Overwritten,
    Completed
}

