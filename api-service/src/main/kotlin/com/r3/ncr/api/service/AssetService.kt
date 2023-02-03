package com.r3.ncr.api.service

import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.CustomerRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import java.time.LocalDateTime

interface AssetService {

    fun createAsset(asset: Asset): Asset
    fun getAssetById(assetId: String): Asset
    fun listActiveAsset(): List<Asset>
    fun deleteAsset(assetId: String)
    fun updateAsset(assetId: String, asset: Asset): Asset
}

@Service
class AssetServiceImpl(val assetRepository: AssetRepository) : AssetService {

    override fun createAsset(asset: Asset): Asset {
        if (assetRepository.findBySerialNbr(asset.serialNbr).isPresent)
            throw DataIntegrityViolationException("Asset already exists with assetNbr ${asset.serialNbr}")

        return assetRepository.save(asset)
    }

    override fun getAssetById(id: String): Asset = assetRepository.findById(id).get()

    override fun listActiveAsset(): List<Asset> {
        return assetRepository.listActiveAsset().toList()
    }

    override fun updateAsset(assetId: String, modifiedAsset: Asset): Asset {
        val user = assetRepository.getOne(assetId);
        user.copy(geotag = modifiedAsset.geotag,
            manufacturer = modifiedAsset.manufacturer,
            status = modifiedAsset.status,
            updatedBy = modifiedAsset.updatedBy,
            updatedAt = LocalDateTime.now()
        );
        return assetRepository.save(user)
    }

    override fun deleteAsset(assetId: String) {
        assetRepository.deleteAsset(assetId)
    }

}