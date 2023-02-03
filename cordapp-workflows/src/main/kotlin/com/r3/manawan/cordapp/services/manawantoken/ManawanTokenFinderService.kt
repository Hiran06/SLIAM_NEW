package com.r3.manawan.cordapp.services.manawantoken

import com.r3.manawan.cordapp.flows.localDate
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.BasisToken
import com.r3.manawan.cordapp.states.BurnReason
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.Payment
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import java.util.UUID
import net.corda.core.contracts.StateAndRef
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.node.services.vault.builder
import net.corda.core.serialization.SingletonSerializeAsToken

@CordaService
class ManawanTokenFinderService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun findStateAndRefById(id: UUID): StateAndRef<ManawanToken> {
        val inputCriteria = VaultCustomQueryCriteria(
            ManawanSchemaV1.PersistentManawanToken::uuid.equal(id)
        )
        return serviceHub.vaultService.queryBy<ManawanToken>(inputCriteria).states.get(0)
    }

    //TODO: Currently, takes all records that match the given criteria and then take only one record.
    // If there are a lot of records, the approach won't be optimal. As a suggestion could try writing a SQL query and
    // using one of the SQL functions which is `BY RANDOM() LIMIT 1`. With that approach will take only one record
    fun findEligibleManawanToken(crefoScore: Int, totalClaim: Double): StateAndRef<ManawanToken>? {
        val manawanCriteria = builder {
            val approvalExpression =
                ManawanSchemaV1.PersistentManawanToken::approvalStatus.equal(ApprovalStatus.APPROVED)
            val crefoLowerExpression =
                ManawanSchemaV1.PersistentManawanToken::crefoLowerBound.lessThanOrEqual(crefoScore)
            val crefoUpperExpression =
                ManawanSchemaV1.PersistentManawanToken::crefoUpperBound.greaterThanOrEqual(crefoScore)
            val rampUpPeriodExpression =
                ManawanSchemaV1.PersistentManawanToken::rampUpEnd.greaterThanOrEqual(serviceHub.localDate())
            val startDateExpression =
                ManawanSchemaV1.PersistentManawanToken::startDate.lessThanOrEqual(serviceHub.localDate())

            VaultCustomQueryCriteria(approvalExpression).and(VaultCustomQueryCriteria(crefoLowerExpression))
                .and(VaultCustomQueryCriteria(crefoUpperExpression))
                .and(VaultCustomQueryCriteria(rampUpPeriodExpression))
                .and(VaultCustomQueryCriteria(startDateExpression))
        }
        val availableTokens = serviceHub.vaultService.queryBy<ManawanToken>(manawanCriteria).states
        val eligibleTokens = findEligibleTokens(availableTokens, totalClaim)
        return eligibleTokens.shuffled().firstOrNull()
    }

    private fun findEligibleTokens(
        availableTokens: List<StateAndRef<ManawanToken>>,
        totalClaim: Double
    ) = availableTokens.filter { token ->
        val tokenId = token.state.data.id
        val investmentsAmount = sumInvestmentsAmounts(tokenId)

        val aggregatedDiscountedTotalClaim =
            calculateAggregatedDiscountedTotalClaimForBasisTokens(tokenId, token.state.data.discountPercent)

        (investmentsAmount - aggregatedDiscountedTotalClaim) >= (totalClaim * (1 - token.state.data.discountPercent * 0.01))
    }

    private fun calculateAggregatedDiscountedTotalClaimForBasisTokens(
        tokenId: UUID,
        discountPercent: Double
    ): Double {
        val criteriaBasisTokensPurchasePrice = builder {
            val manawanTokenExression = ManawanSchemaV1.PersistentBasisToken::manawanToken.equal(tokenId)
            val sumExpression = ManawanSchemaV1.PersistentBasisToken::totalClaim.sum()

            VaultCustomQueryCriteria(manawanTokenExression).and(VaultCustomQueryCriteria(sumExpression))
        }
        return serviceHub.vaultService.queryBy<BasisToken>(criteriaBasisTokensPurchasePrice)
            .otherResults.singleOrNull()?.toString()?.toDouble()
            ?.times((1 - discountPercent * 0.01))
            ?: 0.0
    }

    private fun sumInvestmentsAmounts(tokenId: UUID): Double {
        val criteriaInvestment = builder {
            val tokenExpression = ManawanSchemaV1.PersistentPayment::tokenId.equal(tokenId)
            val typeExpression = ManawanSchemaV1.PersistentPayment::type.equal(PaymentStatus.INVESTMENT_PAYMENT)
            val confirmExpression = ManawanSchemaV1.PersistentPayment::state.equal(PaymentState.CONFIRMED)
            val sumExpression = ManawanSchemaV1.PersistentPayment::paidAmount.sum()

            VaultCustomQueryCriteria(tokenExpression).and(VaultCustomQueryCriteria(typeExpression))
                .and(VaultCustomQueryCriteria(confirmExpression)).and(VaultCustomQueryCriteria(sumExpression))
        }

        return serviceHub.vaultService.queryBy<Payment>(criteriaInvestment)
            .otherResults.singleOrNull()?.toString()?.toDouble() ?: 0.0
    }

    fun findAllBasisTokensForManawanToken(manawanToken: UUID): List<StateAndRef<BasisToken>> {
        val inputCriteria = VaultCustomQueryCriteria(
            builder {
                ManawanSchemaV1.PersistentBasisToken::manawanToken.equal(manawanToken)
            }
        )
        return serviceHub.vaultService.queryBy<BasisToken>(inputCriteria).states
    }

    fun findBurntBasisTokensIdForManawanToken(manawanToken: UUID): List<StateAndRef<BurnReason>> {
        val inputCriteria = VaultCustomQueryCriteria(
            builder {
                ManawanSchemaV1.PersistentBurnReason::linkedManawanTokenId.equal(manawanToken)
            }
        )
        return serviceHub.vaultService.queryBy<BurnReason>(inputCriteria).states
    }
}