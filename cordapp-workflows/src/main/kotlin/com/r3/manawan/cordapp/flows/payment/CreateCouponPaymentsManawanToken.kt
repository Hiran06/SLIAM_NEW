package com.r3.manawan.cordapp.flows.payment

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.services.CalculateCouponPaymentService
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.util.Parties
import java.util.UUID
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC

@InitiatingFlow
@StartableByRPC
class CreateCouponPaymentsManawanToken(private val token: ManawanToken) : BaseInitiator<List<UUID>>() {

    @Suspendable
    override fun call(): FlowResult<List<UUID>> {

        logger.info("Looking up Manawan account ...")
        val (manawanAccount, _) = try {
            lookupManawanAccountAndParty()
        } catch (e: Exception) {
            e.printStackTrace()
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, Parties.manawan.partyName)
        }

        logger.info("Looking up investor account ...")
        val (investorAccount, _) = try {
            lookupAccountAndParty(Parties.INVESTOR, token.investorName)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, token.investorName)
        }

        val paymentService = serviceHub.cordaService(CalculateCouponPaymentService::class.java)
        val payment =
            paymentService.calculateCouponPayment(token, manawanAccount.identifier.id, investorAccount.identifier.id)

        return subFlow(IssueSchedulePayments(listOf(payment)))
    }
}
