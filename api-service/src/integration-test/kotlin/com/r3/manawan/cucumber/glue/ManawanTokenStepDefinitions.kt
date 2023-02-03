package com.r3.manawan.cucumber.glue

import com.r3.manawan.api.client.dto.ManawanTokenDto
import com.r3.manawan.api.client.dto.PaymentDto
import com.r3.manawan.api.client.dto.TokenRatingDto
import com.r3.manawan.api.dto.ConfirmPaymentDto
import com.r3.manawan.api.dto.CreateInvestmentPaymentDto
import com.r3.manawan.api.dto.CreateInvestmentPaymentsDto
import com.r3.manawan.cordapp.states.AssetType
import com.r3.manawan.cordapp.states.PaymentStatus
import com.r3.manawan.cucumber.TestContext
import io.cucumber.datatable.*
import io.cucumber.java.en.And
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.restassured.RestAssured
import io.restassured.http.ContentType
import io.restassured.http.Header
import io.restassured.response.Response
import java.time.LocalDate
import java.util.UUID
import org.junit.Assert
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired

class ManawanTokenStepDefinitions {

    val logger: Logger = LoggerFactory.getLogger("ManawanTokenStepDefinitions")

    @Autowired
    lateinit var testContext: TestContext

    private fun checkPaymentIds(paymentsList: MutableList<String>) : Boolean {

        return (paymentsList.contains(testContext.manawanToken1.toString()) && paymentsList.contains(testContext.manawanToken2.toString()))
    }

    private fun createManawanToken(startDate: LocalDate? = null, crefoLowerBound: Int? = null, crefoUpperBound: Int? = null ) : ManawanTokenDto {
        return ManawanTokenDto(
            id = null,
            investorName = testContext.investorName,
            startDate = startDate ?: LocalDate.now(),
            crefoLowerBound = crefoLowerBound ?: 100,
            crefoUpperBound = crefoUpperBound ?: 1000,
            companyMaxConcentrationPercent = 50,
            industryMaxConcentrationPercent = 100,
            plannedNominal = 100,
            rampUpPeriod = 3,
            nominalCouponPercent = 50.0,
            couponPaymentFrequencyMonths = 1,
            rating = TokenRatingDto("AA", "BB"),
            createdBy = "Mr Manawan",
            createdDate = LocalDate.now(),
            assetType = AssetType.LEASING_BIKES.toString(),
            tokenName = "Manawan Token #1",
            assetResidualValuePercent = 10,
            originatorNames = listOf("Hofmann Leasing"),
            discountPercent = 6.00,
            maxLeasingPeriod = 36,
            couponPaymentOffset = 1,
            upfrontFeePercent = 0.20,
            runningFeePercent = 0.02,
            cashPayoutPercent = 100.0,
            maxAverageCrefoScore = 250
         )
    }

    private fun create_payments(token: UUID, paymentType: PaymentStatus = PaymentStatus.INVESTMENT_PAYMENT): Response {
        return RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .body(
                CreateInvestmentPaymentsDto(
                    payments = listOf(
                        CreateInvestmentPaymentDto(
                            type = paymentType,
                            tokenId = token,
                            fromAccount = testContext.investorId,
                            scheduledDate = LocalDate.now(),
                            scheduledAmount = 15000.0
                        )
                    )
                )
            )
            .post(testContext.apiUrl + "/payments")
    }

    @Given("a manawan token is created")
    @When("create a manawan token")
    fun a_manawan_token_is_created() {
        val response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .body(createManawanToken())
            .`when`()
            .post(testContext.apiUrl + "/manawanTokens")
        testContext.response = response
        if (response.statusCode == 200)
            testContext.manawanToken = response.then().extract().body().`as`(UUID::class.java)
    }

    @Given("the following manawan token is created")
    @When("create a manawan token with start date, lowerCrefo and upperCrefo")
    fun the_following_manawan_token_is_created(dataTable: DataTable) {
        val rows: List<Map<String, String>> = dataTable.asMaps()
        rows.forEach {
            val lowerCrefo = Integer(it.get("lowerCrefo")).toInt()
            val upperCrefo = it.get("upperCrefo")!!.toInt()
            val startDate = if (!it.get("startDate").isNullOrBlank()) LocalDate.parse(it.get("startDate")) else LocalDate.now()

            val response = RestAssured
                .given()
                .contentType(ContentType.JSON)
                .header(Header("Authorization", "Bearer " + testContext.accessToken))
                .body(createManawanToken(startDate = startDate, crefoLowerBound = lowerCrefo, crefoUpperBound = upperCrefo))
                .`when`()
                .post(testContext.apiUrl + "/manawanTokens")
            testContext.response = response
            if (response.statusCode == 200)
                testContext.manawanToken = response.then().extract().body().`as`(UUID::class.java)
        }
    }

