package com.r3.manawan.cucumber.glue

import com.github.doyaaaaaken.kotlincsv.dsl.csvReader
import com.github.doyaaaaaken.kotlincsv.dsl.csvWriter
import com.r3.manawan.api.client.dto.BasisTokenStateDto
import com.r3.manawan.api.client.dto.BurnReasonStateDto
import com.r3.manawan.api.client.dto.PaymentDto
import com.r3.manawan.api.model.BasisToken
import com.r3.manawan.api.model.FileStorage
import com.r3.manawan.api.model.enum.PaymentMethod
import com.r3.manawan.api.model.enum.Status
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStateStatus
import com.r3.manawan.cordapp.states.PaymentStatus
import com.r3.manawan.cucumber.TestContext
import io.cucumber.datatable.DataTable
import io.cucumber.java.en.And
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.restassured.RestAssured
import io.restassured.http.ContentType
import io.restassured.http.Header
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.time.LocalDate
import java.time.format.DateTimeFormatterBuilder
import java.util.Arrays.asList
import java.util.Random
import java.util.UUID
import kotlin.math.absoluteValue
import org.junit.Assert
import org.junit.Assert.assertTrue
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired

class BasisTokenCreationDefinitions {

    val logger: Logger = LoggerFactory.getLogger("BasisTokenCreationDefinitions")

    private val tokensFile = File(Paths.get("src", "test", "resources", "BasisTokensTest.csv").toUri())
    private val lowCrefoTokensFile = File(Paths.get("src", "test", "resources", "LowCrefoBasisTokensTest.csv").toUri())

    @Autowired
    lateinit var testContext: TestContext

    @Autowired
    lateinit var loginStepDefinitions: LoginStepDefinitions

    @When("a weekly basis token creation report is uploaded")
    fun a_weekly_basis_token_creation_report_is_uploaded() {
        logger.info("Uploading Weekly Basis Token Report")
        val response = upload_token_file(tokensFile)
        assertTrue(response.statusCode == 200)
        testContext.basisTokenUploadFile = response.then().extract().body().asString()
    }

    @When("a weekly low-crefo score basis token creation report is uploaded")
    fun a_weekly_low_crefo_basis_token_creation_report_is_uploaded() {
        logger.info("Uploading Weekly Basis Token Report")
        val response = upload_token_file(lowCrefoTokensFile)
        assertTrue(response.statusCode == 200)
        testContext.basisTokenUploadFile = response.then().extract().body().asString()
    }

    @When("a weekly basis token creation report cannot be uploaded")
    fun a_weekly_basis_token_creation_report_cannot_be_uploaded() {
        logger.info("Uploading Weekly Basis Token Report")
        val response = upload_token_file(tokensFile)
        assertTrue(response.statusCode != 200)
    }

    private fun upload_token_file(file: File) = RestAssured
        .given()
        .header(Header("Authorization", "Bearer " + testContext.accessToken))
        .`when`()
        .multiPart("file", file, "text/csv")
        .post(testContext.apiUrl + "/uploadFile/tokens")

    private fun upload_update_file(file: File) = RestAssured
        .given()
        .header(Header("Authorization", "Bearer " + testContext.accessToken))
        .`when`()
        .multiPart("file", file, "text/csv")
        .post(testContext.apiUrl + "/uploadFile/reports")

    @When("the basis token creation report is approved")
    fun the_basis_token_creation_report_is_approved() {
        logger.info("Approving basis token creation report with id ${testContext.basisTokenUploadFile}")
        val response = approve_upload()
        assertTrue(response.statusCode == 200)
        Thread.sleep(6000)
    }

    @When("the basis token creation report cannot be approved")
    fun the_basis_token_creation_report_cannot_be_approved() {
        logger.info("Approving basis token creation report with id ${testContext.basisTokenUploadFile}")
        val response = approve_upload()
        assertTrue(response.statusCode != 200)
    }

