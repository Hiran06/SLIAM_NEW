package com.r3.ncr.api.service.export

import com.r3.ncr.api.extensions.ZipManager
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.io.File


@Component
class CompleteBulkExporter(
    private val ibAddEditBulkExporter: IbAddEditBulkExporter,
    private val macAddBulkExporter: MacAddBulkExporter,
    private val macMoveBulkExporter: MacMoveBulkExporter,
    private val macTerminateBulkExporter: MacTerminateBulkExporter,
    private val skippedAssetsExporter: SkippedAssetsExporter,
    private val zipManager: ZipManager
) : BaseBulkExporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    override fun processExportFile(baseFileLocation: String, fileIdentifier: String): File {
        val exportZipFile = File(baseFileLocation, "Complete-Extract-$fileIdentifier.zip")
        exportZipFile.createNewFile()
        val exportFiles = listOf(
            ibAddEditBulkExporter,
            macAddBulkExporter,
            macMoveBulkExporter,
            macTerminateBulkExporter,
            skippedAssetsExporter
        ).map { exporter ->
            exporter.processExportFile(baseFileLocation, fileIdentifier)
        }
        try {
            zipManager.zip(exportFiles, exportZipFile)
        } finally {
            exportFiles.forEach { it.delete() }
        }
        return exportZipFile
    }

}