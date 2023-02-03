package com.r3.manawan.cordapp.flows.manawantoken

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.contracts.ManawanTokenContract
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.localDate
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenCalculationService
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.util.Parties
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.FinalityFlow
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.FlowSession
import net.corda.core.flows.InitiatedBy
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.ReceiveFinalityFlow
import net.corda.core.flows.StartableByRPC
import net.corda.core.transactions.TransactionBuilder

@InitiatingFlow
@StartableByRPC
class CalculateCashValueManawanTokenFlow(
    private val tokenStateAndRef: StateAndRef<ManawanToken>
) : BaseInitiator<UUID>() {

    val manawanToken get() = tokenStateAndRef.state.data

    @Suspendable
    override fun call(): FlowResult<UUID> {
        val notary = serviceHub.networkMapCache.notaryIdentities[0]
        log("Calculation cash value...")
        val calculationService = serviceHub.cordaService(ManawanTokenCalculationService::class.java)

        // TODO change cashValue to BigDecimal in Manawan token?
        val cashValue = if (tokenStateAndRef.state.data.approvedDate!!.month == serviceHub.localDate().month &&
            tokenStateAndRef.state.data.approvedDate!!.year == serviceHub.localDate().year)
            0.0 else
            calculationService.calculateCashValue(
            manawanTokenId = tokenStateAndRef.state.data.id,
            previousValue = tokenStateAndRef.state.data.cashValue?.toBigDecimal() ?: BigDecimal.ZERO
        ).toDouble()

        log("Looking up investor account ${manawanToken.investorName}...")
        val (investorAccountInfo, _) = try {
            lookupAccountAndParty(Parties.INVESTOR, manawanToken.investorName)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, manawanToken.investorName)
        }

        val outputState = manawanToken.copy(
            cashValue = cashValue,
            updatedDate = LocalDate.now()
        )
        log("Building transaction...")
        lateinit var builder: TransactionBuilder
        try {
            builder = TransactionBuilder(notary)
                .addCommand(ManawanTokenContract.Commands.CalculateCashValue(), listOf(ourIdentity.owningKey))
                .addInputState(tokenStateAndRef)
                .addOutputState(outputState)
            builder.verify(serviceHub)
        } catch (e: Exception) {
            return FlowResult.Error(
                StatusCode.CONTRACT_VERIFICATION_FAILURE,
                e,
                "CalculateCashValue"
            )
        }

        log(("Signing transaction..."))
        val ptx = serviceHub.signInitialTransaction(builder)
        val session: FlowSession = initiateFlow(investorAccountInfo.host)
        subFlow(FinalityFlow(ptx, listOf(session)))
        return FlowResult.Success(outputState.id)
    }
}

@Suppress("UNUSED")
@InitiatedBy(CalculateCashValueManawanTokenFlow::class)
class CalculateCashValueManawanTokenResponder(val counterpartySession: FlowSession) : FlowLogic<Unit>() {
    @Suspendable
    override fun call() {
        logger.info("Running Flow: CalculateCashValueManawanToken on $ourIdentity")
        subFlow(ReceiveFinalityFlow(counterpartySession))
    }
}