    private fun approve_upload() = RestAssured
        .given()
        .contentType(ContentType.JSON)
        .header(Header("Authorization", "Bearer " + testContext.accessToken))
        .`when`()
        .post(testContext.apiUrl + "/approveFile/" + testContext.basisTokenUploadFile)

    @Then("the basis token creation report state is {string}")
    fun the_basis_token_creation_report_is(state: String?) {
        val files = RestAssured.given()
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/files")
            .then()
            .statusCode(200).extract().body().`as`(Array<FileStorage>::class.java)
        val approvalStatus =
            files.filter { it.id == testContext.basisTokenUploadFile.toString() }.get(0).approvalStatus.toString()
        Assert.assertEquals(state, approvalStatus)
    }

    @Then("the basis tokens are randomly linked to eligible manawan tokens")
    fun the_basis_tokens_are_randomly_linked_to_eligible_manawan_tokens() {
        wait_for_basis_tokens_to_be_processed()
        val basisTokens = getBasisTokensForUpload(testContext.basisTokenUploadFile)
        Assert.assertTrue(
            basisTokens
                .map { it.manawanTokenId }
                .distinct()
                .count() > 1
        )
    }

    private fun getBasisTokensForUpload(uploadId: String): List<BasisToken> {
        return RestAssured.given()
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/basisTokens?fileId=" + uploadId)
            .then()
            .statusCode(200).extract().body().`as`(Array<BasisToken>::class.java).toList()
    }

    @Then("the basis tokens are not created")
    fun the_basis_tokens_are_not_created() {
        val basisTokensOriginator = getBasisTokensForUpload(testContext.basisTokenUploadFile)
        Assert.assertTrue(basisTokensOriginator.none {
            it.fileStorage!!.id.toString() == testContext.basisTokenUploadFile.toString() &&
                it.status == Status.Completed
        })
    }

    @And("file can be downloaded with amended columns")
    fun check_file_download() {
        val file = dowload_bt_creation_report().toUri()
        val rows = csvReader().readAllWithHeader(File(file))
        for (row in rows.drop(1)) {
            val myRow = row.toMutableMap()
            Assert.assertTrue(myRow["Status"] != null)
        }
    }

    @And("file can be downloaded")
    fun check_file_is_not_empty() {
        val file = dowload_bt_creation_report().toUri()
        Assert.assertTrue(File(file).length() > 0)
    }

    @And("the date is advanced on node to {string}")
    fun the_date_is_advanced_on_node(date: String) {
        val response = if (date == "oneMonth") setClock(LocalDate.now().plusMonths(1).toString())  else setClock(date)
        logger.info("Date advanced to" + response.asString())
    }

    private fun setClock(date: String) = RestAssured
        .given()
        .`when`()
        .post(testContext.apiUrl + "/clock/$date").then().extract().body()

    private fun dowload_bt_creation_report(): Path {
        val response = RestAssured
            .given()
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/downloadFile/" + testContext.basisTokenUploadFile).then().extract()
            .asByteArray()

        val file = Files.write(Paths.get("src", "test", "resources", "DownloadedBTCreation.csv"), response)
        return file
    }

