package com.r3.manawan.api.controller

import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import java.io.File
import java.nio.file.Paths
import org.junit.jupiter.api.Test
import org.junit.rules.TemporaryFolder
import org.springframework.test.context.TestContext
import org.springframework.test.context.TestExecutionListener
import org.springframework.test.context.TestExecutionListeners
import org.springframework.test.util.ReflectionTestUtils

@TestExecutionListeners(
    listeners = [FileControllerTest.Companion.SetBasePath::class],
    mergeMode = TestExecutionListeners.MergeMode.MERGE_WITH_DEFAULTS
)
class FileControllerTest : BaseController() {

    private val fileTokens = File(Paths.get("src", "test", "resources", "tokens.csv").toUri())
    private val fileReports = File(Paths.get("src", "test", "resources", "reports.csv").toUri())

    @Test
    fun upload_tokens() {
        // Given & When & Then
        RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(
                TokenConfig.aTokenConfig()
                    .withRealmRole("manawan-asset-originator")
                    .withClaim("organisation", originatorDto.originatorName)
                    .build()))
            .multiPart("file", fileTokens, "text/csv")
            .post("/uploadFile/tokens")
            .then().log().all()
            .statusCode(200)
    }

// TODO New changes are expected, test will be fixed afterwards
//    @Test
//    fun upload_reports() {
//        // Given & When & Then
//        RestAssured.given()
//            .auth()
//            .preemptive()
//            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-asset-originator").build()))
//            .multiPart("file", fileReports, "text/csv")
//            .post("/uploadFile/reports")
//            .then().log().all()
//            .statusCode(200)
//    }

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