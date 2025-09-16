package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonInclude.Include
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.ServiceTagUpdates
import com.r3.ncr.api.model.SiteNameUpdates
import com.r3.ncr.api.utils.CSVColumn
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
    val serviceTagUpdateStatus: ServiceTagUpdates.ServiceTagUpdateStatus? = null,
    val entitlement: Boolean = false
)

fun Asset.toCustomerAssetDto(serviceTagUpdates: List<ServiceTagUpdates>, siteNameUpdates: List<SiteNameUpdates>) = CustomerAssetDto(
    assetId = id ?: "",
    addressLine1 = site?.addressLine1 ?: "",
    addressLine2 = site?.addressLine2 ?: "",
    city = site?.city ?: "",
    state = site?.state ?: "",
    siteName = siteNameUpdates.firstOrNull{it.site?.ncrSiteId == site?.ncrSiteId}?.newSiteName ?: site?.name ?: "",
    ncrSiteId = site?.ncrSiteId ?: "",
    serialNbr = serialNbr ?: "",
    productId = productId ?: "",
    installedTs = if(installedTs != null) installedTs.format(DateTimeFormatter.ofPattern("MM/dd/yyyy")) else "",
    serviceTag = serviceTagUpdates.firstOrNull{it.asset?.id == id}?.newServiceTag ?: serviceTag,
    customerNbr = customer?.customerNbr ?: "",
    entitlement = entitlements.isNotEmpty()
)

val customerAssetCSVColumns = listOf(
    CSVColumn<CustomerAssetDto>("Address Line1") { "${it.addressLine1}" },
    CSVColumn("Address Line2") { "${it.addressLine2}" },
    CSVColumn("City") { "${it.city}" },
    CSVColumn("State") { "${it.state}" },
    CSVColumn("Site Name") { "${it.siteName}" },
    CSVColumn("Site Number") { "${it.ncrSiteId}" },
    CSVColumn("Serial Number") { "${it.serialNbr}" },
    CSVColumn("Service Tag") { "${it.serviceTag}" },
    CSVColumn("Customer Number") { "${it.customerNbr}" },
    CSVColumn("PID/Model") { "${it.productId}" },
    CSVColumn("Install Date") { "${it.installedTs}" },
    CSVColumn("Entitlement (T/F)") { if(it.entitlement) "True" else "False" },
)