    @When("the following BasisTokens are created")
    fun create_basis_tokens(dataTable: DataTable) {
        val rows: List<Map<String, String>> = dataTable.asMaps()
        val localDateNow = LocalDate.now().format(DateTimeFormatterBuilder().appendPattern("dd.MM.yyyy").toFormatter()).toString()
        var fileName = "basisTokens-" + Random().nextInt().absoluteValue + ".csv"
        println("Writing file $fileName")
        csvWriter().open(fileName) {
            writeRow(
                asList(
                    "S012A",
                    "SAOBARTEIN",
                    "S003",
                    "AAVNAME",
                    "AANAME1",
                    "AANAME2",
                    "AANAME3",
                    "AASTRASSE",
                    "AAORT",
                    "AAPLZ",
                    "AALAKENNZ",
                    "AASTID",
                    "AAUSTID",
                    "AACREFFNR",
                    "AAPDN",
                    "AACRFIDXN",
                    "AACRFIDXD",
                    "ANNUMMER",
                    "AAHRART",
                    "AAHRNR",
                    "S005",
                    "S428A",
                    "S429",
                    "INMIET",
                    "AE",
                    "VB",
                    "MATURITY",
                    "ISSUANCE",
                    "URSPFORDER",
                    "S402",
                    "LVWRUNG",
                    "S401A",
                    "S515",
                    "FORDERUNG",
                    "S498",
                    "S570",
                    "S013",
                    "S408",
                    "S008LONG",
                    "S424",
                    "S422",
                    "S420A",
                    "S435",
                    "FAKTOR"
                )
            )
            rows.forEach {
                writeRow(
                    asList(
                        testContext.originatorId,
                        "Leasing",
                        UUID.randomUUID(),
                        "John",
                        "Doe",
                        "",
                        "",
                        "123 High St",
                        "London",
                        "W1",
                        "UK",
                        "001",
                        "001",
                        "001",
                        "1",
                        it.get("crefoScore"),
                        "01.01.2020",
                        "99990",
                        "GmBH",
                        "001",
                        it.get("contractId"),
                        "1",
                        PaymentMethod.L,
                        "01.01.2022",
                        "01.01.2022",
                        it.get("contractStartDate") ?: localDateNow,
                        it.get("contractEndDate"),
                        it.get("contractStartDate") ?: localDateNow,
                        "1000.00",
                        it.get("contractTerms") ?: "24",
                        "EUR",
                        "Lease",
                        "24",
                        "1000.00",
                        "1",
                        "0",
                        "Bike",
                        "Bike",
                        "001",
                        it.get("purchasePrice"),
                        it.get("residualValue"),
                        "10.0",
                        "10.0",
                        "101"
                    )
                )
            }
            val response = upload_token_file(File(fileName))
            assertTrue(response.statusCode == 200)
            testContext.basisTokenUploadFile = response.then().extract().body().asString()

            loginStepDefinitions.login_manawan_asset_originator_approver_user()
        }
    }

    @When("the following monthly payments are uploaded")
    fun update_basis_tokens(dataTable: DataTable) {
        val rows: List<Map<String, String>> = dataTable.asMaps()

        var fileName = "basisTokenUpdates-" + Random().nextInt().absoluteValue + ".csv"
        println("Writing file $fileName")
        csvWriter().open(fileName) {
            writeRow(
                asList(
                    "S005",
                    "KBKONZNR",
                    "KBKONZ",
                    "S570netto",
                    "vorzeitig_beendet",
                    "term of payment",
                    "default",
                    "payed_previous",
                    "Payable",
                    "SERVICEFEE"
                )
            )
            rows.forEach {
                writeRow(
                    asList(
                        it.get("contractId"),
                        "1",
                        "1",
                        "100.0",
                        "0",
                        it.get("paymentLateDays"),
                        "0",
                        "100.0",
                        it.get("amountPaid"),
                        "0"
                    )
                )
            }
        }
        val response = upload_update_file(File(fileName))
        assertTrue(response.statusCode == 200)
        testContext.basisTokenUploadFile = response.then().extract().body().asString()
    }

    @When("the following early repayments are uploaded")
    fun update_early_repayment_basis_tokens(dataTable: DataTable) {
        val rows: List<Map<String, String>> = dataTable.asMaps()

        var fileName = "basisTokenUpdates-" + Random().nextInt().absoluteValue + ".csv"
        println("Writing file $fileName")
        csvWriter().open(fileName) {
            writeRow(
                asList(
                    "S005",
                    "KBKONZNR",
                    "KBKONZ",
                    "S570netto",
                    "vorzeitig_beendet",
                    "term of payment",
                    "default",
                    "payed_previous",
                    "Payable",
                    "SERVICEFEE"
                )
            )
            rows.forEach {
                writeRow(
                    asList(
                        it.get("contractId"),
                        "1",
                        "1",
                        "100.0",
                        it.get("vorzeitig_beendet"),
                        "0",
                        "0",
                        "100.0",
                        it.get("amountPaid"),
                        "0"
                    )
                )
            }
        }
        val response = upload_update_file(File(fileName))
        assertTrue(response.statusCode == 200)
        testContext.basisTokenUploadFile = response.then().extract().body().asString()
    }

