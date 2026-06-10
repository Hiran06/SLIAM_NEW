package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.config.SYSTEM_USER
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.AssetServicesRaw
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.model.SuggestedEntitlement
import com.r3.ncr.api.model.enum.RecommendedEntitlementAction
import com.r3.ncr.api.model.enum.ServiceStatus
import com.r3.ncr.cordapp.states.ServiceCategory
import com.r3.ncr.cordapp.states.contract.ContractCategory
import com.r3.ncr.cordapp.states.service.ServiceData
import com.r3.ncr.cordapp.states.service.SuggestedAction
import com.r3.ncr.cordapp.states.service.ServiceStatus as CordaServiceStatus
import java.time.LocalDateTime

@JsonInclude(JsonInclude.Include.NON_NULL)
data class EntitlementDto(

    val id: String? = null,
    val subLineNbr: String? = null,
    val serviceNbr: String? = null,
    val serviceCategory: ServiceCategory? = null,
    val category: String? = null,
    val serviceStatus: ServiceStatus? = null,
    val autoUpdate: Boolean = false,
    val added: Boolean = false,
    val removed: Boolean = false,
    val serviceDesc: String? = null,
    val createdBy: String?  = null,
    val updatedBy: String?  = null,
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null,
    val active: Boolean = true,
    val assetId: String? = null,
    val contractId: String? = null,
    val contractIdentifier: String? = null,
    val recommendedAction: String? = null

)

fun EntitlementDto.toModel(createdBy: String, assetId: String? = null, contractId: String? = null) = Entitlement(
    id = id,
    subLineNbr = subLineNbr,
    serviceNbr = serviceNbr,
    serviceCategory = serviceCategory,
    serviceStatus = serviceStatus,
    serviceDesc = serviceCategory?.description,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = active,
    isdeleted = false,
    //assetId = assetId,
    //contractId = contractId
)

fun Entitlement.toEntitlementDto(): EntitlementDto = EntitlementDto (
    id = id,
    serviceNbr = serviceNbr!!,
    serviceCategory = serviceCategory,
    serviceStatus = serviceStatus,
    serviceDesc = serviceDesc,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt,
    updatedAt = updatedAt,
    active = isactive,
    //assetId = assetId,
    //contractId = contractId
)

fun AssetServicesRaw.toEntitlementDto(serviceDesc: String? = null, category: String?=null): EntitlementDto = EntitlementDto (
    serviceNbr = serviceNbr!!,
    contractIdentifier = "$contractNbr-$contractModifier",
    serviceCategory = if(contractCategory == ContractCategory.WARRANTY) ServiceCategory.WARRANTY else ServiceCategory.SERVICE,
    serviceDesc = serviceDesc,
    category = category
)


//
/**
 * Extension function to convert Entitlement to SuggestedEntitlement
 * For CFS Entitlements suggested for Removal status still be 'Active' & for non CFS services suggested for Adding temp status='PROPOSED'
 * @param action
 * @return
 */
fun Entitlement.toSuggestedEntitlement(action: RecommendedEntitlementAction, nacFlag:Boolean, activeInView: Boolean = true) = SuggestedEntitlement(
    serviceNbr = this.serviceNbr,
    subLineNbr = this.subLineNbr,
    serviceCategory = this.serviceCategory,
    serviceStatus = if (action==RecommendedEntitlementAction.REMOVE) this.serviceStatus else ServiceStatus.PROPOSED,
    contractId = this.contractId?.id,
    assetId = this.assetId!!.id,
    createdBy = this.createdBy,
    updatedBy = this.updatedBy,
    autoUpdate = this.autoUpdate,
    recommendedAction = action,
    nacFlag=nacFlag,
    activeInView = activeInView
)

/**
 * Extension function to convert SuggestedEntitlement to Archived datas
 *
 * @param isActive
 * @param recent
 * @return
 */
fun SuggestedEntitlement.toArchivedSuggestedEntitlement(isActive: Boolean) = SuggestedEntitlement(
    serviceNbr=this.serviceNbr,
    updatedBy = SYSTEM_USER,
    isactive =isActive,
    recommendedAction = this.recommendedAction
)

fun Entitlement.toServiceData(isSuggested: Boolean = false, suggestedAction: SuggestedAction? = null): ServiceData {
    val contract = this.contractId
    val contractIdentifier = if (contract != null) {
        "${contract.contractNbr}-${contract.contractModifier}"
    } else ""

    val serviceStatus = try {
        CordaServiceStatus.valueOf(this.serviceStatus?.name ?: "OTHER")
    } catch (e: IllegalArgumentException) {
        CordaServiceStatus.OTHER
    }

    return ServiceData(
        contractIdentifier = contractIdentifier,
        serialNbr = this.assetId?.serialNbr?: "",
        serviceNbr = this.serviceNbr!!,
        subLineNbr = this.subLineNbr,
        serviceStartDate = this.startDate,
        serviceEndDate = this.endDate,
        terminationDate = this.terminationDate,
        unitPrice = this.unitPrice?:0f,
        serviceStatus = serviceStatus,
        siteId = this.siteId,
        coverage = this.coverage,
        isSuggested = isSuggested,
        suggestedAction = suggestedAction
    )
}