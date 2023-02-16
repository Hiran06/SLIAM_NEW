package com.r3.ncr.cordapp

import com.r3.ncr.cordapp.states.ApprovalStatus
import com.r3.ncr.cordapp.states.AssetType
import com.r3.ncr.cordapp.states.ManawanTokenData
import com.r3.ncr.cordapp.states.NcrToken
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import net.corda.core.identity.Party

data class BasisTokenDataBuilder(
    val originatorId: UUID = UUID.randomUUID(),
    val businessType: String = "FinTech",
    val companyName: String = "N/A",
    val customerId: UUID = UUID.randomUUID(),
    val customerIndustryCode: String = "FT",
    val customerCrefoScore: Int = 300,
    val assetId: UUID = UUID.randomUUID(),
    val assetPurchasePrice: BigDecimal = BigDecimal(3910.04),
    val assetPurchaseCurrency: String = "EUR",
    val contractStartDate: LocalDate = LocalDate.now(),
    val termMonths: Int = 36,
    val contractType: String = "Lease",
    val residualValue: BigDecimal = BigDecimal(391),
    val monthlyRate: BigDecimal = BigDecimal(121.21),
    val monthlyInsuranceRate: BigDecimal = BigDecimal(15.9),
    val leasingFactor: BigDecimal = BigDecimal(3.1)
) {

    fun withCustomerCrefoScore(score: Int): BasisTokenDataBuilder {
        return copy(customerCrefoScore = score)
    }

    fun withAssetPurchasePrice(price: BigDecimal): BasisTokenDataBuilder {
        return copy(assetPurchasePrice = price)
    }

    fun withOriginator(originatorId: UUID): BasisTokenDataBuilder {
        return copy(originatorId = originatorId)
    }

//    fun withIsVIP(isVIP: Int) = copy(isVIP = isVIP)

//    fun withTermMonths(months: Int) = copy(termMonths = isVIP)

}

data class ManawanTokenDataBuilder(
    var investorName: String = "Investor",
    var startDate: LocalDate = LocalDate.now().minusMonths(1),
    var crefoLowerBound: Int = 99,
    var crefoUpperBound: Int = 399,
    var companyMaxConcentrationPercent: Int = 5,
    var industryMaxConcentrationPercent: Int = 5,
    var plannedNominal: Int = 100000,
    var rampUpPeriod: Int = 6,
    var nominalCouponPercent: Int = 2,
    var couponPaymentFrequencyMonths: Int = 1,
    var creditRating: String = "AA",
    var esgRating: String = "BB",
    var createdBy: String = "Mr Manawan",
    var assetType: AssetType = AssetType.LEASING_BIKES,
    var tokenName: String = "Manawan Token #1",
    var assetResidualValuePercent: Int = 10,
    var originatorNames: List<String> = listOf("Hofmann Leasing"),
    var discountPercent: Double = 6.00,
    var maxLeasingPeriod: Int = 36,
    var couponPaymentOffset: Int = 1,
    var upfrontFeePercent: Double = 0.20,
    var runningFeePercent: Double = 0.02,
    var cashPayoutPercent: Double = 100.0,
    var maxAverageCrefoScore: Int = 250,
    val notionalValue: Double? = null
) {

    fun withCustomerCrefoScoreBand(lower: Int, upper: Int): ManawanTokenDataBuilder {
        return copy(crefoLowerBound = lower, crefoUpperBound = upper)
    }

    fun withCustomStartDateAndRampUpPeriod(startDate: LocalDate, rampUpPeriod: Int): ManawanTokenDataBuilder {
        return copy(startDate = startDate, rampUpPeriod = rampUpPeriod)
    }

    fun build(): ManawanTokenData {
        return ManawanTokenData(
            investorName,
            startDate,
            crefoLowerBound,
            crefoUpperBound,
            companyMaxConcentrationPercent,
            industryMaxConcentrationPercent,
            plannedNominal,
            rampUpPeriod,
            nominalCouponPercent.toDouble(),
            couponPaymentFrequencyMonths,
            creditRating,
            esgRating,
            createdBy,
            assetType,
            tokenName,
            assetResidualValuePercent,
            originatorNames,
            discountPercent,
            maxLeasingPeriod,
            couponPaymentOffset,
            upfrontFeePercent,
            runningFeePercent,
            cashPayoutPercent,
            maxAverageCrefoScore,
            notionalValue
        )
    }
}

