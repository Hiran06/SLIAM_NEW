package com.r3.manawan.cordapp.flows.payment

import com.r3.manawan.cordapp.ManawanTokenDataBuilder
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.NetworkSetup
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.accounts.CreateNewManawanAccountFlow
import com.r3.manawan.cordapp.flows.accounts.CreateNewInvestorAccountFlow
import com.r3.manawan.cordapp.flows.manawantoken.ApproveManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.states.ApprovalStatus
import java.util.UUID
import java.util.concurrent.Future
import net.corda.core.utilities.getOrThrow
import org.junit.Test

class CreateRunningFeePaymentsFlowTest : NetworkSetup() {

    @Test
    fun `create running fee_payments_from_investor_to_manawan`() {
        // Create required accounts
        val dummyNotionalValue = 5556.0
        val runningFeePercent = 0.02
        val manawanAccountFuture = manawan.startFlow(CreateNewManawanAccountFlow())
        val investorAccountFuture = investor.startFlow(CreateNewInvestorAccountFlow("Investor1"))
        network.runNetwork()
        manawanAccountFuture.getOrThrow()
        investorAccountFuture.getOrThrow()

        // Create a ManawanToken
        val manawanTokenFuture: Future<FlowResult<UUID>> = manawan.startFlow(
            ProposeManawanToken(
                ManawanTokenDataBuilder(
                    notionalValue = dummyNotionalValue,
                    runningFeePercent = runningFeePercent
                ).build()
            )
        )
        network.runNetwork()

        // Approve the token
        manawan.startFlow(ApproveManawanToken(manawanTokenFuture.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        val manawanToken = manawan.findManawanStateAndRefWithId(id = manawanTokenFuture.get().result!!)
        // manually call running fees payment
        val paymentFuture = investor.startFlow(CreateRunningFeePayments(manawanToken))
        network.runNetwork()

        val paymentUUID = paymentFuture.get().result

        val paymentStateInvestor = investor.findPaymentById(paymentUUID!!)
        assert(paymentStateInvestor!!.state.data.scheduledAmount == (dummyNotionalValue) * ((runningFeePercent) * 0.01))

        val paymentStateManawan = manawan.findPaymentById(paymentUUID)
        assert(paymentStateManawan!!.state.data.scheduledAmount == (dummyNotionalValue) * ((runningFeePercent) * 0.01))
    }

    @Test
    fun `create running fees payment fails with amount zero`() {
        val manawanAccountFuture = manawan.startFlow(CreateNewManawanAccountFlow())
        val investorAccountFuture = investor.startFlow(CreateNewInvestorAccountFlow("Investor1"))
        network.runNetwork()
        manawanAccountFuture.getOrThrow()
        investorAccountFuture.getOrThrow()

        // Create a ManawanToken
        val manawanTokenFuture: Future<FlowResult<UUID>> = manawan.startFlow(
            ProposeManawanToken(
                ManawanTokenDataBuilder(
                ).build()
            )
        )
        network.runNetwork()

        // Approve the token
        manawan.startFlow(ApproveManawanToken(manawanTokenFuture.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        val manawanToken = manawan.findManawanStateAndRefWithId(id = manawanTokenFuture.get().result!!)
        // manually call running fees payment
        val paymentFuture = investor.startFlow(CreateRunningFeePayments(manawanToken))
        network.runNetwork()
        assert(paymentFuture.getOrThrow().code == StatusCode.CONTRACT_VERIFICATION_FAILURE.code)
    }
}