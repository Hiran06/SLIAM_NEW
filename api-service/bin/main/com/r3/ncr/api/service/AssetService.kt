package com.r3.ncr.api.service

import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.repository.AssetRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import java.util.*

interface AssetService {

    fun createAsset(asset: Asset): String
    fun getAssetById(assetId: String): Asset
    fun listActiveAsset(): List<Asset>
    fun deleteAsset(assetId: String)
    fun updateAsset(assetId: String, asset: Asset): Asset
    fun getAssetByContractId(contractId: String): List<Asset>
}

@Service
class AssetServiceImpl(private val assetRepository: AssetRepository) : AssetService {

    override fun createAsset(asset: Asset): String {
        if (assetRepository.findBySerialNbr(asset.serialNbr).isPresent)
            throw DataIntegrityViolationException("Asset already exists with assetNbr ${asset.serialNbr}")

        val uuid = UUID.randomUUID().toString()
        assetRepository.save(asset.copy(id = uuid))
        return uuid
    }

    override fun getAssetById(assetId: String): Asset = assetRepository.findById(assetId).get()

    override fun getAssetByContractId(contractId: String): List<Asset> = assetRepository.findByContract(contractId)

    override fun listActiveAsset(): List<Asset> {
        return assetRepository.listActiveAsset().toList()
    }

    override fun updateAsset(assetId: String, modifiedAsset: Asset): Asset {
        val asset = assetRepository.getOne(assetId)
        return assetRepository.save(asset.copy(
            assetType = modifiedAsset.assetType,
            manufacturer = modifiedAsset.manufacturer,
            geotag = modifiedAsset.geotag,
            softwareKeyId = modifiedAsset.softwareKeyId,
            owner = modifiedAsset.owner,
            status = modifiedAsset.status,
            addressLine1 = modifiedAsset.addressLine1,
            addressLine2 = modifiedAsset.addressLine2,
            city = modifiedAsset.city,
            state = modifiedAsset.state,
            province = modifiedAsset.province,
            postalCode = modifiedAsset.postalCode,
            country = modifiedAsset.country,
            isretired = modifiedAsset.isretired,
            updatedBy = modifiedAsset.updatedBy,
            updatedAt = LocalDateTime.now()
        ))
    }

    override fun deleteAsset(assetId: String) {
        assetRepository.findById(assetId).orElseThrow{
            error("Asset Id:$assetId  does not exist")
        }
        assetRepository.deleteAsset(assetId)
    }

}