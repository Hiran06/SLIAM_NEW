package com.r3.ncr.api.model.enum

enum class MandatoryAssetAttribute(val entityProperty: String) {

    AssetClass("assetClass"),
    ItemInstance("itemInstance"),
    ProductId("productId"),
    SerialNbr("serialNbr"),
    AssetDescription("assetDescription"),
    Customer("customer"),
    Site("site"),
    LatestActiveContract("latestActiveContract")
}