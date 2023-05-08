package com.r3.ncr.api.service

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.exception.InvalidUploadTypeException
import com.r3.ncr.api.service.import.*
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import java.io.File

interface ImportExportService {

    fun performImport(userId: String, uploadType: FileType, importFile: File, summaryFile: File, fileId: String): ImportExecutionResponse

}

@Service
class ImportExportServiceImpl(private val customerBulkImporter: CustomerBulkImporter,
                              private val contractBulkImporter: ContractBulkImporter,
                              private val assetBulkImporter: AssetBulkImporter,
                              private val siteBulkImporter: SiteBulkImporter) : ImportExportService {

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

            FileType.service_contract -> {
                contractBulkImporter.processImportFile(userId, importFile, summaryFile, fileId)
            }

            FileType.geotag -> {
                contractBulkImporter.processImportFile(userId, importFile, summaryFile, fileId)
            }

            else -> {
                throw InvalidUploadTypeException("Upload type : $uploadType doesn't valid.")
            }
        }
    }

}