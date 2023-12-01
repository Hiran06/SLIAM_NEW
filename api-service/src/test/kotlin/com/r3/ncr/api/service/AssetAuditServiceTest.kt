package com.r3.ncr.api.service

import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.SiteStatus
import com.r3.ncr.cordapp.states.asset.AssetStatus
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.mock.mockito.MockBean
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.*

class AssetAuditServiceTest : BaseService() {

    @Autowired
    private lateinit var assetAuditService: AssetAuditService

    @Test
    fun should_verify_valid_location() {
        //Given
        val customer = customerRepository.save(sampleCustomerModel("574"))
        val site = siteRepository.save(
            Site(
                ncrSiteId = "82352663",
                name = "Test Site",
                customer = customer,
                siteStatus = SiteStatus.Verified,
                addressLine1 = "Test Address Line 1",
                addressLine2 = "Test Address Line 2",
                city = "Test City",
                state = "test state",
                province = "Test Province",
                postalCode = "37826561",
                county = "testCounty",
                country = "US",
                latitude = "13.552667",
                longitude = "-80.462257",
                serviceLocationCode = "SL-3985617",
                createdBy = "0",
                updatedBy = "0",
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now()
            )
        )

        val assetId = UUID.randomUUID().toString()
        assetRepository.save(
            Asset(
                id = assetId,
                itemInstance = Random().nextInt(99999999).toString(),
                productId = "2350-" + Random().nextInt(9999) + "-" + Random().nextInt(9999),
                serialNbr = "134-" + Random().nextInt(99999),
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now(),
                atDestination = false,
                createdBy = "0",
                customer = customer,
                site = site,
                isretired = false,
                updatedBy = "0",
                softwareKeyId = "v1.02",
                scanLongitude = "32.32632",
                scanLatitude = "-94.21521",
                status = AssetStatus.Initialized
            )
        )

        //When
        val scanLatitude = "13.552667"
        val scanLongitude = "-80.462257"
        assetAuditService.performScannedLocationAudit(assetId, scanLatitude, scanLongitude, "system", LocalDate.now())
        val asset = assetRepository.findById(assetId).get()
        //Then
        assertNotNull(asset)
        assertFalse(asset.newLocationScan)
    }

    @Test
    fun should_verify_auto_move_to_valid_location() {
        //Given
        val customer = customerRepository.save(sampleCustomerModel("574"))
        val validSite = siteRepository.save(
            Site(
                ncrSiteId = "82352663",
                name = "Test Site 1",
                customer = customer,
                siteStatus = SiteStatus.Verified,
                addressLine1 = "Test Address Line 1",
                addressLine2 = "Test Address Line 2",
                city = "Test City",
                state = "test state",
                province = "Test Province",
                postalCode = "37826561",
                county = "testCounty",
                country = "US",
                latitude = "13.552667",
                longitude = "-80.462257",
                serviceLocationCode = "SL-3985617",
                createdBy = "0",
                updatedBy = "0",
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now()
            )
        )

        val invalidSite = siteRepository.save(
            Site(
                ncrSiteId = "70237529",
                name = "Test Site 2",
                customer = customer,
                siteStatus = SiteStatus.Verified,
                addressLine1 = "Test sample Address Line 1",
                addressLine2 = "Test sample Address Line 2",
                city = "test City 1",
                state = "test state 2",
                province = "Test Province 3",
                postalCode = "236561",
                county = "testCounty3",
                country = "US",
                latitude = "23.37867",
                longitude = "-85.80657",
                serviceLocationCode = "SL-3985617",
                createdBy = "0",
                updatedBy = "0",
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now()
            )
        )

        val assetId = UUID.randomUUID().toString()
        assetRepository.save(
            Asset(
                id = assetId,
                itemInstance = Random().nextInt(99999999).toString(),
                productId = "2350-" + Random().nextInt(9999) + "-" + Random().nextInt(9999),
                serialNbr = "134-" + Random().nextInt(99999),
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now(),
                atDestination = false,
                createdBy = "0",
                customer = customer,
                site = invalidSite,
                isretired = false,
                updatedBy = "0",
                softwareKeyId = "v1.02",
                scanLongitude = "32.32632",
                scanLatitude = "-94.21521",
                status = AssetStatus.Initialized
            )
        )

        //When
        val scanLatitude = "13.552667"
        val scanLongitude = "-80.462254"
        assetAuditService.performScannedLocationAudit(assetId, scanLatitude, scanLongitude, "system", LocalDate.now())
        val asset = assetRepository.findById(assetId).get()
        //Then
        assertNotNull(asset)
        assertNotNull(asset.site)
        assertEquals(validSite.ncrSiteId, asset.site!!.ncrSiteId)
        assertNotNull(asset.scanLatitude)
        assertNotNull(asset.scanLongitude)
        assertFalse(asset.newLocationScan)
    }

