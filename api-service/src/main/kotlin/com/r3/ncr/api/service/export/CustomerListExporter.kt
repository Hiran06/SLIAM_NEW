package com.r3.ncr.api.service.export

import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.utils.CsvUtils
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.transaction.annotation.Transactional
import java.io.File
import java.time.LocalDateTime

abstract class CustomerListExporter: BaseBulkExporter() {
    protected val customerListHeaderArray = arrayOf(
        "MCN",
        "Account Name",
    )
}

open class CustomerListExporterImpl(
    private val customerRepository: CustomerRepository
): CustomerListExporter() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Transactional
    override fun processExportFile(baseFileLocation: String, fileIdentifier: String, mcns: List<String>, startTs: Long, fileType: FileType): File {
        logger.info("Processing Customer List")
        val startTimeStamp = System.currentTimeMillis()
        val customerListFile = File(baseFileLocation, "Customer-List-$fileIdentifier.csv")
        customerListFile.createNewFile()

        var recordCounter = 0
        customerListFile.bufferedWriter().use { outBufferedWriter ->
            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                csvPrinter.printRecord((1..customerListHeaderArray.size).toList())
                csvPrinter.printRecord("Customer List", "Date", LocalDateTime.now())
                csvPrinter.printRecord(*customerListHeaderArray)

                val customers = customerRepository.findByCustomerNbrs(mcns)
                val customerMap = customers.associateBy { it.customerNbr }

                mcns.forEach {
                        customerNbr ->
                    val customerName =
                        customerMap[customerNbr]?.customerName
                            ?: "Unknown Customer Number"
                    csvPrinter.printRecord(
                        CsvUtils.escapeAndSanitizeCsvField(customerNbr),
                        CsvUtils.escapeAndSanitizeCsvField(customerName)
                    )
                    recordCounter++
                    if (recordCounter % 50 == 0) {
                        csvPrinter.flush()
                    }
                }
                csvPrinter.flush()
            }
        }
        logger.info("Customer List file processing stats[Total time(ms), recordCounter]: [" + (System.currentTimeMillis() - startTimeStamp)+", $recordCounter]")
        return customerListFile
    }

}