    @When("the following default payments are uploaded")
    fun update_default_payment_basis_tokens(dataTable: DataTable) {
        val rows: List<Map<String, String>> = dataTable.asMaps()

        var fileName = "basisTokenUpdates-" + Random().nextInt().absoluteValue + ".csv"
        println("Writing file $fileName")
        csvWriter().open(fileName) {
            writeRow(
                asList(
                    "S005",
                    "KBKONZNR",
                    "KBKONZ",
                    "S570netto",
                    "vorzeitig_beendet",
                    "term of payment",
                    "default",
                    "payed_previous",
                    "Payable",
                    "SERVICEFEE"
                )
            )
            rows.forEach {
                writeRow(
                    asList(
                        it.get("contractId"),
                        "1",
                        "1",
                        "100.0",
                        "0",
                        "0",
                        it.get("default"),
                        "100.0",
                        it.get("amountPaid"),
                        "0"
                    )
                )
            }
        }
        val response = upload_update_file(File(fileName))
        assertTrue(response.statusCode == 200)
        testContext.basisTokenUploadFile = response.then().extract().body().asString()
    }

    fun findBasisTokenByOriginatorAndContract(originatorId: UUID, contractNumber: Int): BasisToken? {
        val tokens = RestAssured.given()
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/basisTokens")
            .then()
            .statusCode(200).extract().body().`as`(Array<BasisToken>::class.java)
        return tokens.find { it.originatorId == originatorId.toString() && it.contractNumber == contractNumber }
    }

    @When("the leasing payment states should be as follows")
    fun check_leasing_payments(dataTable: DataTable) {
        val rows: List<Map<String, String>> = dataTable.asMaps()
        rows.forEach {
            val basisToken =
                findBasisTokenByOriginatorAndContract(testContext.originatorId, Integer.parseInt(it.get("contractId")))

            val numScheduled = Integer(it.get("numScheduled"))
            val numConfirmed = Integer(it.get("numConfirmed"))

            val payments =
                findPayments(basisToken!!.ledgerId!!, PaymentStatus.LEASING_PAYMENT, PaymentState.SCHEDULED)
            Assert.assertEquals(numScheduled, payments.size)
            val payments1 =
                findPayments(basisToken.ledgerId!!, PaymentStatus.LEASING_PAYMENT, PaymentState.CONFIRMED)
            Assert.assertEquals(numConfirmed, payments1.size)
        }
    }

    @When("there should be {int} scheduled and {int} confirmed leasing payment states for the manawan token")
    fun check_manawan_token_leasing_payments(numScheduled: Int, numConfirmed:Int) {
        val payments =
            findPayments(testContext.manawanToken.toString(), PaymentStatus.LEASING_PAYMENT, PaymentState.SCHEDULED)
        Assert.assertEquals(numScheduled, payments.size)
        val payments1 =
            findPayments(testContext.manawanToken.toString(), PaymentStatus.LEASING_PAYMENT, PaymentState.CONFIRMED)
        Assert.assertEquals(numConfirmed, payments1.size)
    }

    @When("the pending payment states should be as follows")
    fun check_pending_payments(dataTable: DataTable) {
        val rows: List<Map<String, String>> = dataTable.asMaps()
        rows.forEach {
            val basisToken =
                findBasisTokenByOriginatorAndContract(testContext.originatorId, Integer.parseInt(it.get("contractId")))

            val numScheduled = Integer(it.get("numScheduled"))
            val numConfirmed = Integer(it.get("numConfirmed"))

            val payments =
                findPendingPayments(basisToken!!.ledgerId!!, PaymentState.SCHEDULED)
            val payments1 =
                findPendingPayments(basisToken.ledgerId!!, PaymentState.CONFIRMED)
            Assert.assertEquals(numScheduled, payments.size)
            Assert.assertEquals(numConfirmed, payments1.size)
        }
    }

