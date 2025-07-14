package com.r3.ncr.api.service.export

import com.r3.ncr.api.repository.AssetServicesRawRepository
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
        "Count"
    )
}

open class SkippedAssetsExporterImpl(
    private val assetServicesRawRepository: AssetServicesRawRepository,
): SkippedAssetsExporter() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Transactional
    override fun processExportFile(baseFileLocation: String, fileIdentifier: String): File {
        logger.info("Processing Skipped Assets")
        val startTimeStamp = System.currentTimeMillis()
        val skippedAssetsFile = File(baseFileLocation, "Skipped-Assets-$fileIdentifier.csv")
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
                        it.get("item_instance"),
                        it.get("serial_nbr"),
                        it.get("product_id"),
                        it.get("customer_nbr"),
                        it.get("ncr_site_id"),
                        it.get("service_nbr"),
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