package com.r3.manawan.cordapp.flows

import com.r3.manawan.cordapp.BasisTokenDataBuilder
import com.r3.manawan.cordapp.ManawanTokenDataBuilder
import com.r3.manawan.cordapp.flows.basistoken.BasisTokenIssueInitiator
import com.r3.manawan.cordapp.flows.basistoken.BurnBasisTokenFlow
import com.r3.manawan.cordapp.flows.basistoken.PostBasisTokenUpdateInitiator
import com.r3.manawan.cordapp.flows.manawantoken.ApproveManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.flows.payment.BurnLeasingPayments
import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.BasisTokenIdentifier
import com.r3.manawan.cordapp.states.BasisTokenUpdate

import com.r3.manawan.cordapp.states.BurnReasons
import java.util.concurrent.Future
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import net.corda.core.contracts.Amount
import org.junit.Test

class BurnBasisTokenFlowTests : NetworkSetup() {

    @Test
    fun `burn BasisToken with reason End Of Life`() {
        val manawanTokenFuture = manawan.startFlow(
            ProposeManawanToken(ManawanTokenDataBuilder().withCustomerCrefoScoreBand(100, 200).build())
        )
        network.runNetwork()

        manawan.startFlow(ApproveManawanToken(manawanTokenFuture.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        val basisFuture1: Future<FlowResult<BasisTokenIdentifier>> = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
            )
        )
        network.runNetwork()

        val basisToken1Id = basisFuture1.get().result!!.basisTokenId
        manawan.findAllPaymentForBasisToken(basisToken1Id).forEach {
            val token = it.state.data
            originator.startFlow(
                PostBasisTokenUpdateInitiator(
                    originatorAccount1,
                    token.tokenId,
                    BasisTokenUpdate(token.scheduledAmount.toBigDecimal(), 0)
                )
            )
            network.runNetwork()
        }

        val reasons = originator.findBurnReasonsForBasisToken(basisToken1Id)
        assertEquals(1, reasons.size)

        val reason = reasons.single().state.data
        assertEquals(BurnReasons.EndOfLife, reason.burnReason)

        val basisTokenUnconsumed = originator.findAllBasisTokens()
        assertEquals(0, basisTokenUnconsumed.size)
    }

    @Test
    fun `burning BasisToken with outstanding payments fails`() {
        val manawanTokenFuture = manawan.startFlow(
            ProposeManawanToken(ManawanTokenDataBuilder().withCustomerCrefoScoreBand(100, 200).build())
        )
        network.runNetwork()

        manawan.startFlow(ApproveManawanToken(manawanTokenFuture.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        val basisFuture1: Future<FlowResult<BasisTokenIdentifier>> = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
            )
        )
        network.runNetwork()
        val basisToken1Id = basisFuture1.get().result!!.basisTokenId

        // Burn Basis Token
        originator.startFlow(BurnBasisTokenFlow(basisToken1Id, BurnReasons.EndOfLife))
        network.runNetwork()

        val reasons = originator.findBurnReasonsForBasisToken(basisToken1Id)
        assertEquals(0, reasons.size)

        val basisTokenUnconsumed = originator.findAllBasisTokens()
        assertEquals(1, basisTokenUnconsumed.size)
    }

    @Test
    fun `burn BasisToken with reason Early Termination`() {
        val manawanTokenFuture = manawan.startFlow(
            ProposeManawanToken(ManawanTokenDataBuilder().withCustomerCrefoScoreBand(100, 200).build())
        )
        network.runNetwork()

        manawan.startFlow(ApproveManawanToken(manawanTokenFuture.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        val basisFuture1: Future<FlowResult<BasisTokenIdentifier>> = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
            )
        )
        network.runNetwork()

        val basisToken1Id = basisFuture1.get().result!!.basisTokenId

        val paymentsBeforeUpdate = originator.findScheduledLeasingPaymentsById(basisToken1Id)
        assertEquals(paymentsBeforeUpdate.size, 36)

        // Post an update to the BasisToken with earlyTermination
        originator.startFlow(BurnBasisTokenFlow(basisToken1Id, BurnReasons.Default))
        network.runNetwork()

        originator.startFlow(BurnLeasingPayments(basisToken1Id))
        network.runNetwork()

        val reasons = originator.findBurnReasonsForBasisToken(basisToken1Id)
        assertEquals(1, reasons.size)

        val reason = reasons.single().state.data
        assertEquals(BurnReasons.Default, reason.burnReason)

        val basisTokenUnconsumed = originator.findAllBasisTokens()
        assertEquals(0, basisTokenUnconsumed.size)

        val payments = originator.findScheduledLeasingPaymentsById(basisToken1Id)
        assertEquals(0, payments.size)

    }
}