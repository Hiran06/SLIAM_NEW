package com.r3.ncr.api.service

import com.r3.manawan.api.model.enum.FileType
import com.r3.ncr.api.controller.AssetController
import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.exception.InvalidUploadTypeException
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.service.import.*
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import java.security.Principal


interface ImportExportService {

    fun performImport(userId: String, uploadType: FileType, importFile: MultipartFile): ImportExecutionResponse

}

@Service
class ImportExportServiceImpl(private val customerBulkImporter: CustomerBulkImporter,
                              private val contractBulkImporter: ContractBulkImporter,
                              private val assetBulkImporter: AssetBulkImporter,
                              private val siteBulkImporter: SiteBulkImporter,
                              private val serviceBulkImporter: ServiceBulkImporter) : ImportExportService {

    private val logger: Logger = LoggerFactory.getLogger(ImportExportService::class.java)

    override fun performImport(userId: String, uploadType: FileType, importFile: MultipartFile): ImportExecutionResponse {

        return when (uploadType) {
            FileType.customer -> {
                customerBulkImporter.processImportFile(userId, importFile.inputStream)
            }

            FileType.asset -> {
                assetBulkImporter.processImportFile(userId, importFile.inputStream)
            }

            FileType.service -> {
                serviceBulkImporter.processImportFile(userId, importFile.inputStream)
            }

            FileType.contract -> {
                contractBulkImporter.processImportFile(userId, importFile.inputStream)
            }

            FileType.site -> {
                siteBulkImporter.processImportFile(userId, importFile.inputStream)
            }

            else -> {
                throw InvalidUploadTypeException("Upload type : $uploadType doesn't valid.")
            }
        }
    }

}