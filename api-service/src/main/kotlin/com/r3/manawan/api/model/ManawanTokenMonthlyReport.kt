package com.r3.manawan.api.model

import java.io.Serializable
import java.time.LocalDate
import javax.persistence.CascadeType
import javax.persistence.Column
import javax.persistence.Embeddable
import javax.persistence.EmbeddedId
import javax.persistence.Entity
import javax.persistence.FetchType
import javax.persistence.OneToMany
import javax.persistence.Table

@Entity
@Table(name = "manawan_monthly_report")
data class ManawanTokenMonthlyReport(

    @EmbeddedId
    val manawanTokenMonthlyReportKey: ManawanTokenMonthlyReportKey,

    @Column(name = "investor_name")
    val investorName: String,

    @Column(name = "weighted_crefo_score")
    val weightedCrefoScore: Double,

    @Column(name = "number_basis_tokens")
    val numberBasisTokens: Int,

    @Column(name = "total_basis_tokens")
    val totalBasisTokens: Int,

    @Column(name = "notional_value")
    val notionalValue: Double?,

    @Column(name = "leasing_payments_sum")
    val leasingSum: Double,

    @Column(name = "coupon_amount")
    val couponAmount: Double?,

    @Column(name = "cash_flow")
    val cashFlow: Double,

    @Column(name = "amortisation_payments_amount")
    val amortisationPaymentsAmount: Double,

    @Column(name = "early_payments_amount")
    val earlyPaymentsAmount: Double,

    @Column(name = "default_payments_amount")
    val defaultPaymentsAmount: Double,

    @Column(name = "cash_value")
    val cashValue: Double?,

    @Column(name = "residual_value")
    val residualValue: Double,

    @Column(name = "outstanding_claims_value")
    val outstandingClaimsValue: Double,

    @Column(name = "initial_setup_fee")
    val initialSetupFee: Double,

    @Column(name = "running_fee")
    val runningFee: Double,

    @Column(name = "late_payments_bts")
    val latePaymentsBTs: Int,

    @Column(name = "default_bts_burned")
    val defaultBTsBurned: Int,

    @Column(name = "early_bts_burned")
    val earlyBTsBurned: Int,

    @Column(name = "residual_value_payment")
    val residualValuePayment: Int,

    @OneToMany(
        targetEntity = ManawanTokenIndustryConcentration::class,
        mappedBy = "monthlyReport",
        cascade = [CascadeType.PERSIST, CascadeType.MERGE],
        fetch = FetchType.LAZY,
        orphanRemoval = true
    )
    @Column(name = "industry_concentration")
    val industryConcentration: List<ManawanTokenIndustryConcentration>? = mutableListOf(),

    @OneToMany(
        targetEntity = ManawanTokenCompanyConcentration::class,
        mappedBy = "monthlyReport",
        cascade = [CascadeType.PERSIST, CascadeType.MERGE],
        fetch = FetchType.LAZY,
        orphanRemoval = true
    )
    @Column(name = "company_concentration")
    val companyConcentration: List<ManawanTokenCompanyConcentration>? = mutableListOf()
) {
    fun calculateClaimsResidualValue() = outstandingClaimsValue + residualValue

    fun sumLeasingDefaultEarlyPayments(): Double = leasingSum + defaultPaymentsAmount + earlyPaymentsAmount
}

@Embeddable
class ManawanTokenMonthlyReportKey(
   @Column(name = "id")
   val id: String,

   @Column(name = "date")
   val date: LocalDate
) : Serializable