    @Given("a manawan token is created with start date {string}")
    @When("create a manawan token with start date")
    fun a_manawan_token_is_created_with_start_date(date: String) {
        val response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .body(createManawanToken(LocalDate.parse(date)))
            .`when`()
            .post(testContext.apiUrl + "/manawanTokens")
        testContext.response = response
        if (response.statusCode == 200)
            testContext.manawanToken = response.then().extract().body().`as`(UUID::class.java)
    }


    @And("an investment schedule is created")
    fun create_investment_schedule() {
        val response = create_payments(testContext.manawanToken)!!
        Assert.assertTrue(response.statusCode == 200)
        testContext.response = response
        testContext.payment =  response.then().extract().body().`as`(Array<UUID>::class.java).firstOrNull()!!
    }

    @And("a coupon payment is created")
    fun create_coupon_payment() {
        val response = create_payments(testContext.manawanToken, PaymentStatus.COUPON_PAYMENT)!!
        Assert.assertTrue(response.statusCode == 200)
        testContext.response = response
        testContext.payment =  response.then().extract().body().`as`(Array<UUID>::class.java).firstOrNull()!!
    }

    @And("a investment release payment is created")
    fun create_investment_release_payment() {
        val response = create_payments(testContext.manawanToken, PaymentStatus.INVESTMENT_RELEASE)!!
        Assert.assertTrue(response.statusCode == 200)
        testContext.response = response
        testContext.payment =  response.then().extract().body().`as`(Array<UUID>::class.java).firstOrNull()!!
    }

    @And("a payment of type {string} is approved with status {string}")
    fun approve_payment(paymentType: String, status: String) {
        var expectedCode: Int = 0
        when(status) {
            "success" -> expectedCode = 200
            "failed"  -> expectedCode = 403
        }
        val response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .body(
                ConfirmPaymentDto(
                    LocalDate.now().plusMonths(1),// TODO: needs to be passed as an argument or ...
                    15000.0,
                    0
                )
            )
            .post(testContext.apiUrl + "/payments/" + testContext.payment + "/confirm")
        Assert.assertTrue(response.statusCode == expectedCode)
    }

    @And("an investment schedule cannot be created")
    fun create_investment_schedule_fails() {
        val response = create_payments(testContext.manawanToken)!!
        Assert.assertTrue(response.statusCode == 403)
    }

    @And("payments are created for each token")
    fun payments_are_created_for_each_token() {
        create_payments(testContext.manawanToken1)
        create_payments(testContext.manawanToken2)
    }

    @When("multiple GT are created")
    fun two_manawan_tokens_are_created() {
        val response1 = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .body(createManawanToken())
            .`when`()
            .post(testContext.apiUrl + "/manawanTokens")
        testContext.response = response1
        if (response1.statusCode == 200)
            testContext.manawanToken1 = response1.then().extract().body().`as`(UUID::class.java)
        val response2 = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .body(createManawanToken())
            .`when`()
            .post(testContext.apiUrl + "/manawanTokens")
        testContext.response = response2
        if (response2.statusCode == 200)
            testContext.manawanToken2 = response2.then().extract().body().`as`(UUID::class.java)
    }

    @Then("payments can be confirmed")
    fun approve_payments_succeeds() {
        val response = approve_payments(testContext.payment)
        Assert.assertTrue(response.statusCode == 200)
    }

    @Then("payment confirmation is not allowed")
    fun approve_payments_not_allowed() {
        val response = approve_payments(testContext.payment)
        Assert.assertTrue(response.statusCode == 403)
    }

    fun approve_payments(paymentId: UUID): Response {
        return RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .body(ConfirmPaymentDto(
                paidDate = LocalDate.now(),
                paidAmount = 10000.0,
                paymentLateDays = 0
            )
            )
            .post(testContext.apiUrl + "/payments/" + paymentId + "/confirm")
    }

    @Then("a scheduled upfront fee payment exists for the token")
    fun check_platform_fee_payment() {
        val response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/payments?tokenId=${testContext.manawanToken}&type=PLATFORM_FEE_UPFRONT")
        val payments: List<String> = response.jsonPath().getList<String>("tokenId")
        Assert.assertTrue(payments.contains(testContext.manawanToken.toString()))
        testContext.payment = UUID.fromString(response.jsonPath().getList<String>("id").single())
    }

