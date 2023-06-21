package com.r3.ncr.api.service

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.service.import.*
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.io.File

interface ImportExportService {

    fun performImport(userId: String, uploadType: FileType, importFile: File, summaryFile: File, fileId: String): ImportExecutionResponse

}

@Service
class ImportExportServiceImpl(private val customerBulkImporter: CustomerBulkImporter,
                              private val contractBulkImporter: ContractBulkImporter,
                              private val assetBulkImporter: AssetBulkImporter,
                              private val siteBulkImporter: SiteBulkImporter,
                              private val customerSiteDataBulkImporter: CustomerSiteDataBulkImporter,
                              private val assetInstallBaseExtractBulkImporter: AssetInstallBaseExtractBulkImporter,
                              private val mcnExtractBulkImporter: McnExtractBulkImporter,
                              private val assetGeotagScanBulkImporter: AssetGeotagScanBulkImporter,
                              private val assetClassServiceMapBulkImporter: AssetClassServiceMapBulkImporter) : ImportExportService {

    private val logger: Logger = LoggerFactory.getLogger(ImportExportService::class.java)

    override fun performImport(userId: String, uploadType: FileType, importFile: File, summaryFile: File, fileId: String): ImportExecutionResponse {

        return when (uploadType) {
            FileType.customer -> {
                customerBulkImporter.processImportFile(userId, importFile, summaryFile, fileId)
            }

            FileType.site -> {
                siteBulkImporter.processImportFile(userId, importFile, summaryFile, fileId)
            }

            FileType.asset -> {
                assetBulkImporter.processImportFile(userId, importFile, summaryFile, fileId)
            }

            FileType.contract -> {
                contractBulkImporter.processImportFile(userId, importFile, summaryFile, fileId)
            }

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
                assetClassServiceMapBulkImporter.processImportFile(userId, importFile, summaryFile, fileId)
            }
        }
    }

}