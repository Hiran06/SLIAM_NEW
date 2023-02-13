package com.r3.manawan.cordapp

import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.AssetType
import com.r3.manawan.cordapp.states.BasisToken
import com.r3.manawan.cordapp.states.BasisTokenData
import com.r3.manawan.cordapp.states.BasisTokenStatus
import com.r3.manawan.cordapp.states.Currencies.Companion.EUR
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.ManawanTokenData
import com.r3.manawan.cordapp.states.Payment
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.util.Currency
import java.util.UUID
import net.corda.core.contracts.Amount
import net.corda.core.identity.AbstractParty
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
    var status: BasisTokenStatus = BasisTokenStatus.CREATED,
    val businessType: String = "FinTech",
    val companyName: String = "N/A",
    val customerId: UUID = UUID.randomUUID(),
    val customerIndustryCode: String = "FT",
    val customerCrefoScore: Int = 300,
    val assetId: UUID = UUID.randomUUID(),
    val assetPurchasePrice: Amount<Currency> = Amount.fromDecimal(BigDecimal(3910.04), EUR, RoundingMode.HALF_UP),
    val assetPurchaseCurrency: String = "EUR",
    val contractStartDate: LocalDate = LocalDate.now(),
    var termMonths: Int = 36,
    val contractType: String = "Lease",
    val residualValue: Amount<Currency> = Amount.fromDecimal(BigDecimal(391), EUR, RoundingMode.HALF_UP),
    val monthlyRate: Amount<Currency> = Amount.fromDecimal(BigDecimal(121.21), EUR, RoundingMode.HALF_UP),
    val monthlyInsuranceRate: Amount<Currency> = Amount.fromDecimal(BigDecimal(15.9), EUR, RoundingMode.HALF_UP),
    val leasingFactor: BigDecimal = BigDecimal(3.1)
) {

    fun withId(id: UUID): BasisTokenBuilder {
        this.id = id
        return this
    }

    fun withStatus(status: BasisTokenStatus): BasisTokenBuilder {
        this.status = status
        return this
    }

    fun withTermMonths(termMonths: Int): BasisTokenBuilder {
        this.termMonths = termMonths
        return this
    }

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

data class PaymentStateBuilder(
    val receiver: AbstractParty,
    val manawan: AbstractParty,
    val id: UUID = UUID.randomUUID(),
    val state: PaymentState = PaymentState.SCHEDULED,
    val type: PaymentStatus = PaymentStatus.LEASING_PAYMENT,
    val tokenId: UUID = UUID.randomUUID(),
    val fromAccount: UUID = UUID.randomUUID(),
    val toAccount: UUID = UUID.randomUUID(),
    val scheduledDate: LocalDate = LocalDate.now(),
    val scheduledAmount: Double = 0.0,
    val paidDate: LocalDate? = null,
    val paidAmount: Double = 0.0,
    val confirmedByUsername: String? = null,
    val createdDate: LocalDate = LocalDate.now(),
    val updatedDate: LocalDate = LocalDate.now()
) {
    fun build(): Payment {
        return Payment(
            receiver,
            manawan,
            id,
            state,
            type,
            tokenId,
            fromAccount,
            toAccount,
            scheduledDate,
            scheduledAmount,
            paidDate,
            paidAmount,
            confirmedByUsername,
            createdDate,
            updatedDate
        )
    }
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