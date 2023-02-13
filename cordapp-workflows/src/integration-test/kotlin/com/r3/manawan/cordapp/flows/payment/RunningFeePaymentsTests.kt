package com.r3.manawan.cordapp.flows.payment

import com.r3.manawan.cordapp.ManawanTokenDataBuilder
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.NetworkSetup
import com.r3.manawan.cordapp.flows.accounts.CreateNewManawanAccountFlow
import com.r3.manawan.cordapp.flows.accounts.CreateNewInvestorAccountFlow
import com.r3.manawan.cordapp.flows.manawantoken.ApproveManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.states.ApprovalStatus
import java.util.UUID
import java.util.concurrent.Future
import net.corda.core.utilities.getOrThrow
import org.junit.Test

class RunningFeePaymentsTests: NetworkSetup() {

    @Test
    fun `create running fee_payment_for_approved_tokens`() {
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


        // Create 2nd ManawanToken
        val manawanTokenFuture2: Future<FlowResult<UUID>> = manawan.startFlow(
            ProposeManawanToken(
                ManawanTokenDataBuilder(
                    notionalValue = dummyNotionalValue * dummyNotionalValue,
                    runningFeePercent = runningFeePercent
                ).build()
            )
        )
        network.runNetwork()

        // Approve the 2nd token
        manawan.startFlow(ApproveManawanToken(manawanTokenFuture2.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        // Create 3rd ManawanToken
        val manawanTokenFuture3: Future<FlowResult<UUID>> = manawan.startFlow(
            ProposeManawanToken(
                ManawanTokenDataBuilder(
                ).build()
            )
        )
        network.runNetwork()

        // Approve the 3rd token
        manawan.startFlow(ApproveManawanToken(manawanTokenFuture3.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        // manually call running fees payment
        val paymentFuture = investor.startFlow(RunningFeePayments())
        network.runNetwork()

        val paymentUUIDs = paymentFuture.get().result
        assert(paymentUUIDs!!.size == 2)
    }
}