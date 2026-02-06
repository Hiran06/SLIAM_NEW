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
        if (assetIds.isEmpty()) return
        val distinctIds = assetIds.distinct()
        logger.info("input assetId size ${assetIds.size}, Distinct assetId size ${distinctIds.size}")
        if (distinctIds.size > sqlSafeBatchSize) {
            logger.warn(
                "Large asset scan update detected: {} IDs. Splitting into batches of {}.",
                distinctIds.size,
                sqlSafeBatchSize
            )
        }
        distinctIds
            .chunked(sqlSafeBatchSize)
            .forEach { batch ->
                assetRepository.markScanProcessRequire(batch)
            }
    }
}