    @Then("{int} payments of type {string} exist for the token")
    fun check_payments(numPayments: Int, paymentType: String) {
        Thread.sleep(15000)
        val payments = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/payments?tokenId=${testContext.manawanToken}&type=$paymentType")
            .then().extract().body().`as`(Array<PaymentDto>::class.java)
        Assert.assertTrue(payments.size == numPayments)
        testContext.payment = payments.first().id
    }

    @Then("{int} payments of type {string} and state {string} exist for the token")
    fun check_payments(numPayments: Int, paymentType: String, state: String) {
        val payments = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/payments?tokenId=${testContext.manawanToken}&type=$paymentType&state=$state")
            .then().extract().body().`as`(Array<PaymentDto>::class.java)
        Assert.assertTrue(payments.size == numPayments)
        testContext.payment = payments.first().id
    }

    @Then("{int} payments of type {string} are visible for the investor")
    fun check_payments_for_investor(numPayments: Int, paymentType: String) {
        val payments = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/payments?fromAccountId=${testContext.investorId}&type=$paymentType")
            .then().extract().body().`as`(Array<PaymentDto>::class.java)
        Assert.assertTrue(payments.size == numPayments)
    }

    @And("payment is confirmed")
    fun confirmPayments() {
        RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .body(ConfirmPaymentDto(
                paidDate = LocalDate.now(),
                paidAmount = 100.0,
                paymentLateDays = 0
                )
            )
            .`when`()
            .post(testContext.apiUrl + "/payments/${testContext.payment}/confirm")
    }

    @Then("only investors payments are listed")
    fun list_payments_partially() {

        val response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .post(testContext.apiUrl + "/payments")


    }

    @Then("the manawan token is present in the list of manawan tokens")
    fun the_manawan_token_is_present_in_the_list_of_manawan_tokens() {
        val manawanTokens = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/manawanTokens").jsonPath().getList<String>("id")
        Assert.assertTrue(manawanTokens.contains(testContext.manawanToken.toString()))
    }

    @Then("the manawan token state is {string}")
    fun the_manawan_token_state_is(state: String?) {
        val approvalStatus = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/manawanTokens/${testContext.manawanToken}").jsonPath()
            .getString("approvalStatus")
        Assert.assertEquals(state, approvalStatus)
    }

    @Then("no payments are listed")
    fun list_payments_fails() {
        testContext.response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/payments?tokenId=${testContext.manawanToken}")

        Assert.assertTrue(testContext.response.statusCode == 403)
    }

    @When("the manawan token is approved")
    @And("the manawan token can be approved")
    fun the_manawan_token_is_approved() {
        logger.info("Approving manawan token with id ${testContext.manawanToken}")
        logger.info("Approving manawan Jwt token with id ${testContext.accessToken}")
        testContext.response = approve_token()
        assertTrue(testContext.response.statusCode == 200)
    }

    @When("the manawan token cannot be approved")
    fun the_manawan_token_is_not_approved() {
        logger.info("Approving manawan token with id ${testContext.manawanToken}")
        logger.info("Approving manawan Jwt token with id ${testContext.accessToken}")
        testContext.response = approve_token()
        assertTrue(testContext.response.statusCode != 200)
    }

    private fun approve_token() = RestAssured
        .given()
        .contentType(ContentType.JSON)
        .header(Header("Authorization", "Bearer " + testContext.accessToken))
        .`when`()
        .put(testContext.apiUrl + "/manawanTokens/" + testContext.manawanToken + "/approve")

    @When("create a manawan token with nonexistent investor")
    fun create_a_manawan_token_with_nonexistent_investor() {
        testContext.response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .body(
                ManawanTokenDto(
                    id = null,
                    investorName = "I am not exiting",
                    startDate = LocalDate.now(),
                    crefoLowerBound = 100,
                    crefoUpperBound = 1000,
                    companyMaxConcentrationPercent = 50,
                    industryMaxConcentrationPercent = 100,
                    plannedNominal = 100,
                    rampUpPeriod = 100,
                    nominalCouponPercent = 50.0,
                    couponPaymentFrequencyMonths = 12,
                    rating = TokenRatingDto("AA", "BB"),
                    createdBy = "Mr Manawan",
                    createdDate = LocalDate.now(),
                    assetType = AssetType.LEASING_BIKES.toString(),
                    tokenName = "Manawan Token #1",
                    assetResidualValuePercent = 10,
                    originatorNames = listOf("Hofmann Leasing"),
                    discountPercent = 6.00,
                    maxLeasingPeriod = 36,
                    couponPaymentOffset = 1,
                    upfrontFeePercent = 0.20,
                    runningFeePercent = 0.02,
                    cashPayoutPercent = 100.0,
                    maxAverageCrefoScore = 250
                )
            )
            .`when`()
            .post(testContext.apiUrl + "/manawanTokens")
    }

