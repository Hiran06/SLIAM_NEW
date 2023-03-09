package com.r3.ncr.api.service

import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import java.util.*


interface AssetService {

    fun createAsset(asset: Asset): String
    fun getAssetById(assetId: String): Asset
    fun listActiveAsset(pageable: Pageable): Page<Asset>
    fun listAssetByCustomerId(customerId: String, pageable: Pageable): Page<Asset>
    fun deleteAsset(assetId: String)
    fun updateAsset(assetId: String, asset: Asset): Asset
    fun getAssetByContractId(contractId: String): List<Asset>
}

@Service
class AssetServiceImpl(
    private val assetRepository: AssetRepository,
    private val contractRepository: ContractRepository
) : AssetService {

    override fun createAsset(asset: Asset): String {
        if (assetRepository.findBySerialNbr(asset.serialNbr).isPresent)
            throw DataIntegrityViolationException("Asset either deleted or exists with serialNbr ${asset.serialNbr}")

        val uuid = UUID.randomUUID().toString()
        if(asset.contract?.id != null){
            val customer = contractRepository.getCustomerByContractId(asset.contract.id)
            assetRepository.save(asset.copy(id = uuid, customer = customer))
        }else{
            assetRepository.save(asset.copy(id = uuid))
        }
        return uuid
    }

    override fun getAssetById(assetId: String): Asset = assetRepository.findById(assetId).get()

    override fun getAssetByContractId(contractId: String): List<Asset> = assetRepository.findByContractId(contractId)

    override fun listActiveAsset(pageable: Pageable): Page<Asset> {
        return assetRepository.listActiveAssetWithPagination(pageable)
    }

    override fun listAssetByCustomerId(customerId: String, pageable: Pageable): Page<Asset> {
        return assetRepository.listActiveAssetByCustomerWithPagination(customerId, pageable)
    }

    override fun updateAsset(assetId: String, modifiedAsset: Asset): Asset {
        val asset = assetRepository.getOne(assetId)
        return assetRepository.save(
            asset.copy(
                assetType = modifiedAsset.assetType,
                manufacturer = modifiedAsset.manufacturer,
                site = modifiedAsset.site,
                geotag = modifiedAsset.geotag,
                softwareKeyId = modifiedAsset.softwareKeyId,
                owner = modifiedAsset.owner,
                status = modifiedAsset.status,
                isretired = modifiedAsset.isretired,
                atDestination = modifiedAsset.atDestination,
                updatedBy = modifiedAsset.updatedBy,
                updatedAt = LocalDateTime.now(),
                contract = modifiedAsset.contract
            )
        )
    }

    override fun deleteAsset(assetId: String) {
        val optAsset = assetRepository.findById(assetId).orElseThrow {
            error("Asset Id:$assetId  does not exist")
        }
        assetRepository.deleteAsset(assetId)
    }

}