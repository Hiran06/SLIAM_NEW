package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.SiteStatus
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.SiteRepository
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.springframework.stereotype.Component
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.time.Duration
import java.time.LocalDateTime
import java.util.*

@Component
class SiteBulkImporter(private val siteRepository: SiteRepository, private val customerRepository: CustomerRepository) : BaseBulkImporter() {
    override fun processImportFile(modifiedBy: String, importFile: File): ImportExecutionResponse {
        val inputStream = FileInputStream(importFile)
        val bufferedReader = inputStream.bufferedReader()
        skipLines(bufferedReader, 5) //To Skip Headers

        val csvParser = CSVParser(bufferedReader, CSVFormat.DEFAULT)
        var successCount: Int = 0
        var failedCount: Int = 0
        val startTimeStamp = LocalDateTime.now()
        for (csvRecord in csvParser) {
            try {
                val ncrSiteId = csvRecord.get(0)
                val customerNbr = csvRecord.get(1)
                val siteName = csvRecord.get(2)
                val originalCorp = csvRecord.get(3)
                val branchNo = csvRecord.get(4)
                val siteStatus = csvRecord.get(5)
                val sitePulse = csvRecord.get(6)
                val siteDuns = csvRecord.get(7)
                val addressLine1 = csvRecord.get(8)
                val addressLine2 = csvRecord.get(9)
                val city = csvRecord.get(10)
                val state = csvRecord.get(11)
                val province = csvRecord.get(12)
                val postalCode = csvRecord.get(13)
                val county = csvRecord.get(14)
                val country = csvRecord.get(15)
                val geoTag = csvRecord.get(16)
                val serviceLocationCode = csvRecord.get(17)
                val siteUsage = csvRecord.get(18)
                val channelOrgCode = csvRecord.get(19)
                val sitePrefLang = csvRecord.get(20)

                val optionalSite = siteRepository.findByNcrSiteId(ncrSiteId)

                val optionalCustomer = customerRepository.findByCustomerNbr(customerNbr)
                //if(optionalCustomer.isPresent) throw CustomerNotFoundException("No Such Customer Exist: $customerNbr") //TODO:: To clarify mandatory of Customer for Site

                if (optionalSite.isPresent) {
                    val site = optionalSite.get()
                    siteRepository.save(
                        site.copy(
                            ncrSiteId = ncrSiteId,
                            customer = optionalCustomer.get(),
                            name = siteName,
                            originalCorp = originalCorp,
                            branchNo = branchNo,
                            siteStatus = SiteStatus.valueOf(siteStatus),
                            sitePulse = sitePulse,
                            siteDuns = siteDuns,
                            addressLine1 = addressLine1,
                            addressLine2 = addressLine2,
                            city = city,
                            state = state,
                            province = province,
                            postalCode = postalCode,
                            country = country,
                            county = county,
                            geotag = geoTag,
                            serviceLocationCode = serviceLocationCode,
                            siteUsage = siteUsage,
                            channelOrgCode = channelOrgCode,
                            sitePrefLang = sitePrefLang,

                            updatedBy = modifiedBy,
                            updatedAt = LocalDateTime.now()
                        )
                    )
                    successCount++
                } else {
                    val uuid = UUID.randomUUID().toString()
                    val site = Site(
                        id = uuid,
                        ncrSiteId = ncrSiteId,
                        customer = optionalCustomer.get(),
                        name = siteName,
                        originalCorp = originalCorp,
                        branchNo = branchNo,
                        siteStatus = SiteStatus.valueOf(siteStatus),
                        sitePulse = sitePulse,
                        siteDuns = siteDuns,
                        addressLine1 = addressLine1,
                        addressLine2 = addressLine2,
                        city = city,
                        state = state,
                        province = province,
                        postalCode = postalCode,
                        country = country,
                        county = county,
                        geotag = geoTag,
                        serviceLocationCode = serviceLocationCode,
                        siteUsage = siteUsage,
                        channelOrgCode = channelOrgCode,
                        sitePrefLang = sitePrefLang,

                        createdBy = modifiedBy,
                        updatedBy = modifiedBy,
                        createdAt = LocalDateTime.now(),
                        updatedAt = LocalDateTime.now()
                    )
                    siteRepository.save(site)
                    successCount++
                }
            } catch (e: Exception) {
                failedCount++
            }
        }

        return ImportExecutionResponse(
            successCount,
            failedCount,
            startTimeStamp,
            Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
            ""
        )
    }

}