    @When("the manawan token credit rating has been changed")
    fun the_manawan_token_credit_rating_has_been_changed() {
        val testEditRating = TokenRatingDto(
            creditRating = "abc",
            esgRating = "dfg"
        )
        testContext.response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .body(testEditRating)
            .put(testContext.apiUrl + "/manawanTokens/${testContext.manawanToken}/edit-rating")
    }

    @Then("the notional value for {string} month should be {string}")
    fun notional_value_should_be(month: String, notionalValue: String) {
        val value = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/manawanTokens/${testContext.manawanToken}").jsonPath()
            .getDouble("notionalValue")
        assert(value == notionalValue.toDouble())
    }

    @Then("the manawan token residual value is")
    fun the_manawan_token_residual_value_is(dataTable: DataTable) {
        val rows: List<Map<String, String>> = dataTable.asMaps()
        val residualValue = rows.first().get("residualValue")!!.toDouble()

        val response = RestAssured

            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/manawanTokens/${testContext.manawanToken}/residual-value")
            .then().extract().body().asString()

        logger.info("The residual value of manawan token with id ${testContext.manawanToken} is ${response}")
        assertTrue(response.toDouble() == residualValue)
    }

    @Then("created manawan tokens with lowerCrefo score {int} are burned")
    fun `check manawan tokens count`(lowerCrefoScore: Int) {
        val manawanTokens = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/manawanTokens")
            .then().statusCode(200).extract().body().`as`(Array<ManawanTokenDto>::class.java)
            .filter { it.crefoLowerBound == lowerCrefoScore }

        assertEquals(0, manawanTokens.size)
    }

    @And("execute monthly performance report")
    fun `execute monthly performance report`() {
        RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .post(testContext.apiUrl + "/clock/manawan-monthly-performance-report")
            .then().statusCode(200)
    }

    @And("check monthly performance report")
    fun `check monthly performance report`(dataTable: DataTable) {
        val table: List<Map<String, String>> = dataTable.asMaps()
        val weightedCrefoScore = table[0]["weightedCrefoScore"]!!.toDouble()
        val numberBasisTokens = table[0]["numberBasisTokens"]!!.toInt()
        val notionalValue = table[0]["notionalValue"]!!.toDouble()
        val leasingSum = table[0]["leasingSum"]!!.toDouble()
        val couponAmount = table[0]["couponAmount"]!!.toDouble()
        val monthsAdvanced = table[0]["monthsAdvanced"]!!.toLong()
        val cashFlow = table[0]["cashFlow"]!!.toDouble()

        val json = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/manawanTokens/performance-reports/${testContext.manawanToken}/${LocalDate.now().plusMonths(monthsAdvanced)}")
            .jsonPath()

        val actualWeightedCrefoScore = json.getDouble("weightedCrefoScore")
        val actualNumberBasisTokens = json.getInt("numberBasisTokens")
        val actualLeasingSum = json.getDouble("leasingSum")
        val actualCashFlow = json.getDouble("cashFlow")
        assertEquals(weightedCrefoScore, actualWeightedCrefoScore, 0.0)
        assertEquals(numberBasisTokens, actualNumberBasisTokens)
        assertEquals(leasingSum, actualLeasingSum, 0.0)
        assertEquals(cashFlow, actualCashFlow, 0.0)
        if (notionalValue != 0.0) {
            val actualNotionalValue = json.getDouble("notionalValue")
            assertEquals(notionalValue, actualNotionalValue, 0.0)
        }
        if (couponAmount != 0.0) {
            val actualCouponAmount = json.getDouble("couponAmount")
            assertEquals(couponAmount, actualCouponAmount, 0.0)
        }
    }

    @Then("a coupon payment exists for the token")
    fun list_coupon_payments() {
        val response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/payments?tokenId=${testContext.manawanToken}&toAccount=${testContext.investorId}&type=COUPON_PAYMENT")
        val payments: List<String> = response.jsonPath().getList<String>("tokenId")
        assertTrue(payments.size == 1)
        testContext.payment = UUID.fromString(response.jsonPath().getList<String>("id").single())
    }
}