data class ManawanTokenBuilder(
    var investor: Party,
    var manawan: Party,
    var id: UUID = UUID.randomUUID(),
    var investorName: String = "Investor",
    var startDate: LocalDate = LocalDate.parse("2022-01-01"),
    var crefoLowerBound: Int = 99,
    var crefoUpperBound: Int = 399,
    var companyMaxConcentrationPercent: Int = 5,
    var industryMaxConcentrationPercent: Int = 5,
    var plannedNominal: Int = 100000,
    var rampUpPeriod: Int = 6,
    var nominalCouponPercent: Int = 2,
    var couponPaymentFrequencyMonths: Int = 1,
    var approvalStatus: ApprovalStatus = ApprovalStatus.UNAPPROVED,
    var creditRating: String = "AA",
    var esgRating: String = "BB",
    var createdBy: String = "Mr Manawan",
    var approvedBy: String? = null,
    var approvedDate: LocalDate? = null,
    var assetType: AssetType = AssetType.LEASING_BIKES,
    var tokenName: String = "Manawan Token #1",
    var assetResidualValuePercent: Int = 10,
    var originatorNames: List<String> = listOf("Hofmann Leasing"),
    var discountPercent: Double = 6.00,
    var maxLeasingPeriod: Int = 36,
    var couponPaymentOffset: Int = 1,
    var upfrontFeePercent: Double = 0.20,
    var runningFeePercent: Double = 0.02,
    var cashPayoutPercent: Double = 100.0,
    var maxAverageCrefoScore: Int = 250,
    var notionalValue: Double? = null
) {

    fun withId(id: UUID): ManawanTokenBuilder {
        this.id = id
        return this
    }

    fun withInvestorName(name: String): ManawanTokenBuilder {
        this.investorName = name
        return this
    }

    fun withStartDate(startDate: LocalDate): ManawanTokenBuilder {
        this.startDate = startDate
        return this
    }

    fun withCreditRating(creditRating: String): ManawanTokenBuilder {
        this.creditRating = creditRating
        return this
    }

    fun withEsgRating(esgRating: String): ManawanTokenBuilder {
        this.esgRating = esgRating
        return this
    }

    fun withApproval(approvalStatus: ApprovalStatus, approver: String, approvedDate: LocalDate): ManawanTokenBuilder {
        this.approvalStatus = approvalStatus
        this.approvedBy = approver
        this.approvedDate = approvedDate
        return this
    }

    fun build(): NcrToken {
        return NcrToken (
            investor = investor,
            manawan = manawan,
            id = id,
            investorName = investorName,
            startDate = startDate,
            crefoLowerBound = crefoLowerBound,
            crefoUpperBound = crefoUpperBound,
            companyMaxConcentrationPercent = companyMaxConcentrationPercent,
            industryMaxConcentrationPercent = industryMaxConcentrationPercent,
            plannedNominal = plannedNominal,
            rampUpPeriod = rampUpPeriod,
            nominalCouponPercent = nominalCouponPercent.toDouble(),
            couponPaymentFrequencyMonths = couponPaymentFrequencyMonths,
            approvalStatus = approvalStatus,
            creditRating = creditRating,
            esgRating = esgRating,
            createdBy = createdBy,
            createdDate = LocalDate.now(),
            approvedBy = approvedBy,
            approvedDate = approvedDate,
            assetType = assetType,
            tokenName = tokenName,
            assetResidualValuePercent = assetResidualValuePercent,
            originatorNames = originatorNames,
            discountPercent = discountPercent,
            maxLeasingPeriod = maxLeasingPeriod,
            couponPaymentOffset = couponPaymentOffset,
            upfrontFeePercent = upfrontFeePercent,
            runningFeePercent = runningFeePercent,
            cashPayoutPercent = cashPayoutPercent,
            maxAverageCrefoScore = maxAverageCrefoScore,
            notionalValue = notionalValue
        )
    }
}