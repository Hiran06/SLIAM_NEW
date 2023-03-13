package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import org.assertj.core.api.Assertions.*
import org.junit.jupiter.api.Test
import java.io.File


class ImportExportControllerTest : BaseController()  {

    @Test
    fun uploadCustomerBatchFile() {
        //Given & When
        val importFile = File ("src/test/resources/import/customer-sample.csv")
        importFile.exists()
        val executionResponse = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr-admin").build()))
            .multiPart("file", importFile).`when`()
            .post("/impex/import/customers")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)
        //Then
        assertThat(executionResponse).isNotNull
    }

    @Test
    fun uploadAssetBatchFile() {
        //Given & When
        val importFile = File ("src/test/resources/import/asset-sample.csv")
        importFile.exists()
        val executionResponse = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr-admin").build()))
            .multiPart("file", importFile).`when`()
            .post("/impex/import/assets")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)
        //Then
        assertThat(executionResponse).isNotNull
    }

    @Test
    fun uploadContractBatchFile() {
        //Given & When
        val importFile = File ("src/test/resources/import/contract-sample.csv")
        importFile.exists()
        val executionResponse = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr-admin").build()))
            .multiPart("file", importFile).`when`()
            .post("/impex/import/contracts")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)
        //Then
        assertThat(executionResponse).isNotNull
    }

    @Test
    fun uploadSiteBatchFile() {
        //Given & When
        val importFile = File ("src/test/resources/import/site-sample.csv")
        importFile.exists()
        val executionResponse = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr-admin").build()))
            .multiPart("file", importFile).`when`()
            .post("/impex/import/sites")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)
        //Then
        assertThat(executionResponse).isNotNull
    }

    @Test
    fun uploadServiceBatchFile() {
        //Given & When
        val importFile = File ("src/test/resources/import/service-sample.csv")
        importFile.exists()
        val executionResponse = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr-admin").build()))
            .multiPart("file", importFile).`when`()
            .post("/impex/import/services")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)
        //Then
        assertThat(executionResponse).isNotNull
    }

    @Test
    fun listUploadLog() {

    }
}