package com.r3.manawan.api.service

import com.r3.manawan.cordapp.states.*
import com.r3.manawan.cordapp.states.Currencies.Companion.EUR
import net.corda.core.identity.Party
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.util.Currency
import java.util.UUID
import net.corda.core.contracts.Amount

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

    fun build(): BasisTokenData {
        return BasisTokenData(
            originatorId, businessType, companyName, customerId.toString(), customerIndustryCode, customerCrefoScore,
            assetId, assetPurchasePrice, assetPurchaseCurrency, contractStartDate, termMonths, contractType,
            residualValue, monthlyRate, monthlyInsuranceRate, leasingFactor
        )
    }
}

data class BasisTokenBuilder(
    var issuer: Party,
    var manawan: Party,
    var id: UUID = UUID.randomUUID(),
    var originatorId: UUID = UUID.randomUUID(),
    val status: BasisTokenStatus = BasisTokenStatus.CREATED,
    val businessType: String = "FinTech",
    val companyName: String = "N/A",
    val customerId: UUID = UUID.randomUUID(),
    val customerIndustryCode: String = "FT",
    val customerCrefoScore: Int = 300,
    val assetId: UUID = UUID.randomUUID(),
    val assetPurchasePrice: Amount<Currency> = Amount.fromDecimal(BigDecimal(3910.04), EUR, RoundingMode.HALF_UP),
    val assetPurchaseCurrency: String = "EUR",
    val contractStartDate: LocalDate = LocalDate.now(),
    val termMonths: Int = 36,
    val contractType: String = "Lease",
    val residualValue: Amount<Currency> = Amount.fromDecimal(BigDecimal(391), EUR, RoundingMode.HALF_UP),
    val monthlyRate: Amount<Currency> = Amount.fromDecimal(BigDecimal(121.21), EUR, RoundingMode.HALF_UP),
    val monthlyInsuranceRate: Amount<Currency> = Amount.fromDecimal(BigDecimal(15.9), EUR, RoundingMode.HALF_UP),
    val leasingFactor: BigDecimal = BigDecimal(3.1)
) {

    fun build(): BasisToken {
        return BasisToken(
            issuer,
            manawan,
            id,
            originatorId,
            "originator",
            status,
            null,
            businessType,
            companyName,
            customerId.toString(),
            customerIndustryCode,
            customerCrefoScore,
            assetId,
            assetPurchasePrice,
            contractStartDate,
            termMonths,
            contractType,
            residualValue,
            monthlyRate,
            monthlyInsuranceRate,
            leasingFactor,
            createdDate = LocalDate.now(),
            updatedDate = LocalDate.now()
        )
    }
}

data class ManawanTokenDataBuilder(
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
    var maxAverageCrefoScore: Int = 250
) {

    fun build(): ManawanTokenData {
        return ManawanTokenData(
            investorName, startDate,
            crefoLowerBound, crefoUpperBound, companyMaxConcentrationPercent,
            industryMaxConcentrationPercent, plannedNominal, rampUpPeriod,
            nominalCouponPercent.toDouble(), couponPaymentFrequencyMonths, creditRating, esgRating, createdBy, assetType,
            tokenName,
            assetResidualValuePercent,
            originatorNames,
            discountPercent,
            maxLeasingPeriod,
            couponPaymentOffset,
            upfrontFeePercent,
            runningFeePercent,
            cashPayoutPercent,
            maxAverageCrefoScore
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
    var createdDate: LocalDate = LocalDate.now(),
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
    var maxAverageCrefoScore: Int = 250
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

    fun withApprovalStatus(approvalStatus: ApprovalStatus): ManawanTokenBuilder {
        this.approvalStatus = approvalStatus
        return this
    }

    fun build(): ManawanToken {
        return ManawanToken(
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
            createdDate = createdDate,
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
            maxAverageCrefoScore = maxAverageCrefoScore
        )
    }
}