package com.r3.ncr.api.service.export

import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.repository.AssetServicesRawRepository
import com.r3.ncr.api.utils.CsvUtils
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.transaction.annotation.Transactional
import java.io.File
import java.time.LocalDateTime

abstract class SkippedAssetsExporter: BaseBulkExporter() {
    protected val skippedAssetsHeaderArray = arrayOf(
        "Item Instance Number",
        "Serial Number",
        "Product ID",
        "Customer Number",
        "Customer Site Number",
        "Duplicate Service",
        "Contract Number",
        "Contract Modifier",
        "Subline Number",
        "Count"
    )
}

open class SkippedAssetsExporterImpl(
    private val assetServicesRawRepository: AssetServicesRawRepository,
): SkippedAssetsExporter() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Transactional
    override fun processExportFile(baseFileLocation: String, fileIdentifier: String, mcns: List<String>, startTs: Long, fileType: FileType): File {
        logger.info("Processing Duplicate-Asset-Active-Services")
        val startTimeStamp = System.currentTimeMillis()
        val skippedAssetsFile = File(baseFileLocation, "Duplicate-Asset-Active-Services-$fileIdentifier.csv")
        skippedAssetsFile.createNewFile();

        var recordCounter = 0
        skippedAssetsFile.bufferedWriter().use { outBufferedWriter ->
            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                csvPrinter.printRecord((1..skippedAssetsHeaderArray.size).toList())
                csvPrinter.printRecord("Skipped Assets", "Date", LocalDateTime.now())
                csvPrinter.printRecord(*skippedAssetsHeaderArray)

                val skippedAssets = assetServicesRawRepository.findSkippedAssets()
                skippedAssets.forEach {
                    recordCounter++
                    csvPrinter.printRecord(
                        CsvUtils.escapeAndSanitizeCsvField(it.get("item_instance") as String?),
                        CsvUtils.escapeAndSanitizeCsvField(it.get("serial_nbr") as String?),
                        CsvUtils.escapeAndSanitizeCsvField(it.get("product_id") as String?),
                        CsvUtils.escapeAndSanitizeCsvField(it.get("customer_nbr") as String?),
                        CsvUtils.escapeAndSanitizeCsvField(it.get("ncr_site_id") as String?),
                        CsvUtils.escapeAndSanitizeCsvField(it.get("service_nbr") as String?),
                        CsvUtils.escapeAndSanitizeCsvField(it.get("contract_nbr") as String?),
                        CsvUtils.escapeAndSanitizeCsvField(it.get("contract_modifier") as String?),
                        CsvUtils.escapeAndSanitizeCsvField(it.get("subline_nbr") as String?),
                        it.get("count"),
                    )
                    if (recordCounter % 50 == 0) {
                        csvPrinter.flush()
                    }
                }
                csvPrinter.flush()
            }
        }
        logger.info("Skipped Assets file processing stats[Total time(ms), recordCounter]: [" + (System.currentTimeMillis() - startTimeStamp)+", $recordCounter]")
        return skippedAssetsFile
    }
}