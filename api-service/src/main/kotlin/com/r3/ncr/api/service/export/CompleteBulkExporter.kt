package com.r3.ncr.api.service.export

import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.exception.UnsupportedExportFileTypeException
import com.r3.ncr.api.extensions.ZipManager
import com.r3.ncr.api.service.export.macadd.MacAddBulkExporter
import com.r3.ncr.api.service.export.macadd.MacAddBulkExporterV2
import com.r3.ncr.api.service.export.macterminate.MacTerminateBulkExporter
import com.r3.ncr.api.service.export.macterminate.MacTerminateBulkExporterV2
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.io.File


@Component
class CompleteBulkExporter(
    private val ibAddEditBulkExporter: IbAddEditBulkExporter,
    private val macAddBulkExporter: MacAddBulkExporterV2,
    private val macMoveBulkExporter: MacMoveBulkExporter,
    private val macTerminateBulkExporter: MacTerminateBulkExporterV2,
    private val skippedAssetsExporter: SkippedAssetsExporter,
    private val zipManager: ZipManager,
    private val cdmAddEditBulkExporter: CDMAddEditBulkExporter,
    private val customerListExporter: CustomerListExporter
) : BaseBulkExporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    override fun processExportFile(baseFileLocation: String, fileIdentifier: String, mcns: List<String>, startTs: Long, fileType: FileType): File {
        val exportZipFile = if(fileType == FileType.complete_extract) File(baseFileLocation, "MAC-Extract-$fileIdentifier.zip")
        else File(baseFileLocation, "Non-MAC-Extract-$fileIdentifier.zip")
        exportZipFile.createNewFile()

        val exportFiles = if(fileType == FileType.complete_extract){
            listOf(
                macAddBulkExporter,
                macMoveBulkExporter,
                macTerminateBulkExporter,
                customerListExporter
            ).map { exporter ->
                exporter.processExportFile(baseFileLocation, fileIdentifier, mcns, startTs, fileType)
            }
        }else if(fileType == FileType.non_mac_complete_extract){
            listOf(
                ibAddEditBulkExporter,
                skippedAssetsExporter,
                cdmAddEditBulkExporter
            ).map { exporter ->
                exporter.processExportFile(baseFileLocation, fileIdentifier, mcns, startTs, fileType)
            }
        }else{
            throw UnsupportedExportFileTypeException()
        }

        try {
            zipManager.zip(exportFiles, exportZipFile)
        } finally {
            exportFiles.forEach { it.delete() }
        }
        return exportZipFile
    }

}