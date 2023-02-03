package com.r3.manawan.cordapp.states

import com.r3.manawan.cordapp.contracts.BasisTokenContract
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.states.Currencies.Companion.EUR
import net.corda.core.contracts.BelongsToContract
import net.corda.core.identity.AbstractParty
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import net.corda.core.serialization.CordaSerializable
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Currency
import java.util.UUID
import net.corda.core.contracts.Amount

class Currencies {
    companion object {
        val EUR = Currency.getInstance("EUR")
        val GBP = Currency.getInstance("GBP")
    }
}

@BelongsToContract(BasisTokenContract::class)
data class BasisToken(
    val originator: AbstractParty,
    val manawan: AbstractParty,
    val id: UUID,
    val originatorId: UUID,
    val originatorName: String,
    val status: BasisTokenStatus,
    val manawanTokenId: UUID?,
    val businessType: String,
    val companyName: String,
    val customerId: String,
    val customerIndustryCode: String,
    val customerCrefoScore: Int,
    val assetId: UUID,
    val assetPurchasePrice: Amount<Currency>,
    val contractStartDate: LocalDate,
    val contractTermMonths: Int,
    val contractType: String,
    val residualValue: Amount<Currency>,
    val monthlyRate: Amount<Currency>,
    val monthlyInsuranceRate: Amount<Currency>,
    val leasingFactor: BigDecimal,
    val totalPaymentsMade: Amount<Currency> = Amount.zero(EUR),
    val createdDate: LocalDate,
    val updatedDate: LocalDate,
    val approvedDate: LocalDate? = null,
    val paymentStateStatus: PaymentStateStatus = PaymentStateStatus.GREEN,
    val earlyTermination: Boolean = false,
    override val participants: List<AbstractParty> = listOf(originator, manawan)
) : QueryableState {

    override fun generateMappedObject(schema: MappedSchema): PersistentState {
        if (schema is ManawanSchemaV1) {
            return ManawanSchemaV1.PersistentBasisToken(
                id,
                originatorId,
                originatorName,
                status,
                manawanTokenId,
                businessType,
                companyName,
                customerId,
                customerIndustryCode,
                customerCrefoScore,
                assetId,
                assetPurchasePrice,
                contractStartDate,
                contractTermMonths,
                contractType,
                residualValue,
                monthlyRate,
                monthlyInsuranceRate,
                leasingFactor,
                totalPaymentsMade,
                createdDate,
                updatedDate,
                approvedDate,
                paymentStateStatus
            )
        } else
            throw IllegalArgumentException("Unsupported Schema")
    }

    override fun supportedSchemas(): Iterable<MappedSchema> {
        return listOf(ManawanSchemaV1)
    }

    fun getOriginalClaim(): Amount<Currency> {
        return ((monthlyRate + monthlyInsuranceRate) * contractTermMonths) + residualValue
    }

    fun getOutstandingPayment(): Amount<Currency> {
        return monthlyRate + monthlyInsuranceRate
    }

    fun getOutstandingClaim(): Amount<Currency> {
        return getOriginalClaim().minus(totalPaymentsMade.plus(getOutstandingPayment()))
    }

    fun postUpdate(paymentAmount: Amount<Currency>): BasisToken {
        val newPaymentsMade = totalPaymentsMade.plus(paymentAmount)
        return copy(totalPaymentsMade = newPaymentsMade)
    }
}

@CordaSerializable
enum class BasisTokenStatus {
    CREATED,
    FILLED_INTO_manawan_TOKEN,
    EXPIRED
}

@CordaSerializable
data class BasisTokenData(
    val originatorId: UUID,
    val businessType: String,
    val companyName: String,
    val customerId: String,
    val customerIndustryCode: String,
    val customerCrefoScore: Int,
    val assetId: UUID,
    val assetPurchasePrice: BigDecimal,
    val assetPurchaseCurrency: String,
    val contractStartDate: LocalDate,
    val termMonths: Int,
    val contractType: String,
    val residualValue: BigDecimal,
    val monthlyRate: BigDecimal,
    val monthlyInsuranceRate: BigDecimal,
    val leasingFactor: BigDecimal
)

@CordaSerializable
data class BasisTokenUpdate(
    val paymentAmount: BigDecimal,
    val paymentLateDays: Int,
    val earlyTermination: Boolean? = false
)

@CordaSerializable
enum class PaymentStateStatus {
    GREEN,
    YELLOW,
    RED
}

@CordaSerializable
data class BasisTokenIdentifier(
    val basisTokenId: UUID,
    val manawanTokenId: UUID
)