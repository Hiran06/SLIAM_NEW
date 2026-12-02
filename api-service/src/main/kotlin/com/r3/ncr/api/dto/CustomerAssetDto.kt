package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonInclude.Include
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.ServiceTagUpdates
import com.r3.ncr.api.model.SiteNameUpdates
import com.r3.ncr.api.utils.CSVColumn
import com.r3.ncr.cordapp.flows.toBooleanVal
import jakarta.persistence.Tuple
import java.sql.Timestamp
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
    val entitlement: String? = null,
    // true when the asset has >= 1 open manual update request; null (omitted) otherwise
    val pendingCustomerRequestedUpdate: Boolean? = null
) {
    companion object {
        fun mapCustomerAssetRowToDto(tuple: Tuple, serviceTagUpdates: List<ServiceTagUpdates>, siteNameUpdates: List<SiteNameUpdates>): CustomerAssetDto {
            val assetId = tuple.get("id", String::class.java) ?: ""
            val ncrSiteId = tuple.get("ncr_site_id", String::class.java) ?: ""
            val existingSiteName = tuple.get("name", String::class.java) ?: ""
            val existingServiceTag = tuple.get("service_tag", String::class.java) ?: ""
            val installedTs = tuple.get("installed_ts", Timestamp::class.java)
            return CustomerAssetDto(
                assetId = assetId,
                addressLine1 = tuple.get("address_line1", String::class.java) ?: "",
                addressLine2 = tuple.get("address_line2", String::class.java) ?: "",
                city = tuple.get("city", String::class.java) ?: "",
                state = tuple.get("state", String::class.java) ?: "",
                siteName = siteNameUpdates.firstOrNull{it.site?.ncrSiteId == ncrSiteId}?.newSiteName ?: existingSiteName,
                ncrSiteId = ncrSiteId,
                serialNbr = tuple.get("serial_nbr", String::class.java) ?: "",
                productId = tuple.get("product_id", String::class.java) ?: "",
                installedTs = if(installedTs != null) installedTs.toLocalDateTime().format(DateTimeFormatter.ofPattern("MM/dd/yyyy")) else "",
                serviceTag = serviceTagUpdates.firstOrNull{it.asset?.id == assetId}?.newServiceTag ?: existingServiceTag,
                customerNbr = tuple.get("customer_nbr", String::class.java) ?: "",
                entitlement = tuple.get("entitlement_status", String::class.java) ?: "",
                pendingCustomerRequestedUpdate = readPendingCustomerRequestedUpdate(tuple)
            )
        }

        /**
         * Reads the derived pending flag. Returns true only when an open request exists,
         * otherwise null so the field is omitted (blank). Tolerates the alias being absent
         * (e.g. StubAssetService SQL does not select it) instead of failing the whole row.
         */
        private fun readPendingCustomerRequestedUpdate(tuple: Tuple): Boolean? {
            return try {
                if (tuple.get("pending_customer_requested_update") as? Boolean == true) true else null
            } catch (e: IllegalArgumentException) {
                null
            }
        }
    }
}

val customerAssetCSVColumns = listOf(
    CSVColumn<CustomerAssetDto>("Address Line1") { "${it?.addressLine1}" },
    CSVColumn("Address Line2") { "${it?.addressLine2}" },
    CSVColumn("City") { "${it?.city}" },
    CSVColumn("State") { "${it?.state}" },
    CSVColumn("Site Name") { "${it?.siteName}" },
    CSVColumn("Site Number") { "${it?.ncrSiteId}" },
    CSVColumn("Serial Number") { "${it?.serialNbr}" },
    CSVColumn("Service Tag") { "${it?.serviceTag}" },
    CSVColumn("Customer Number") { "${it?.customerNbr}" },
    CSVColumn("PID/Model") { "${it?.productId}" },
    CSVColumn("Install Date") { "${it?.installedTs}" },
    CSVColumn("Service Contracts") { "${it?.entitlement}" },
    CSVColumn("Pending Customer Requested Update") { if (it?.pendingCustomerRequestedUpdate == true) "True" else "" },
)
