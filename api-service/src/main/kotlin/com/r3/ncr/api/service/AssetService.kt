package com.r3.ncr.api.service

import IssueAssetFlow
import com.r3.ncr.api.dto.filter.AssetRequestFilter
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.messaging.FlowHandle
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import java.util.*


interface AssetService {

    fun createAsset(asset: Asset): String
    fun getAssetById(assetId: String): Asset
    fun listActiveAsset(assetRequestFilter: AssetRequestFilter, pageable: Pageable): Page<Asset>
    fun listAssetByCustomerId(customerId: String, pageable: Pageable): Page<Asset>
    fun deleteAsset(assetId: String)
    fun updateAsset(assetId: String, asset: Asset): Asset
    fun getAssetByContractId(contractId: String): List<Asset>
}

@Service
class AssetServiceImpl(
    private val assetRepository: AssetRepository,
    private val contractRepository: ContractRepository,
    val cordaConProxy: CordaRPCConnection
) : AssetService {

    override fun createAsset(asset: Asset): String {
        if (assetRepository.findBySerialNbr(asset.serialNbr).isPresent)
            throw DataIntegrityViolationException("Asset either deleted or exists with serialNbr ${asset.serialNbr}")

        val uuid = UUID.randomUUID().toString()

        /*val flow: FlowHandle<UUID> = cordaConProxy.proxy.startFlowDynamic(IssueAssetFlow::class.java, null)
        // Wait for the flow to complete
        val uuid = flow.returnValue.get()*/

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

    override fun listActiveAsset(assetRequestFilter: AssetRequestFilter, pageable: Pageable): Page<Asset> {
        return assetRepository.findAll(CriteriaSpecBuilderUtil.buildAssetSpecification(assetRequestFilter), pageable)
    }

    override fun listAssetByCustomerId(customerId: String, pageable: Pageable): Page<Asset> {
        return assetRepository.listActiveAssetByCustomerWithPagination(customerId, pageable)
    }

    override fun updateAsset(assetId: String, modifiedAsset: Asset): Asset {
        val asset = assetRepository.getOne(assetId)
        return assetRepository.save(
            asset.copy(
                assetType = modifiedAsset.assetType ?: asset.assetType,
                manufacturer = modifiedAsset.manufacturer?: asset.manufacturer,
                site = modifiedAsset.site?: asset.site,
                softwareKeyId = modifiedAsset.softwareKeyId?: asset.manufacturer,
                owner = modifiedAsset.owner?: asset.owner,
                status = modifiedAsset.status?: asset.status,
                isretired = modifiedAsset.isretired?: asset.isretired,
                atDestination = modifiedAsset.atDestination?: asset.atDestination,
                updatedBy = modifiedAsset.updatedBy,
                updatedAt = LocalDateTime.now(),
                contract = modifiedAsset.contract?: asset.contract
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