    @Test
    fun should_mark_unknown_location() {
        //Given
        val customer = customerRepository.save(sampleCustomerModel("574"))
        siteRepository.save(
            Site(
                ncrSiteId = "82352663",
                name = "Test Site 1",
                customer = customer,
                siteStatus = SiteStatus.Verified,
                addressLine1 = "Test Address Line 1",
                addressLine2 = "Test Address Line 2",
                city = "Test City",
                state = "test state",
                province = "Test Province",
                postalCode = "37826561",
                county = "testCounty",
                country = "US",
                latitude = "13.552667",
                longitude = "-80.462257",
                serviceLocationCode = "SL-3985617",
                createdBy = "0",
                updatedBy = "0",
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now()
            )
        )

        val site = siteRepository.save(
            Site(
                ncrSiteId = "70237529",
                name = "Test Site 2",
                customer = customer,
                siteStatus = SiteStatus.Verified,
                addressLine1 = "Test sample Address Line 1",
                addressLine2 = "Test sample Address Line 2",
                city = "test City 1",
                state = "test state 2",
                province = "Test Province 3",
                postalCode = "236561",
                county = "testCounty3",
                country = "US",
                latitude = "23.37867",
                longitude = "-85.80657",
                serviceLocationCode = "SL-3985617",
                createdBy = "0",
                updatedBy = "0",
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now()
            )
        )

        val assetId = UUID.randomUUID().toString()
        assetRepository.save(
            Asset(
                id = assetId,
                itemInstance = Random().nextInt(99999999).toString(),
                productId = "2350-" + Random().nextInt(9999) + "-" + Random().nextInt(9999),
                serialNbr = "134-" + Random().nextInt(99999),
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now(),
                atDestination = false,
                createdBy = "0",
                customer = customer,
                site = site,
                isretired = false,
                updatedBy = "0",
                softwareKeyId = "v1.02",
                status = AssetStatus.Initialized
            )
        )

        //When
        val scanLatitude = "35.552667"
        val scanLongitude = "-70.463257"
        assetAuditService.performScannedLocationAudit(assetId, scanLatitude, scanLongitude, "system", LocalDate.now()) //First Scan of Unknown Location
        assetAuditService.performScannedLocationAudit(assetId, scanLatitude, scanLongitude, "system", LocalDate.now()) //2nd Scan of Unknown Location
        val asset = assetRepository.findById(assetId).get()
        //Then
        assertNotNull(asset)
        assertNotNull(asset.scanLatitude)
        assertNotNull(asset.scanLongitude)
        assertTrue(asset.newLocationScan)
    }


    @Test
    fun test_geo_scan_outside_proximity() {
        val sourceLat = "42.3711361"
        val sourceLong = "-122.9191596"

        val destLat = "42.37"
        val destLong = "-87.938"

        val dist = assetAuditService.haversineDistance(sourceLat.toDouble(), sourceLong.toDouble(), destLat.toDouble(), destLong.toDouble())
        assertNotNull(dist)
        assertTrue(dist > 0.3)
    }

}