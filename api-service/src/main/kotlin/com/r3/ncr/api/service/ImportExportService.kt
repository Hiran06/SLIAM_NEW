package com.r3.ncr.api.service

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.service.export.CompleteBulkExporter
import com.r3.ncr.api.service.export.UnknownSiteReportExporter
import com.r3.ncr.api.service.import.*
import com.r3.ncr.api.service.import.cfs.McnExtractBulkImporterV2
import com.r3.ncr.api.service.import.geotag.AssetGeotagScanBulkImporterV2
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.api.service.support.DataResetService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.io.File

interface ImportExportService {

    fun performImport(
        userId: String,
        uploadType: FileType,
        importFile: File,
        summaryFile: File,
        fileId: String,
        isFullUpload:Boolean = false
    ): ImportExecutionResponse?

    fun performExport(uploadType: FileType, baseFileLocation: String, fileIdentifier: String, mcns: List<String>, startTs: Long): File
}

@Service
class ImportExportServiceImpl(
    private val cachingService: CachingService,
    private val customerSiteDataBulkImporter: CustomerSiteDataBulkImporter,
    private val assetInstallBaseExtractBulkImporter: AssetInstallBaseExtractBulkImporter,
    private val mcnExtractBulkImporter: McnExtractBulkImporterV2,
    private val assetGeotagScanBulkImporter: AssetGeotagScanBulkImporterV2,
    private val assetClassServiceMapBulkImporter: AssetClassServiceMapBulkImporter,
    private val serviceCoverageBulkImporter: ServiceCoverageBulkImporter,
    private val serviceTypeBulkImporter: ServiceTypeBulkImporter,
    private val pidMasterBulkImporter: PIDMasterBulkImporter,
    private val completeBulkExporter: CompleteBulkExporter,
    private val unknownSiteReportExporter: UnknownSiteReportExporter,
    private val dataResetService: DataResetService
) : ImportExportService {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    override fun performImport(
        userId: String,
        uploadType: FileType,
        importFile: File,
        summaryFile: File,
        fileId: String,
        isFullUpload:Boolean
    ): ImportExecutionResponse? {
        val importer = uploadType.getImporter()
        try {
            dataResetService.setActiveImporter(importer)
            importer.startProcessing()
            return importer.processImportFile(userId, importFile, summaryFile, fileId, isFullUpload)
        }finally {
            importer.stopProcessing()
        }
    }

    override fun performExport(
        uploadType: FileType,
        baseFileLocation: String,
        fileIdentifier: String,
        mcns: List<String>,
        startTs: Long
    ): File {
        return try {
            when (uploadType) {
                FileType.complete_extract -> {
                    completeBulkExporter.processExportFile(baseFileLocation, fileIdentifier, mcns, startTs, uploadType)
                }

                FileType.non_mac_complete_extract -> {
                    completeBulkExporter.processExportFile(baseFileLocation, fileIdentifier, mcns, startTs, uploadType)
                }

                FileType.new_scan_site_report -> {
                    unknownSiteReportExporter.processExportFile(baseFileLocation, fileIdentifier, emptyList(), startTs, uploadType)
                }

                else -> {
                    logger.info("Unknown file type")
                    throw IllegalStateException("Unknown file type")
                }
            }
        } finally {
            cachingService.purgeCacheScope(purgeAssets = true)
        }
    }

    private fun FileType.getImporter(): BaseBulkImporter {
        return when (this) {
            FileType.customer_site -> customerSiteDataBulkImporter
            FileType.asset_ib_extract -> assetInstallBaseExtractBulkImporter
            FileType.service_contract -> mcnExtractBulkImporter
            FileType.asset_geotag_scan -> assetGeotagScanBulkImporter
            FileType.AssetClassServiceMap -> assetClassServiceMapBulkImporter
            FileType.ServiceCoverage -> serviceCoverageBulkImporter
            FileType.ServiceType -> serviceTypeBulkImporter
            FileType.PIDMaster -> pidMasterBulkImporter
            else -> throw IllegalStateException("Unknown file type")
        }
    }
}