    @When("the below basis tokens are burned")
    fun the_basis_token_is_burned_with_reason(dataTable: DataTable) {
        val rows: List<Map<String, String>> = dataTable.asMaps()
        rows.forEach {
            val basisToken =
                findBasisTokenByOriginatorAndContract(testContext.originatorId, Integer.parseInt(it.get("contractId")))
            val reason = it.get("reason").toString()

            val burnReasonStateData = RestAssured.given()
                .header(Header("Authorization", "Bearer " + testContext.accessToken))
                .`when`()
                .get(testContext.apiUrl + "/basisTokens/burnreason?tokenId=${basisToken!!.ledgerId}")
                .then()
                .statusCode(200).extract().body().`as`(BurnReasonStateDto::class.java)
            Assert.assertTrue(burnReasonStateData.burnReason == reason)
        }
    }

    @When("the early repayment states should be as follows")
    fun check_early_repayments(dataTable: DataTable) {
        val rows: List<Map<String, String>> = dataTable.asMaps()
        rows.forEach {
            val basisToken =
                findBasisTokenByOriginatorAndContract(testContext.originatorId, Integer.parseInt(it.get("contractId")))

            val numScheduled = Integer(it.get("numScheduled"))
            val amount = it.get("amount")!!.toDouble()

            val payments =
                findPayments(basisToken!!.ledgerId!!, PaymentStatus.EARLY_REPAYMENT, PaymentState.PROCESSING)
            Assert.assertEquals(numScheduled, payments.size)
        }
    }


    @When("the default states should be as follows")
    fun check_default_payments(dataTable: DataTable) {
        val rows: List<Map<String, String>> = dataTable.asMaps()
        rows.forEach {
            val basisToken =
                findBasisTokenByOriginatorAndContract(testContext.originatorId, Integer.parseInt(it.get("contractId")))

            val numScheduled = Integer(it.get("numScheduled"))
            val amount = it.get("amount")!!.toDouble()

            val payments =
                findPayments(basisToken!!.ledgerId!!, PaymentStatus.DEFAULT_PAYMENT, PaymentState.PROCESSING)
            Assert.assertEquals(numScheduled, payments.size)
        }
    }

    @And("wait for basis tokens to be processed")
    fun wait_for_basis_tokens_to_be_processed() {
        while (getBasisTokensForUpload(testContext.basisTokenUploadFile).filter { it.status == Status.NonStarted }.size > 0) {
            loginStepDefinitions.the_refresh_token_can_be_used_to_get_another_access_token()
            Thread.sleep(3000)
        }
    }

    fun findPayments(tokenId: String, type: PaymentStatus, state: PaymentState) =
        RestAssured.given()
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/payments?tokenId=${UUID.fromString(tokenId)}&type=${type}&state=${state}")
            .then()
            .statusCode(200).extract().body().`as`(Array<PaymentDto>::class.java)

    fun findPendingPayments(tokenId: String, state: PaymentState) =
        RestAssured.given()
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/payments?tokenId=${UUID.fromString(tokenId)}&state=${state}")
            .then()
            .statusCode(200).extract().body().`as`(Array<PaymentDto>::class.java)

