package com.r3.manawan.cordapp.states

import com.r3.manawan.cordapp.contracts.PaymentContract
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import net.corda.core.contracts.BelongsToContract
import net.corda.core.identity.AbstractParty
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.QueryableState
import net.corda.core.serialization.CordaSerializable

@BelongsToContract(PaymentContract::class)
data class Payment(
    val sender: AbstractParty,
    val receiver: AbstractParty,
    val id: UUID,
    val state: PaymentState,
    val type: PaymentStatus,
    val tokenId: UUID,
    val fromAccount: UUID,
    val toAccount: UUID,
    val scheduledDate: LocalDate,
    val scheduledAmount: Double,
    val paidDate: LocalDate? = null,
    val paidAmount: Double,
    val confirmedByUsername: String? = null,
    val createdDate: LocalDate,
    val updatedDate: LocalDate,
    val paymentLateDays: Int = 0,
    val investmentId: UUID? = null,
    override val participants: List<AbstractParty> = listOf(sender, receiver)
) : QueryableState {

    override fun generateMappedObject(schema: MappedSchema) =
        when (schema) {
            is ManawanSchemaV1 -> ManawanSchemaV1.PersistentPayment(
                uuid = id,
                state = state,
                type = type,
                tokenId = tokenId,
                fromAccount = fromAccount,
                toAccount = toAccount,
                scheduledDate = scheduledDate,
                scheduledAmount = scheduledAmount,
                paidDate = paidDate,
                paidAmount = paidAmount,
                confirmedByUsername = confirmedByUsername,
                createdDate = createdDate,
                updatedDate = updatedDate,
                paymentLateDays = paymentLateDays,
                investmentId = investmentId
            )
            else                -> throw IllegalArgumentException("Unsupported Schema")
        }

    override fun supportedSchemas(): Iterable<MappedSchema> = listOf(ManawanSchemaV1)
}

@CordaSerializable
data class PaymentData(
    val id: UUID? = null,
    val state: PaymentState = PaymentState.SCHEDULED,
    val type: PaymentStatus,
    val tokenId: UUID,
    val fromAccount: UUID,
    val toAccount: UUID,
    val scheduledDate: LocalDate,
    val scheduledAmount: Double,
    val paidDate: LocalDate? = null,
    val paidAmount: Double = 0.0,
    val confirmedByUsername: String? = null,
    val createdDate: LocalDate = LocalDate.now(),
    val updatedDate: LocalDate = LocalDate.now(),
    val investmentId: UUID? = null
)

@CordaSerializable
class PaymentConfirmation(
    val id: UUID,
    val paidDate: LocalDate,
    val paidAmount: Double,
    val confirmedByUsername: String,
    val paymentLateDays: Int
)

@CordaSerializable
enum class PaymentStatus {
    INVESTMENT_PAYMENT,
    INVESTMENT_RELEASE,
    LEASING_PAYMENT,
    COUPON_PAYMENT,
    AMORTISATION_PAYMENT,
    PLATFORM_FEE_UPFRONT,
    PLATFORM_MONTHLY_RUNNING_FEE,
    DEFAULT_PAYMENT,
    EARLY_REPAYMENT,
    CASH_DISTRIBUTION_EOL
}

@CordaSerializable
enum class PaymentState {
    SCHEDULED,
    CONFIRMED,
    DIRECTLY_CONFIRMED,
    // Special types of payments: Default & EarlyRepayment
    PROCESSING
}

@CordaSerializable
data class DefaultPaymentData(
    val originatorId: UUID,
    val basisTokenId: UUID,
    val paymentAmount: BigDecimal)

@CordaSerializable
data class InsurancePaymentData(
    val originatorId: UUID,
    val basisTokenId: UUID,
    val paymentAmount: BigDecimal)