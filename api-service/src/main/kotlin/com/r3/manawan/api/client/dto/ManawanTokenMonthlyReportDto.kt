package com.r3.manawan.api.client.dto

import com.r3.manawan.api.model.ManawanTokenCompanyConcentration
import com.r3.manawan.api.model.ManawanTokenIndustryConcentration
import com.r3.manawan.api.model.ManawanTokenMonthlyReport
import java.time.LocalDate

class ManawanTokenMonthlyReportDto(
    val date: LocalDate,
    val notional: Int,
    val coupon: Int,
    val amortisation: Int,
    val residualValuePayment: Int, // end lifetime
    val paymentForResidualClaimReceived: Int, // early payment
    val paymentForLossReceived: Int, // default payment
    val cashInToken: Int,
    val initialSetupFee: Int,
    val runningFee: Int,
    val cashFlowInvestor: Int,
    val bikesAdded: Int,
    val totalBikesInToken: Int,
    val outstandingClaimValueWithoutResidual: Int,
    val totalResidualValue: Int,
    val totalOutstandingClaim: Int,
    val leasePaymentsReceived: Int,
    val leasePmntsInsurancePmntsRecoveryPmnts: Int,
    val weightedCrefoScore: Int,
    val industryConcentration: List<ManawanTokenIndustryConcentration>,
    val companyConcentration: List<ManawanTokenCompanyConcentration>
)

fun ManawanTokenMonthlyReport.convertToDto(): ManawanTokenMonthlyReportDto =
    ManawanTokenMonthlyReportDto(
        date = manawanTokenMonthlyReportKey.date,
        notional = notionalValue?.toInt() ?: 0,
        coupon = couponAmount?.toInt() ?: 0,
        amortisation = amortisationPaymentsAmount.toInt(),
        residualValuePayment = residualValuePayment,
        paymentForResidualClaimReceived = earlyPaymentsAmount.toInt(),
        paymentForLossReceived = defaultPaymentsAmount.toInt(),
        cashInToken = cashValue?.toInt() ?: 0,
        initialSetupFee = initialSetupFee.toInt(),
        runningFee = runningFee.toInt(),
        cashFlowInvestor = cashFlow.toInt(),
        bikesAdded = numberBasisTokens,
        totalBikesInToken = totalBasisTokens,
        outstandingClaimValueWithoutResidual = outstandingClaimsValue.toInt(),
        totalResidualValue = residualValue.toInt(),
        totalOutstandingClaim = calculateClaimsResidualValue().toInt(),
        leasePaymentsReceived = leasingSum.toInt(),
        leasePmntsInsurancePmntsRecoveryPmnts = sumLeasingDefaultEarlyPayments().toInt(),
        weightedCrefoScore = weightedCrefoScore.toInt(),
        industryConcentration = industryConcentration ?: emptyList(),
        companyConcentration = companyConcentration ?: emptyList()
    )