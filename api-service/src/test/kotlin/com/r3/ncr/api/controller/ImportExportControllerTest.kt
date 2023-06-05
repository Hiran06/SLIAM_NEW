package com.r3.ncr.api.controller

import com.r3.ncr.api.config.SecurityRole
import com.r3.ncr.api.dto.FileUploadLogDto
import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.dto.toModel
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.SiteRepository
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import org.assertj.core.api.Assertions.*
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import java.io.File


class ImportExportControllerTest : BaseController()  {

    @Test
    fun test_should_upload_customer_batch_file() {
        //Given & When
        val importFile = File ("src/test/resources/import/customer-sample.csv")
        importFile.exists()
        val executionResponse = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", importFile).`when`()
            .post("/impex/import/customers")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)
        //Then
        assertThat(executionResponse).isNotNull
        assertThat(executionResponse.status == FileUploadStatus.FilePersisted)
    }

    @Test
    fun test_should_upload_customer_site_cdm_batch_file() {
        //Given & When
        val importFile = File ("src/test/resources/import/cdm-sample.csv")
        importFile.exists()
        val executionResponse = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", importFile).`when`()
            .post("/impex/import/customer-site-import")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)
        //Then
        assertThat(executionResponse).isNotNull
        assertThat(executionResponse.status == FileUploadStatus.FilePersisted)
    }

    @Test
    fun test_should_upload_site_batch_file() {
        //Given
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", File ("src/test/resources/import/customer-sample.csv")).`when`()
            .post("/impex/import/customers")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)

        //When
        val importFile = File ("src/test/resources/import/site-sample.csv")
        importFile.exists()
        val executionResponse = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", importFile).`when`()
            .post("/impex/import/sites")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)
        //Then
        assertThat(executionResponse).isNotNull
        assertThat(executionResponse.status == FileUploadStatus.FilePersisted)
    }

    @Test
    fun test_should_upload_asset_batch_file() {
        //Given
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", File ("src/test/resources/import/customer-sample.csv")).`when`()
            .post("/impex/import/customers")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)

        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", File ("src/test/resources/import/site-sample.csv")).`when`()
            .post("/impex/import/sites")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)

        //When
        val importFile = File ("src/test/resources/import/asset-sample.csv")
        importFile.exists()
        val executionResponse = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", importFile).`when`()
            .post("/impex/import/assets")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)
        //Then
        assertThat(executionResponse).isNotNull
        assertThat(executionResponse.status == FileUploadStatus.FilePersisted)
    }

    @Test
    fun test_upload_contract_batch_file() {
        //Given
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", File ("src/test/resources/import/customer-sample.csv")).`when`()
            .post("/impex/import/customers")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)

        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", File ("src/test/resources/import/site-sample.csv")).`when`()
            .post("/impex/import/sites")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)

        // When
        val importFile = File ("src/test/resources/import/contract-sample.csv")
        importFile.exists()
        val executionResponse = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", importFile).`when`()
            .post("/impex/import/contracts")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)
        //Then
        assertThat(executionResponse).isNotNull
        assertThat(executionResponse.status == FileUploadStatus.FilePersisted)
    }

    @Test
    fun listUploadLogDetailById() {
        //Given
        val importFile = File ("src/test/resources/import/customer-sample.csv")
        importFile.exists()
        val executionResponse = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", importFile).`when`()
            .post("/impex/import/customers")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)

        //When
        val result = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/impex/import/logs/${executionResponse.logId}")
            .then()
            .statusCode(200).extract().body().`as`(FileUploadLogDto::class.java)
        // Then
        assertThat(executionResponse).isNotNull
        assertThat(executionResponse.logId).isNotNull()
        assertEquals(result.id, executionResponse.logId)
        assertThat(result.srcFile).isNotNull()
    }

    @Test
    fun listUploadLog() {
        //Given
        val importFile = File ("src/test/resources/import/customer-sample.csv")
        importFile.exists()
        val executionResponse = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", importFile).`when`()
            .post("/impex/import/customers")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)

        //When
        val result = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/impex/import/logs")
            .then()
            .statusCode(200).extract().body().`as`(Array<FileUploadLogDto>::class.java)
        // Then
        assertThat(executionResponse).isNotNull
        assertThat(executionResponse.status == FileUploadStatus.FilePersisted)
        assertTrue(result.isNotEmpty())
    }

    @Test
    fun test_download_source_file() {
        //Given
        val importFile = File ("src/test/resources/import/customer-sample.csv")
        importFile.exists()
        val executionResponse = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", importFile).`when`()
            .post("/impex/import/customers")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)

        //When
        val logs = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/impex/import/logs?size=1")
            .then()
            .statusCode(200).extract().body().`as`(Array<FileUploadLogDto>::class.java)

        val logId = logs[0].id

        val inputStream = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/impex/import/logs/$logId/srcfile")
            .then()
            .statusCode(200).extract().asInputStream()

        // Then
        assertThat(executionResponse).isNotNull
        assertThat(executionResponse.status == FileUploadStatus.FilePersisted)
        assertThat(inputStream.available() > 0)
    }

    @Test
    fun test_download_summary_file() {
        //Given
        val importFile = File ("src/test/resources/import/customer-sample.csv")
        importFile.exists()
        val executionResponse = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", importFile).`when`()
            .post("/impex/import/customers")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)

        //When
        val logs = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/impex/import/logs?size=1")
            .then()
            .statusCode(200).extract().body().`as`(Array<FileUploadLogDto>::class.java)

        val logId = logs[0].id

        val inputStream = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/impex/import/logs/$logId/summaryfile")
            .then()
            .statusCode(200).extract().asInputStream()

        // Then
        assertThat(executionResponse).isNotNull
        assertThat(executionResponse.status == FileUploadStatus.FilePersisted)
        assertThat(inputStream.available() > 0)
    }

    @Test
    fun test_should_upload_asset_ib_extract_file() {
        //Given
        customerRepository.deleteAll()
        val customer = customerRepository.save(sampleCustomerDto(customerNbr = "574").toModel("0"))
        val site = siteRepository.save(sampleSiteDto(customerId = customer.id!!, ncrSiteId = "7222551").toModel("0", customerId = customer.id!!))

        //When
        val importAssetIBdataExtractFile = File ("src/test/resources/import/IB-Data-Extract.csv")
        importAssetIBdataExtractFile.exists()
        val executionResponse = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", importAssetIBdataExtractFile).`when`()
            .post("/impex/import/asset-install-base")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)

        //Then
        assertThat(executionResponse).isNotNull
        assertThat(executionResponse.status == FileUploadStatus.FilePersisted)
    }

    @Test
    fun test_should_upload_asset_location_scan_extract_file() {
        //Given
        customerRepository.deleteAll()
        val customer = customerRepository.save(sampleCustomerDto(customerNbr = "574").toModel("0"))
        val site = siteRepository.save(sampleSiteDto(customerId = customer.id!!, ncrSiteId = "7222551").toModel("0", customerId = customer.id!!))

        assetRepository.save(sampleAssetDto(customerId = customer.id!!, siteId = site.id!!, itemInstance = "71862493", productId = "6634-5000-6205", serialNbr = "30-52557622").toModel("0"))
        assetRepository.save(sampleAssetDto(customerId = customer.id!!, siteId = site.id!!, itemInstance = "56116270", productId = "6638-8000-6005", serialNbr = "30-51534451").toModel("0"))
        assetRepository.save(sampleAssetDto(customerId = customer.id!!, siteId = site.id!!, itemInstance = "118608473", productId = "6684-4000-6206", serialNbr = "94-57698131").toModel("0"))
        assetRepository.save(sampleAssetDto(customerId = customer.id!!, siteId = site.id!!, itemInstance = "118543556", productId = "6684-4000-6206", serialNbr = "57-55601607").toModel("0"))
        assetRepository.save(sampleAssetDto(customerId = customer.id!!, siteId = site.id!!, itemInstance = "65421601", productId = "6634-7000-6005", serialNbr = "30-51955929").toModel("0"))
        assetRepository.save(sampleAssetDto(customerId = customer.id!!, siteId = site.id!!, itemInstance = "58977869", productId = "6634-0100-6012", serialNbr = "30-46044423").toModel("0"))

        //When
        val importAssetGeoScanFile = File ("src/test/resources/import/Asset-Geotag-scan-Sample.csv")
        importAssetGeoScanFile.exists()
        val executionResponse = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", importAssetGeoScanFile).`when`()
            .post("/impex/import/asset-geotag-scan")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)

        //Then
        assertThat(executionResponse).isNotNull
        assertThat(executionResponse.status == FileUploadStatus.FilePersisted)
    }

    @Test
    fun test_should_upload_mcn_data_extract_file() {
        //Given & When
        val importFile = File ("src/test/resources/import/MCN_data_extract_sample.csv")
        importFile.exists()
        val executionResponse = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", importFile).`when`()
            .post("/impex/import/mcn-data-extract")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)
        //Then
        assertThat(executionResponse).isNotNull
        assertThat(executionResponse.status == FileUploadStatus.FilePersisted)
    }


}
