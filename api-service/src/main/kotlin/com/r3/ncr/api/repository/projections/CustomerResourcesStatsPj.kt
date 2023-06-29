package com.r3.ncr.api.repository.projections

interface CustomerResourcesStatsPj {
    val customerId: String
    val siteCount: Int
    val assetCount: Int
    val contractCount: Int
    val autoMovedAssetCount: Int
    val actionRequiredAssetCount: Int
    val serviceMismatchAssetCount: Int
    val autoUpdatedAssetCount: Int
    val requireContractAssetCount: Int
}