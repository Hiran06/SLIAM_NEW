package com.r3.manawan.cordapp.flows.payment

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.services.CalculatePendingPaymentService
import com.r3.manawan.cordapp.util.Parties
import java.util.UUID
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC

//
// Runs on the Manawan node
//
@InitiatingFlow
@StartableByRPC
class CreatePendingPayments(val originatorId: UUID) : BaseInitiator<List<UUID>>() {

    @Suspendable
    override fun call(): FlowResult<List<UUID>> {

        logger.info("Looking up Manawan account ...")
        val (manawanAccount, _) = try {
            lookupManawanAccountAndParty()
        } catch (e: Exception) {
            e.printStackTrace()
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, Parties.manawan.partyName)
        }

        val paymentService = serviceHub.cordaService(CalculatePendingPaymentService::class.java)
        val payments =
            paymentService.calculatePerManawanTokenAndOriginator(manawanAccount.identifier.id, originatorId)

        return subFlow(IssueSchedulePayments(payments))
    }
}