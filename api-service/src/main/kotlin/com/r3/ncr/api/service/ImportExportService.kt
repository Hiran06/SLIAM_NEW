package com.r3.ncr.api.service

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.service.export.CompleteBulkExporter
import com.r3.ncr.api.service.export.UnknownSiteReportExporter
import com.r3.ncr.api.service.import.*
import com.r3.ncr.api.service.support.CachingService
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
    ): ImportExecutionResponse

    fun performExport(uploadType: FileType, baseFileLocation: String, fileIdentifier: String): File
}

@Service
class ImportExportServiceImpl(
    private val cachingService: CachingService,
    private val customerSiteDataBulkImporter: CustomerSiteDataBulkImporter,
    private val assetInstallBaseExtractBulkImporter: AssetInstallBaseExtractBulkImporter,
    private val mcnExtractBulkImporter: McnExtractBulkImporter,
    private val assetGeotagScanBulkImporter: AssetGeotagScanBulkImporter,
    private val assetClassServiceMapBulkImporter: AssetClassServiceMapBulkImporter,
    private val serviceCoverageBulkImporter: ServiceCoverageBulkImporter,
    private val serviceTypeBulkImporter: ServiceTypeBulkImporter,
    private val pidMasterBulkImporter: PIDMasterBulkImporter,
    private val completeBulkExporter: CompleteBulkExporter,
    private val unknownSiteReportExporter: UnknownSiteReportExporter
) : ImportExportService {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    override fun performImport(
        userId: String,
        uploadType: FileType,
        importFile: File,
        summaryFile: File,
        fileId: String,
        isFullUpload:Boolean
    ): ImportExecutionResponse {

        return when (uploadType) {
            FileType.customer_site -> {
                customerSiteDataBulkImporter.processImportFile(userId, importFile, summaryFile, fileId)
            }

            FileType.asset_ib_extract -> {
                assetInstallBaseExtractBulkImporter.processImportFile(userId, importFile, summaryFile, fileId)
            }

            FileType.service_contract -> {
                mcnExtractBulkImporter.processImportFile(userId, importFile, summaryFile, fileId)
            }

            FileType.asset_geotag_scan -> {
                assetGeotagScanBulkImporter.processImportFile(userId, importFile, summaryFile, fileId)
            }

            FileType.AssetClassServiceMap -> {
                assetClassServiceMapBulkImporter.processImportFile(userId, importFile, summaryFile, fileId,isFullUpload)
            }

            FileType.ServiceCoverage -> {
                serviceCoverageBulkImporter.processImportFile(userId, importFile, summaryFile, fileId)
            }

            FileType.ServiceType -> {
                serviceTypeBulkImporter.processImportFile(userId, importFile, summaryFile, fileId)
            }

            FileType.PIDMaster -> {
                pidMasterBulkImporter.processImportFile(userId, importFile, summaryFile, fileId)
            }

            else -> {
                logger.info("Unknown file type")
                throw IllegalStateException("Unknown file type")
            }
        }
    }

    override fun performExport(
        uploadType: FileType,
        baseFileLocation: String,
        fileIdentifier: String
    ): File {
        return try {
            when (uploadType) {
                FileType.complete_extract -> {
                    completeBulkExporter.processExportFile(baseFileLocation, fileIdentifier)
                }

                FileType.new_scan_site_report -> {
                    unknownSiteReportExporter.processExportFile(baseFileLocation, fileIdentifier)
                }

                else -> {
                    logger.info("Unknown file type")
                    throw IllegalStateException("Unknown file type")
                }
            }
        } finally {
            cachingService.purgeAllCache()
        }
    }

}
