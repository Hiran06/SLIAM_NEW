package com.r3.ncr.api.service.support

import com.r3.ncr.api.repository.AssetRepository
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional


interface AssetScanProcessingService {
    fun markAssetsForScanProcessing(assetIds: Collection<String>)
}

@Service
open class AssetScanProcessingServiceImpl(
    private val assetRepository: AssetRepository,
    @Value("\${sql-safe-batch-size}") private val sqlSafeBatchSize: Int
) : AssetScanProcessingService {

    companion object {
        /**
         * PostgreSQL bind parameter limit is 65,535.
         * We stay safely below that to avoid edge cases.
         */
        val logger: Logger = LoggerFactory.getLogger(AssetScanProcessingServiceImpl::class.java)
    }

    /**
     * Marks assets as requiring scan processing.
     *
     * This method safely chunks large ID lists to prevent
     * PostgreSQL "too many parameters" errors.
     */
    @Transactional
    override fun markAssetsForScanProcessing(assetIds: Collection<String>) {
        val distinctIds = assetIds.filter { it.isNotBlank() }.distinct()
        if (distinctIds.isEmpty()) return

        logger.info("input assetId size ${assetIds.size}, Distinct assetId size ${distinctIds.size}")

        val eligibleIds = distinctIds
            .chunked(sqlSafeBatchSize)
            .flatMap { chunk -> assetRepository.findAssetIdsWithActiveServices(chunk) }
            .toSet()
        if (eligibleIds.isEmpty()) {
            logger.info("Skipping scan processing for {} assets because they have no active services.", distinctIds.size)
            return
        }

        if (eligibleIds.size > sqlSafeBatchSize) {
            logger.warn(
                "Large asset scan update detected: {} IDs. Splitting into batches of {}.",
                eligibleIds.size,
                sqlSafeBatchSize
            )
        }

        eligibleIds
            .chunked(sqlSafeBatchSize)
            .forEach { batch ->
                assetRepository.findIdAndItemInstanceByIds(batch).forEach { entry ->
                    assetRepository.markScanProcessRequire(entry[0] as String, entry[1] as String)
                }
            }
    }
}