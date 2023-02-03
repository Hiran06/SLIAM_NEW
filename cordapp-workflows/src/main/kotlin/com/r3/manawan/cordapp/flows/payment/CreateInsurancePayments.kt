package com.r3.manawan.cordapp.flows.payment

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.localDate
import com.r3.manawan.cordapp.states.InsurancePaymentData
import com.r3.manawan.cordapp.states.PaymentData
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import com.r3.manawan.cordapp.util.Parties
import java.time.LocalDate
import java.util.UUID
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC

@InitiatingFlow
@StartableByRPC
class CreateInsurancePayments(private val insurancePaymentData: List<InsurancePaymentData>) :
    BaseInitiator<List<UUID>>() {

    @Suspendable
    override fun call(): FlowResult<List<UUID>> {
        logger.info("Looking up Manawan account ...")
        val (manawanAccount, _) = try {
            lookupManawanAccountAndParty()
        } catch (e: Exception) {
            e.printStackTrace()
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, Parties.manawan.partyName)
        }

        val payments = insurancePaymentData.map {
            PaymentData(
                id = UUID.randomUUID(),
                state = PaymentState.PROCESSING,
                type = PaymentStatus.EARLY_REPAYMENT,
                tokenId = it.basisTokenId,
                fromAccount = it.originatorId,
                toAccount = manawanAccount.identifier.id,
                scheduledAmount = it.paymentAmount.toDouble(),
                scheduledDate = serviceHub.localDate()
            )
        }
        return subFlow(IssueSchedulePayments(payments))
    }
}