package com.r3.manawan.cordapp.flows.payment

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.localDate
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenCalculationService
import com.r3.manawan.cordapp.services.payment.PaymentFinderService
import com.r3.manawan.cordapp.states.BasisToken
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.Payment
import com.r3.manawan.cordapp.states.PaymentData
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import com.r3.manawan.cordapp.util.Parties
import java.time.LocalDate
import java.time.Period
import java.time.temporal.TemporalAdjusters.firstDayOfMonth
import java.util.Calendar.SATURDAY
import java.util.Calendar.SUNDAY
import java.util.UUID
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.node.services.vault.builder

@InitiatingFlow
@StartableByRPC
class CreateAmortisationPayments(private val token: ManawanToken) : BaseInitiator<List<UUID>>() {

    @Suspendable
    override fun call(): FlowResult<List<UUID>> {
        log("CreateAmortisationPayments flow called")

        log("Looking up Manawan account ...")
        val (manawanAccount, _) = try {
            lookupManawanAccountAndParty()
        } catch (e: Exception) {
            e.printStackTrace()
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, Parties.manawan.partyName)
        }

        log("Looking up investor account ...")
        val (investorAccount, _) = try {
            lookupAccountAndParty(Parties.INVESTOR, token.investorName)
        } catch (e: Exception) {
            return FlowResult.Error(
                StatusCode.UNKNOWN_ACCOUNT,
                e,
                token.investorName
            )
        }

        val datesBasisTokens = serviceHub.vaultService.queryBy<BasisToken>(
            criteria = VaultCustomQueryCriteria(
                ManawanSchemaV1.PersistentBasisToken::manawanToken.equal(token.id)
            )
        ).states.groupBy { it.state.data.createdDate }

        val paymentFinderService = serviceHub.cordaService(PaymentFinderService::class.java)
        val localDateStartOfMonth = serviceHub.localDate().with(firstDayOfMonth())
        val investmentIdsAmortisationAmounts =
            if (token.notionalValue == null || token.notionalValue!! <= 0) null
            else {
                datesBasisTokens.map { dateBasistokens ->
                    val startOfMonthCreatedDate = dateBasistokens.key.with(firstDayOfMonth())
                    val investmentPayment = paymentFinderService.findInvestmentForBasisTokens(
                        manawanTokenId = token.id,
                        from = startOfMonthCreatedDate,
                        to = dateBasistokens.key
                    )

                    val amortisationsAmount = paymentFinderService.sumAmortizationsByInvestmentId(
                        manawanTokenId = token.id,
                        investmentPaymentId = investmentPayment.id
                    )

                    val basisTokensIds = dateBasistokens.value.map { it.state.data.id }
                    val defaultsAmount = paymentFinderService.sumDefaultOrEarlyPayments(
                        basisTokensIds = basisTokensIds,
                        type = PaymentStatus.DEFAULT_PAYMENT
                    )
                    val earlyPaymentsAmount = paymentFinderService.sumDefaultOrEarlyPayments(
                        basisTokensIds = basisTokensIds,
                        type = PaymentStatus.EARLY_REPAYMENT
                    )
                    val remainTerm = token.maxLeasingPeriod - Period.between(
                        startOfMonthCreatedDate,
                        localDateStartOfMonth
                    ).months + 1
                    val residualValue = (dateBasistokens.value.sumByDouble {
                        it.state.data.assetPurchasePrice.toDecimal().toDouble()
                    } * (token.assetResidualValuePercent / 100.0))

                    Pair(
                        investmentPayment.id,
                        (
                            (investmentPayment.paidAmount - amortisationsAmount - defaultsAmount - earlyPaymentsAmount
                                - residualValue) / remainTerm
                        )
                    )
                }
            }

        log("amortisation value calculated$investmentIdsAmortisationAmounts")

        val lastAmortisationPayment = serviceHub.vaultService.queryBy<Payment>(
            builder {
                VaultCustomQueryCriteria(
                    ManawanSchemaV1.PersistentPayment::scheduledDate.max()
                ).and(
                    VaultCustomQueryCriteria(
                        ManawanSchemaV1.PersistentPayment::tokenId.equal(token.id)
                    )
                ).and(
                    VaultCustomQueryCriteria(
                        ManawanSchemaV1.PersistentPayment::type.equal(PaymentStatus.AMORTISATION_PAYMENT)
                    )
                )
            }
        ).otherResults

        val scheduledDate = when (lastAmortisationPayment.firstOrNull()) {
            null -> token.startDate.plusMonths(token.rampUpPeriod.toLong()).plusDays(2)
            else -> LocalDate.parse(lastAmortisationPayment.first().toString()).plusMonths(1)
        }

        val daysToAdd = when (scheduledDate.dayOfWeek.value) {
            SATURDAY -> 2
            SUNDAY   -> 1
            else     -> 0
        }
        scheduledDate.plusDays(daysToAdd.toLong())

        if (investmentIdsAmortisationAmounts == null) return FlowResult.Success(emptyList())
        val payments = investmentIdsAmortisationAmounts.map {
            PaymentData(
                id = UUID.randomUUID(),
                state = PaymentState.SCHEDULED,
                type = PaymentStatus.AMORTISATION_PAYMENT,
                tokenId = token.id,
                fromAccount = manawanAccount.identifier.id,
                toAccount = investorAccount.identifier.id,
                scheduledAmount = it.second,
                scheduledDate = scheduledDate,
                investmentId = it.first
            )
        }

        return subFlow(IssueSchedulePayments(payments))
    }
}
