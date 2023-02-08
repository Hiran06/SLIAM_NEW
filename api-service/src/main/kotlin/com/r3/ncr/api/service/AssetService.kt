package com.r3.ncr.api.service

import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.CustomerRepository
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

        val id = UUID.randomUUID().toString()
        assetRepository.save(asset.copy(id = id))
        return id
    }

    override fun getAssetById(assetId: String): Asset = assetRepository.findById(assetId).get()

    override fun getAssetByContractId(contractId: String): List<Asset> = assetRepository.findByContractId(contractId)

    override fun listActiveAsset(): List<Asset> {
        return assetRepository.listActiveAsset().toList()
    }

    override fun updateAsset(assetId: String, modifiedAsset: Asset): Asset {
        val asset = assetRepository.getOne(assetId)
        asset.copy(
            assetType = modifiedAsset.assetType,
            manufacturer = modifiedAsset.manufacturer,
            geotag = modifiedAsset.geotag,
            softwareKeyId = modifiedAsset.softwareKeyId,
            owner = modifiedAsset.owner,
            status = modifiedAsset.status,
            isRetired = modifiedAsset.isRetired,
            updatedBy = modifiedAsset.updatedBy,
            updatedAt = LocalDateTime.now()
        )
        return assetRepository.save(asset)
    }

    override fun deleteAsset(assetId: String) {
        assetRepository.deleteAsset(assetId)
    }

}