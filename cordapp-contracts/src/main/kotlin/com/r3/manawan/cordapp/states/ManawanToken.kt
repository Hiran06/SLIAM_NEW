package com.r3.manawan.cordapp.states

import com.r3.manawan.cordapp.contracts.ManawanTokenContract
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID
import net.corda.core.contracts.BelongsToContract
import net.corda.core.identity.AbstractParty
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import net.corda.core.serialization.CordaSerializable

@BelongsToContract(ManawanTokenContract::class)
data class ManawanToken(
    val investor: AbstractParty,
    val manawan: AbstractParty,
    val id: UUID,
    val investorName: String,
    val startDate: LocalDate,
    val crefoLowerBound: Int,
    val crefoUpperBound: Int,
    val companyMaxConcentrationPercent: Int,
    val industryMaxConcentrationPercent: Int,
    val plannedNominal: Int,
    val rampUpPeriod: Int,
    val nominalCouponPercent: Double,
    val couponPaymentFrequencyMonths: Int,
    val approvalStatus: ApprovalStatus,
    var creditRating: String,
    var esgRating: String,
    var createdBy: String,
    var approvedBy: String? = null,
    var createdDate: LocalDate,
    var approvedDate: LocalDate? = null,
    var updatedDate: LocalDate? = null,
    val weightedCrefoScore: Double = 0.0,
    val assetType: AssetType,
    val tokenName: String,
    val assetResidualValuePercent: Int,
    val originatorNames: List<String>,
    val discountPercent: Double,
    val maxLeasingPeriod: Int,
    val couponPaymentOffset: Int,
    val tokenMaxLifeMonths: Int = rampUpPeriod + maxLeasingPeriod + couponPaymentOffset,
    val maturityDate: LocalDate = startDate.plusMonths(tokenMaxLifeMonths.toLong()),
    val upfrontFeePercent: Double,
    val runningFeePercent: Double,
    val cashPayoutPercent: Double,
    val maxAverageCrefoScore: Int,
    val notionalValue: Double? = null,
    val cashValue: Double? = null,
    override val participants: List<AbstractParty> = listOf(investor, manawan)
) : QueryableState {

    fun getRampUpDaysRemaining(clock: Clock): Int {
        val rampUpEnd = startDate.plusMonths(rampUpPeriod.toLong())
        return ChronoUnit.DAYS.between(LocalDate.now(clock), rampUpEnd).toInt()
    }

    override fun generateMappedObject(schema: MappedSchema): PersistentState {
        if (schema is ManawanSchemaV1) {
            return ManawanSchemaV1.PersistentManawanToken(
                id,
                investorName,
                startDate,
                crefoLowerBound,
                crefoUpperBound,
                companyMaxConcentrationPercent,
                industryMaxConcentrationPercent,
                plannedNominal,
                rampUpPeriod,
                nominalCouponPercent,
                couponPaymentFrequencyMonths,
                approvalStatus,
                creditRating,
                esgRating,
                createdBy,
                approvedBy,
                createdDate,
                approvedDate,
                updatedDate,
                weightedCrefoScore,
                assetType.toString(),
                tokenName,
                assetResidualValuePercent,
                originatorNames,
                discountPercent,
                maxLeasingPeriod,
                couponPaymentOffset,
                tokenMaxLifeMonths,
                maturityDate,
                upfrontFeePercent,
                runningFeePercent,
                cashPayoutPercent,
                maxAverageCrefoScore,
                notionalValue,
                cashValue
            )
        } else
            throw IllegalArgumentException("Unsupported Schema")
    }

    override fun supportedSchemas(): Iterable<MappedSchema> {
        return listOf(ManawanSchemaV1)
    }
}

@CordaSerializable
data class ManawanTokenData(
    val investorName: String,
    val startDate: LocalDate,
    val crefoLowerBound: Int,
    val crefoUpperBound: Int,
    val companyMaxConcentrationPercent: Int,
    val industryMaxConcentrationPercent: Int,
    val plannedNominal: Int,
    val rampUpPeriod: Int,
    val nominalCouponPercent: Double,
    val couponPaymentFrequencyMonths: Int,
    val creditRating: String,
    val esgRating: String,
    val createdBy: String,
    val assetType: AssetType,
    val tokenName: String,
    val assetResidualValuePercent: Int,
    val originatorNames: List<String>,
    val discountPercent: Double,
    val maxLeasingPeriod: Int,
    val couponPaymentOffset: Int,
    val upfrontFeePercent: Double,
    val runningFeePercent: Double,
    val cashPayoutPercent: Double,
    val maxAverageCrefoScore: Int,
    val notionalValue: Double? = null
)

@CordaSerializable
data class TokenRating(
    val creditRating: String,
    val esgRating: String
)

@CordaSerializable
enum class ApprovalStatus {
    UNAPPROVED, APPROVED
}

@CordaSerializable
enum class AssetType {
    LEASING_BIKES
}