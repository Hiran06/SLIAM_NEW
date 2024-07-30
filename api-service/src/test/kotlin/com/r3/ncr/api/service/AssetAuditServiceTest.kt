package com.r3.ncr.api.service

import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.SiteStatus
import com.r3.ncr.cordapp.states.asset.AssetLocationVerificationStatus
import com.r3.ncr.cordapp.states.asset.AssetStatus
import org.assertj.core.api.Assertions
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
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
		assetAuditService.flushAssets()
        assetAuditService.waitForFlushAssets()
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
        assetAuditService.flushAssets()
        assetAuditService.waitForFlushAssets()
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
		assetAuditService.flushAssets()
        assetAuditService.waitForFlushAssets()
        assetAuditService.performScannedLocationAudit(assetId, scanLatitude, scanLongitude, "system", LocalDate.now()) //2nd Scan of Unknown Location
		assetAuditService.flushAssets()
        assetAuditService.waitForFlushAssets()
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

    @Test
    fun should_set_location_verification_status_to_verified_after_two_good_scans() {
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
                latitude = "33.808319",
                longitude = "-118.360189",
                serviceLocationCode = "SL-3985617",
                createdBy = "0",
                updatedBy = "0",
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now()
            )
        )

        val assetId = UUID.randomUUID().toString()
        val saved = Asset(
            id = assetId,
            itemInstance = Random().nextInt(99999999).toString(),
            productId = "235-" + Random().nextInt(999) + "-" + Random().nextInt(999),
            serialNbr = Random().nextInt(99).toString() + "-" + Random().nextInt(99999999),
            softwareKeyId = "v1.02",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
            atDestination = false,
            createdBy = "0",
            customer = customer,
            isretired = false,
            updatedBy = "0",
            status = AssetStatus.Initialized,
            site = site
        ).copy(customer = customer)

        val returned: Asset = assetRepository.save(saved)
        Assertions.assertThat(returned).isNotNull
        Assertions.assertThat(returned.id).isEqualTo(assetId)
        Assertions.assertThat(returned.serialNbr).isNotEmpty()
        Assertions.assertThat(returned.customer).isNotNull

        val scanLatitude = "33.808310"
        val scanLongitude = "-118.3601891"

        val firstGeoScanStatus = assetAuditService.performScannedLocationAudit(
            assetId,
            scanLatitude,
            scanLongitude,
            "system",
            LocalDate.now()
        )
        assetAuditService.flushAssets()
        assetAuditService.waitForFlushAssets()
        Assertions.assertThat(firstGeoScanStatus == GeoTagScanProcessingStatus.GeotagVerifiedSite)

        val firstScan: Asset = assetRepository.getOne(assetId)
        Assertions.assertThat(firstScan).isNotNull
        Assertions.assertThat(firstScan.id).isEqualTo(assetId)
        Assertions.assertThat(firstScan.serialNbr).isNotEmpty()
        Assertions.assertThat(firstScan.locationVerificationStatus == AssetLocationVerificationStatus.Verified)
        Assertions.assertThat(firstScan.scanLatitude.equals(scanLatitude))
        Assertions.assertThat(firstScan.scanLongitude.equals(scanLongitude))

        val secondGeoScanStatus = assetAuditService.performScannedLocationAudit(
            assetId,
            scanLatitude,
            scanLongitude,
            "system",
            LocalDate.now()
        )
        assetAuditService.flushAssets()
        assetAuditService.waitForFlushAssets()
        Assertions.assertThat(secondGeoScanStatus == GeoTagScanProcessingStatus.GeotagVerifiedSite)

        val secondScan: Asset = assetRepository.getOne(assetId)
        Assertions.assertThat(secondScan).isNotNull
        Assertions.assertThat(secondScan.id).isEqualTo(assetId)
        Assertions.assertThat(secondScan.serialNbr).isNotEmpty()
        Assertions.assertThat(secondScan.locationVerificationStatus == AssetLocationVerificationStatus.Verified)
        Assertions.assertThat(secondScan.scanLatitude).isNull()
        Assertions.assertThat(secondScan.scanLongitude).isNull()
    }

}