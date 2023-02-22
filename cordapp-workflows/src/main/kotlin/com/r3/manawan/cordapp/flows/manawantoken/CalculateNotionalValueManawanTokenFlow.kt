package com.r3.manawan.cordapp.flows.manawantoken

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.contracts.ManawanTokenContract
import com.r3.manawan.cordapp.contracts.PaymentContract
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.localDate
import com.r3.manawan.cordapp.flows.payment.CreateAmortisationPayments
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenCalculationService
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenFinderService
import com.r3.manawan.cordapp.services.payment.PaymentFinderService
import com.r3.manawan.cordapp.states.BurnReason
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.Payment
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import com.r3.manawan.cordapp.util.Parties
import java.util.UUID
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.FinalityFlow
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.FlowSession
import net.corda.core.flows.InitiatedBy
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.ReceiveFinalityFlow
import net.corda.core.flows.StartableByRPC
import net.corda.core.identity.AbstractParty
import net.corda.core.transactions.TransactionBuilder

@InitiatingFlow
@StartableByRPC
class CalculateNotionalValueManawanTokenFlow(
    private val tokenStateAndRef: StateAndRef<ManawanToken>
) : BaseInitiator<UUID>() {

    private val finderService get() = serviceHub.cordaService(ManawanTokenFinderService::class.java)
    private val finderServicePayment get() = serviceHub.cordaService(PaymentFinderService::class.java)
    private val calculationService get() = serviceHub.cordaService(ManawanTokenCalculationService::class.java)
    val manawanToken get() = tokenStateAndRef.state.data

    @Suspendable
    override fun call(): FlowResult<UUID> {
        val notary = serviceHub.networkMapCache.notaryIdentities[0]
        log("Calculation notional value...")

        val basisTokensBurnt =
            finderService.findBurntBasisTokensIdForManawanToken(tokenStateAndRef.state.data.id)
        log("basisTokensConsumed $basisTokensBurnt")

        // added the check to allow creating only non-zero payments
        if (manawanToken.notionalValue != 0.0) {
            if (tokenStateAndRef.state.data.startDate.plusMonths(tokenStateAndRef.state.data.rampUpPeriod.toLong()) <= serviceHub.localDate()) {
                subFlow(CreateAmortisationPayments(manawanToken))
            }
        }

        val investmentPaymentsAmount = finderServicePayment.findPaymentByTokenIdAndStatusAndState(
            tokenStateAndRef.state.data.id,
            PaymentStatus.INVESTMENT_PAYMENT,
            PaymentState.CONFIRMED
        ).sumByDouble { it.state.data.scheduledAmount }

        val defaults = getPayments(basisTokensBurnt, PaymentStatus.DEFAULT_PAYMENT)
        log("default payment $defaults")
        val earlyRepayments = getPayments(basisTokensBurnt, PaymentStatus.EARLY_REPAYMENT)
        log("earlyRepayment $earlyRepayments")

        val notional =
            // after ramp-up
            if (manawanToken.startDate.plusMonths(manawanToken.rampUpPeriod.toLong()) <= serviceHub.localDate() && manawanToken.notionalValue != null) {
                var payments =
                    finderServicePayment.findPaymentByTokenIdAndStatus(
                        manawanToken.id,
                        PaymentStatus.AMORTISATION_PAYMENT
                    )
                        .calculate()
                log("amortization payments $payments")

                payments += defaults.sumByDouble { it.second } + earlyRepayments.sumByDouble { it.second }

                // added for debugging. the notional value at some point reaches zero and due to which the scheduled payment is zero in case of coupon payment.
                log("payments collection calculated during notional value calculation $payments")
                log("previous notional value ${manawanToken.notionalValue}")

                investmentPaymentsAmount - payments
            } else {
                // before ramp up
                investmentPaymentsAmount
            }

        log("Notional value calculated is $notional")


        log("Looking up investor account ${manawanToken.investorName}...")
        val (investorAccountInfo, _) = try {
            lookupAccountAndParty(Parties.INVESTOR, manawanToken.investorName)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, manawanToken.investorName)
        }

        val outputState = manawanToken.copy(
            notionalValue = if (notional < 0) 0.0 else notional,
            updatedDate = serviceHub.localDate()
        )


        log("Building transaction...")
        lateinit var builder: TransactionBuilder
        try {
            builder = TransactionBuilder(notary)
                .addCommand(ManawanTokenContract.Commands.CalculateNotionalValue(), listOf(ourIdentity.owningKey))
                .addInputState(tokenStateAndRef)
                .addOutputState(outputState)
            builder.verify(serviceHub)
        } catch (e: Exception) {
            return FlowResult.Error(
                StatusCode.CONTRACT_VERIFICATION_FAILURE,
                e,
                "CalculateNotionalValue"
            )
        }
        val originators = mutableSetOf<AbstractParty>()
        if (defaults.isNotEmpty() || earlyRepayments.isNotEmpty()) {
            defaults.map { it ->
                it.first?.let {
                    builder.addInputState(it)
                    originators.add(it.state.data.sender)
                }
            }
            earlyRepayments.map {
                it.first?.let {
                    builder.addInputState(it)
                    originators.add(it.state.data.sender)
                }
            }
            builder.addCommand(PaymentContract.Commands.BurnProcessingPayment(), listOf(ourIdentity.owningKey))
        }

        val sessions =
            originators.map { serviceHub.identityService.partyFromKey(it.owningKey) }.map { initiateFlow(it!!) }
                .toMutableSet()

        log(("Signing transaction..."))
        val ptx = serviceHub.signInitialTransaction(builder)
        val investorSession: FlowSession = initiateFlow(investorAccountInfo.host)
        sessions.add(investorSession)
        subFlow(FinalityFlow(ptx, sessions))

        return FlowResult.Success(outputState.id)
    }
    private fun getPayments(
        burnReasons: List<StateAndRef<BurnReason>>,
        status: PaymentStatus
    ): List<Pair<StateAndRef<Payment>?, Double>> {
        return burnReasons.map { it ->
            val token = it.state.data
            val paymentsStateAndRef =
                finderServicePayment.findPaymentByTokenIdAndStatus(
                    token.basisTokenId,
                    status,
                    PaymentState.PROCESSING
                )

            var payments = 0.0
            paymentsStateAndRef?.let {
                payments = it.state.data.scheduledAmount
            }

            log("The calculatePayments give $status as $payments")
            paymentsStateAndRef to payments
        }
    }

    private fun List<StateAndRef<Payment>>.calculate() = sumByDouble { it.state.data.scheduledAmount }
}

@Suppress("UNUSED")
@InitiatedBy(CalculateNotionalValueManawanTokenFlow::class)
class CalculateNotionalValueManawanTokenResponder(val counterpartySession: FlowSession) : FlowLogic<Unit>() {
    @Suspendable
    override fun call() {
        logger.info("Running Flow: CalculateNotionalValueManawanToken on $ourIdentity")
        subFlow(ReceiveFinalityFlow(counterpartySession))
    }
}