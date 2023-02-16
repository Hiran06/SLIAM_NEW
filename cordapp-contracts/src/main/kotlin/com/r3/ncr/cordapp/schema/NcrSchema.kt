package com.r3.ncr.cordapp.schema

import com.r3.ncr.cordapp.states.ApprovalStatus
import com.r3.ncr.cordapp.states.BurnReasons
import java.io.Serializable
import java.time.LocalDate
import java.util.UUID
import java.util.stream.Collectors
import javax.persistence.AttributeConverter
import javax.persistence.Column
import javax.persistence.Convert
import javax.persistence.Converter
import javax.persistence.Entity
import javax.persistence.Table
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState

/**
 * The family of schemas for Ncr.
 */
object NcrSchema

/**
 * A Ncr schema.
 */
object NcrSchemaV1 : MappedSchema(
    schemaFamily = NcrSchema.javaClass,
    version = 1,
    mappedTypes = listOf(
        PersistentNcrToken::class.java,
        PersistentBurnReason::class.java
    )
) {

    override val migrationResource: String?
        get() = "ncr.changelog-master"

    @Entity
    @Table(name = "ncr_TOKENS")
    class PersistentNcrToken(
        @Column(name = "ID")
        val uuid: UUID,

        @Column(name = "INVESTOR_NAME")
        val investorName: String,

        @Column(name = "START_DATE")
        val startDate: LocalDate,

        @Column(name = "CREFO_LOWER_BOUND")
        val crefoLowerBound: Int,

        @Column(name = "CREFO_UPPER_BOUND")
        val crefoUpperBound: Int,

        @Column(name = "COMPANY_MAX_CONC_PERC")
        val companyMaxConcentrationPercent: Int,

        @Column(name = "INDUSTRY_MAX_CONC_PERC")
        val industryMaxConcentrationPercent: Int,

        @Column(name = "PLANNED_NOMINAL")
        val plannedNominal: Int,

        @Column(name = "RAMP_UP_PERIOD")
        val rampUpPeriod: Int,

        @Column(name = "NOMINAL_COUPON_PERC")
        val nominalCouponPercent: Double,

        @Column(name = "COUPON_PAYMENT_FREQ")
        val couponPaymentFrequencyMonths: Int,

        @Column(name = "APPROVAL_STATUS")
        val approvalStatus: ApprovalStatus,

        @Column(name = "CREDIT_RATING")
        val creditRating: String,

        @Column(name = "ESG_RATING")
        val esgRating: String,

        @Column(name = "CREATED_BY")
        val createdBy: String,

        @Column(name = "APPROVED_BY")
        val approvedBy: String?,

        @Column(name = "CREATED_DATE")
        val createdDate: LocalDate,

        @Column(name = "APPROVED_DATE")
        val approvedDate: LocalDate?,

        @Column(name = "UPDATED_DATE")
        val updatedDate: LocalDate?,

        @Column(name = "WEIGHTED_CREFO_SCORE")
        val weightedCrefoScore: Double,

        @Column(name = "ASSET_TYPE")
        val assetType: String,

        @Column(name = "TOKEN_NAME")
        val tokenName: String,

        @Column(name = "ASSET_RESIDUAL_VALUE")
        val assetResidualPercent: Int,

        @Column(name = "ORIGINATOR_NAMES")
        @Convert(converter = OriginatorNamesConverter::class)
        val originatorNames: List<String>,

        @Column(name = "DISCOUNT")
        val discountPercent: Double,

        @Column(name = "MAX_LEASING_PERIOD")
        val maxLeasingPeriod: Int,

        @Column(name = "COUPON_PAYMENT_OFFSET")
        val couponPaymentOffset: Int,

        @Column(name = "TOKEN_MAX_LIFE")
        val tokenMaxLifeMonths: Int,

        @Column(name = "MATURITY_DATE")
        val maturityDate: LocalDate,

        @Column(name = "UPFRONT_FEE")
        val upfrontFeePercent: Double,

        @Column(name = "RUNNING_FEE")
        val runningFeePercent: Double,

        @Column(name = "CASH_PAYOUT")
        val cashPayoutPercent: Double,

        @Column(name = "MAX_AVG_CREFO_SCORE")
        val maxAverageCrefoScore: Int,

        @Column(name = "NOTIONAL_VALUE", nullable = true)
        val notionalValue: Double?,

        @Column(name = "CASH_VALUE", nullable = true)
        val cashValue: Double?,

        @Column(name = "RAMP_UP_END")
        val rampUpEnd: LocalDate? = startDate.plusMonths(rampUpPeriod.toLong())
    ) : PersistentState(), Serializable

    @Entity
    @Table(name = "BURN_REASON")
    class PersistentBurnReason(
        @Column(name = "ID")
        val uuid: UUID,

        @Column(name = "REASON")
        val burnReason: BurnReasons,

        @Column(name = "TOKEN_ID")
        val basisTokenId: UUID,

        @Column(name = "ncr_TOKEN_ID", nullable = true)
        val linkedManawanTokenId: UUID?
    ) : PersistentState(), Serializable
}

@Converter
class OriginatorNamesConverter : AttributeConverter<List<String>, String> {
    override fun convertToDatabaseColumn(attribute: List<String>): String {
        return attribute.stream()
            .map(String::toString)
            .collect(Collectors.joining(","))
    }

    override fun convertToEntityAttribute(dbData: String): List<String> {
        return ArrayList(dbData.split(","))
    }
}