    @When("the following monthly monthly payments cannot be uploaded")
    fun a_monthly_basis_token_update_report_cannot_be_uploaded(dataTable: DataTable) {
        val rows: List<Map<String, String>> = dataTable.asMaps()
        var fileName = "basisTokens-" + Random().nextInt().absoluteValue + ".csv"
        println("Writing file $fileName")
        csvWriter().open(fileName) {
            writeRow(
                asList(
                    "S012A",
                    "SAOBARTEIN",
                    "S003",
                    "AAVNAME",
                    "AANAME1",
                    "AANAME2",
                    "AANAME3",
                    "AASTRASSE",
                    "AAORT",
                    "AAPLZ",
                    "AALAKENNZ",
                    "AASTID",
                    "AAUSTID",
                    "AACREFFNR",
                    "AAPDN",
                    "AACRFIDXN",
                    "AACRFIDXD",
                    "ANNUMMER",
                    "AAHRART",
                    "AAHRNR",
                    "S005",
                    "S428A",
                    "S429",
                    "INMIET",
                    "AE",
                    "VB",
                    "MATURITY",
                    "ISSUANCE",
                    "URSPFORDER",
                    "S402",
                    "LVWRUNG",
                    "S401A",
                    "S515",
                    "FORDERUNG",
                    "S498",
                    "S570",
                    "S013",
                    "S408",
                    "S008LONG",
                    "S424",
                    "S422",
                    "S420A",
                    "S435",
                    "FAKTOR"
                )
            )
            rows.forEach {
                writeRow(
                    asList(
                        testContext.originatorId,
                        "Leasing",
                        UUID.randomUUID(),
                        "John",
                        "Doe",
                        "",
                        "",
                        "123 High St",
                        "London",
                        "W1",
                        "UK",
                        "001",
                        "001",
                        "001",
                        "1",
                        it.get("crefoScore"),
                        "01.01.2020",
                        "99990",
                        "GmBH",
                        "001",
                        it.get("contractId"),
                        "1",
                        PaymentMethod.L,
                        "01.01.2022",
                        "01.01.2022",
                        it.get("contractStartDate"),
                        it.get("contractEndDate"),
                        it.get("contractStartDate"),
                        "1000.00",
                        "24",
                        "EUR",
                        "Lease",
                        "24",
                        "1000.00",
                        "1",
                        "0",
                        "Bike",
                        "Bike",
                        "001",
                        it.get("purchasePrice"),
                        it.get("residualValue"),
                        "10.0",
                        "10.0",
                        "101"
                    )
                )
            }
        }
        val response = upload_token_file(File(fileName))
        logger.info("Monthly upload report API status " + response.statusCode)
        Assert.assertTrue(response.statusCode == 403)
    }

    @When("the monthly report upload with below contractId fails")
    fun the_monthly_report_upload_fails(dataTable: DataTable) {
        val rows: List<Map<String, String>> = dataTable.asMaps()
        rows.forEach {
            val basisToken =
                findBasisTokenByOriginatorAndContract(testContext.originatorId, Integer.parseInt(it.get("contractId")))
            Assert.assertTrue(basisToken == null)
        }
    }

    @When("the payment status should be as below")
    fun check_basis_tokens_payment__status(dataTable: DataTable) {
        val rows: List<Map<String, String>> = dataTable.asMaps()
        rows.forEach {
            val basisToken =
                findBasisTokenByOriginatorAndContract(testContext.originatorId, Integer.parseInt(it.get("contractId")))
            println("basistoken from ledger is " + basisToken)
            val basisTokenState = RestAssured.given()
                .header(Header("Authorization", "Bearer " + testContext.accessToken))
                .`when`()
                .get(testContext.apiUrl + "/basisTokens/state?ledgerId=${basisToken!!.ledgerId}")
                .then()
                .statusCode(200).extract().body().`as`(BasisTokenStateDto::class.java)
            assertTrue(basisTokenState.paymentStateStatus == PaymentStateStatus.valueOf(it.get("paymentStateStatus").toString()))
        }
    }

    @When("check that there is at least one aborted basis token")
    fun check_aborted_token() {
        val basisTokens = getBasisTokensForUpload(testContext.basisTokenUploadFile)
        Assert.assertTrue(
            basisTokens
                .filter { it.status == Status.Aborted }
                .count() >= 1
        )
    }
}