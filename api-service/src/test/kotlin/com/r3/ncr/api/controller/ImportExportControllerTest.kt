package com.r3.ncr.api.controller

import com.r3.ncr.api.config.SecurityRole
import com.r3.ncr.api.dto.AssetDto
import com.r3.ncr.api.dto.CustomerDto
import com.r3.ncr.api.dto.FileUploadLogDto
import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.model.FileUploadLog
import com.r3.ncr.api.utils.ImpexUtil
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import io.restassured.http.ContentType
import org.assertj.core.api.Assertions.*
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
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
        Assertions.assertTrue(result.isNotEmpty())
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
}
