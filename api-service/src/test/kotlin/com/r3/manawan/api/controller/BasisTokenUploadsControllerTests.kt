package com.r3.manawan.api.controller

import com.r3.manawan.api.client.dto.BasisTokenDto
import com.r3.manawan.api.client.dto.BasisTokenUploads
import com.r3.manawan.api.model.FileStorage
import com.r3.manawan.api.model.enum.FileType
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import java.io.File
import java.nio.file.Paths
import org.json.JSONArray
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.rules.TemporaryFolder
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.context.TestContext
import org.springframework.test.context.TestExecutionListener
import org.springframework.test.context.TestExecutionListeners
import org.springframework.test.context.TestExecutionListeners.MergeMode.MERGE_WITH_DEFAULTS
import org.springframework.test.util.ReflectionTestUtils

@TestExecutionListeners(
    listeners = [BasisTokenUploadsControllerTests.Companion.SetBasePath::class],
    mergeMode = MERGE_WITH_DEFAULTS
)
class BasisTokenUploadsControllerTests : BaseController() {

    private val file = File(Paths.get("src", "test", "resources", "tokens.csv").toUri())

    @Test
    fun returns_list_of_BasisTokenUploads() {
        // Given
        RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(
                TokenConfig.aTokenConfig()
                    .withRealmRole("manawan-asset-originator")
                    .withClaim("organisation", originatorDto.originatorName)
                    .build()))
            .multiPart("file", file, "text/csv")
            .post("/uploadFile/tokens")
            .then().log().all()
            .statusCode(200)
        // Waiting records to be saved in the database
        Thread.sleep(1000)
        // When
        val result = RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(
                TokenConfig.aTokenConfig()
                    .withRealmRole("manawan-onboarder")
                    .build()))
            .`when`()
            .get("/basisTokenUploads?fileType="+ FileType.WeeklyCreationReport)
            .then()
            .statusCode(200).extract().body().`as`(Array<BasisTokenUploads>::class.java)
        // Then
        assertTrue(result.isNotEmpty())
    }

    @Test
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.BEFORE_METHOD)
    fun find_a_specific_BasisTokenUpload() {
        // Given
        RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(
                TokenConfig.aTokenConfig()
                    .withRealmRole("manawan-asset-originator")
                    .withClaim("organisation", originatorDto.originatorName)
                    .build()))
            .multiPart("file", file, "text/csv")
            .post("/uploadFile/tokens")
            .then().log().all()
            .statusCode(200)
        // Waiting records to be saved in the database
        Thread.sleep(1000)
        val file = RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(
                TokenConfig.aTokenConfig()
                    .withRealmRole("manawan-asset-originator")
                    .withClaim("organisation", originatorDto.originatorName)
                    .build()))
            .`when`()
            .get("/files")
            .then()
            .statusCode(200).extract().body().`as`(Array<FileStorage>::class.java).single()
        // When
        val result = RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(
                TokenConfig.aTokenConfig()
                    .withRealmRole("manawan-onboarder")
                    .build()))
            .`when`()
            .get("/basisTokenUploads/${file.id}")
            .then()
            .statusCode(200).extract().body().`as`(BasisTokenUploads::class.java)
        // Then
        assertEquals(file.id, result.id)
    }

    @Test
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.BEFORE_METHOD)
    fun find_BasisTokens_linked_to_a_specific_BasisTokenUpload() {
        // Given
        RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(
                TokenConfig.aTokenConfig()
                    .withRealmRole("manawan-asset-originator")
                    .withClaim("organisation", originatorDto.originatorName)
                    .build()))
            .multiPart("file", file, "text/csv")
            .post("/uploadFile/tokens")
            .then().log().all()
            .statusCode(200)
        // Waiting records to be saved in the database
        Thread.sleep(1000)
        val file = RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(
                TokenConfig.aTokenConfig()
                    .withRealmRole("manawan-asset-originator")
                    .withClaim("organisation", originatorDto.originatorName)
                    .build()))
            .`when`()
            .get("/files")
            .then()
            .statusCode(200).extract().body().`as`(Array<FileStorage>::class.java).first()
        // When
        val result = RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(
                TokenConfig.aTokenConfig()
                    .withRealmRole("manawan-onboarder")
                    .build()))
            .`when`()
            .get("/basisTokenUploads/${file.id}/basisTokens")
            .then()
            .statusCode(200).extract().body().`as`(Array<BasisTokenDto>::class.java)
        // Then
        assertEquals(8, result.size)
    }

    @Test
    fun approve_uploads() {
        RestAssured.given()
            .multiPart("file", File("./src/test/resources/tokens.csv"), "text/csv")
            .auth().preemptive().oauth2(mock.getAccessToken(
                TokenConfig.aTokenConfig()
                    .withRealmRole("manawan-asset-originator")
                    .withClaim("organisation", originatorDto.originatorName)
                    .build()))
            .`when`()
            .post("/uploadFile/tokens")
            .then().log().all()
            .statusCode(200)

        var response = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(
                TokenConfig.aTokenConfig()
                    .withRealmRole("manawan-asset-originator")
                    .withClaim("organisation", originatorDto.originatorName)
                    .build()))
            .`when`()
            .get("/files/unapproved")
            .then().log().all()
            .statusCode(200)
            .extract().body().asString()

        var jsonObj = JSONArray(response)
        val numFiles = jsonObj.length()
        val id =  jsonObj.getJSONObject(0).getString("id")

        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(
                TokenConfig.aTokenConfig().withSubject("approver").withName("approver").withRealmRole("manawan-asset-originator")
                    .build()))
            .`when`()
            .post("/approveFile/$id")
            .then().log().all()
            .statusCode(200)
            .extract().body().asString()

        response = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(
                TokenConfig.aTokenConfig()
                    .withRealmRole("manawan-asset-originator")
                    .withClaim("organisation", originatorDto.originatorName)
                    .build()))
            .`when`()
            .get("/files/unapproved")
            .then().log().all()
            .statusCode(200)
            .extract().body().asString()

        jsonObj = JSONArray(response)
        assertTrue(jsonObj.length() < numFiles)
    }

    companion object {
        val temporaryFolder = TemporaryFolder()

        // It is used to override the value of "downloadDir" in the "File Controller", which is loaded from the
        // application.yml. For the test purpose, it does not use a real directory, but it uses "TemporaryFolder".
        class SetBasePath : TestExecutionListener {
            override fun beforeTestExecution(testContext: TestContext) {
                temporaryFolder.create()
                val bean = testContext.applicationContext.getBean(FileController::class.java)
                ReflectionTestUtils.setField(bean, "downloadDir", temporaryFolder.root.path)
            }

            override fun afterTestMethod(testContext: TestContext?) {
                temporaryFolder.delete()
            }
        }
    }
}