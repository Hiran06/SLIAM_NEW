package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonInclude.Include
import com.r3.ncr.api.model.SiteNameUpdates
import com.r3.ncr.api.utils.CSVColumn
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@JsonInclude(Include.NON_NULL)
data class SiteNameUpdateResponseDto(
    val id: String,
    val customerNbr: String? = null,
    val customerName: String? = null,
    val siteId: String? = null,
    val addressLine1: String? = null,
    val addressLine2: String? = null,
    val city: String? = null,
    val state: String? = null,
    val oldSiteName: String? = null,
    val newSiteName: String? = null,
    val updateRequestTimestamp: String? = null,
    val updateRequestedBy: String? = null,
    val updateCompleteTimestamp: String? = null,
    val status: SiteNameUpdates.SiteNameUpdateStatus,
    val recentlyUpdated: Boolean = false,
    val note: String? = null
)

fun SiteNameUpdates.toSiteNameUpdatesDto() = SiteNameUpdateResponseDto(
    id = id,
    customerNbr = asset?.customer?.customerNbr ?: "",
    customerName = asset?.customer?.customerName ?: "",
    siteId = site?.ncrSiteId ?: "",
    addressLine1 = site?.addressLine1 ?: "",
    addressLine2 = site?.addressLine2 ?: "",
    city = site?.city ?: "",
    state = site?.state ?: "",
    oldSiteName = oldSiteName,
    newSiteName = newSiteName,
    updateRequestTimestamp = updateRequestTimestamp.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
    updateRequestedBy = updateRequestedBy,
    updateCompleteTimestamp = updateCompleteTimestamp?.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) ?: "",
    status = status,
    recentlyUpdated = if(updateRequestTimestamp.isAfter(LocalDateTime.now().minusDays(14)) || updateCompleteTimestamp?.isAfter(LocalDateTime.now().minusDays(14)) == true) true else false,
    note = note ?: ""
)

val siteNameUpdateCSVColumns = listOf(
    CSVColumn<SiteNameUpdateResponseDto>("Customer No.") { "${it?.customerNbr}" },
    CSVColumn("Customer Name") { "${it?.customerName}" },
    CSVColumn("Address,City,State") { "${it?.addressLine1} ${it?.addressLine2},${it?.city},${it?.state}" },
    CSVColumn("Site ID") { "${it?.siteId}" },
    CSVColumn("Current Site Name") { "${it?.oldSiteName}" },
    CSVColumn("Requested Site Name") { "${it?.newSiteName}" },
    CSVColumn("Requested Date") { "${it?.updateRequestTimestamp}" },
    CSVColumn("Requester") { "${it?.updateRequestedBy}" },
    CSVColumn("Completed Date") { "${it?.updateCompleteTimestamp}" },
    CSVColumn("Status") { "${it?.status}" },
    CSVColumn("Note") { "${it?.note}" },
)