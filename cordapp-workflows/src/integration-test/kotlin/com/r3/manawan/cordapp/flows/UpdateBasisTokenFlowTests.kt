package com.r3.manawan.cordapp.flows

import com.r3.manawan.cordapp.BasisTokenDataBuilder
import com.r3.manawan.cordapp.ManawanTokenDataBuilder
import com.r3.manawan.cordapp.flows.accounts.CreateNewManawanAccountFlow
import com.r3.manawan.cordapp.flows.accounts.CreateNewInvestorAccountFlow
import com.r3.manawan.cordapp.flows.accounts.CreateNewOriginatorAccountFlow
import com.r3.manawan.cordapp.flows.basistoken.BasisTokenIssueInitiator
import com.r3.manawan.cordapp.flows.basistoken.PostBasisTokenUpdateInitiator
import com.r3.manawan.cordapp.flows.manawantoken.ApproveManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.BasisTokenIdentifier
import com.r3.manawan.cordapp.states.BasisTokenStatus
import com.r3.manawan.cordapp.states.BasisTokenUpdate
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStateStatus
import java.util.UUID
import java.util.concurrent.Future
import kotlin.test.assertEquals
import net.corda.core.contracts.Amount
import org.junit.Test

class UpdateBasisTokenFlowTests : NetworkSetup() {

    @Test
    fun `ensure that a BasisToken update is visible to Manawan`() {
        // Create required accounts
        manawan.startFlow(CreateNewManawanAccountFlow())
        val originatorAccount = originator.startFlow(CreateNewOriginatorAccountFlow("Originator1"))
        investor.startFlow(CreateNewInvestorAccountFlow(ManawanTokenDataBuilder().investorName))
        network.runNetwork()

        // Create a ManawanToken
        val manawanTokenFuture: Future<FlowResult<UUID>> = manawan.startFlow(
            ProposeManawanToken(
                ManawanTokenDataBuilder().withCustomerCrefoScoreBand(100, 200).build()
            )
        )
        network.runNetwork()

        // Approve the token
        manawan.startFlow(ApproveManawanToken(manawanTokenFuture.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        // Create a BasisToken to fill into the ManawanToken
        val basisTokenData = BasisTokenDataBuilder()
            .withCustomerCrefoScore(150)
            .build()
        val basisFuture: Future<FlowResult<BasisTokenIdentifier>> = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount.get(),
                basisTokenData
            )
        )
        network.runNetwork()

        // Check that the BasisToken has been updated and that the state is propagated to the originator
        val basisTokenId = basisFuture.get().result!!
        var token = originator.findBasisTokenWithId(basisTokenId.basisTokenId)
        assertEquals(BasisTokenStatus.FILLED_INTO_manawan_TOKEN, token.status)
        assertEquals(manawanTokenFuture.get().result, token.manawanTokenId)

        val outstandingClaim = token.getOutstandingClaim()

        // Post an update to the BasisToken
        val paymentAmount = Amount.parseCurrency("123.45 EUR")
        originator.startFlow(
            PostBasisTokenUpdateInitiator(
                originatorAccount.get(),
                basisTokenId.basisTokenId,
                BasisTokenUpdate(paymentAmount.toDecimal(), 0)
            )
        )
        network.runNetwork()

        // Make sure the update is visible to Manawan
        token = manawan.findBasisTokenWithId(basisTokenId.basisTokenId)

        assertEquals(outstandingClaim.minus(paymentAmount), token.getOutstandingClaim())
    }

    @Test
    fun `test update basis token flow`() {
        // Create required accounts
        manawan.startFlow(CreateNewManawanAccountFlow())
        val originatorAccount = originator.startFlow(CreateNewOriginatorAccountFlow("Originator1"))
        investor.startFlow(CreateNewInvestorAccountFlow(ManawanTokenDataBuilder().investorName))
        network.runNetwork()

        // Create a ManawanToken
        val manawanTokenFuture: Future<FlowResult<UUID>> = manawan.startFlow(
            ProposeManawanToken(
                ManawanTokenDataBuilder().withCustomerCrefoScoreBand(100, 200).build()
            )
        )
        network.runNetwork()

        // Approve the token
        manawan.startFlow(ApproveManawanToken(manawanTokenFuture.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        // Create a BasisToken to fill into the ManawanToken
        val basisTokenData = BasisTokenDataBuilder()
            .withCustomerCrefoScore(150)
            .build()
        val basisFuture: Future<FlowResult<BasisTokenIdentifier>> = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount.get(),
                basisTokenData
            )
        )
        network.runNetwork()

        // Check that the BasisToken has been updated and that the state is propagated to the originator
        val basisTokenId = basisFuture.get().result!!
        var token = originator.findBasisTokenWithId(basisTokenId.basisTokenId)
        assertEquals(BasisTokenStatus.FILLED_INTO_manawan_TOKEN, token.status)
        assertEquals(manawanTokenFuture.get().result, token.manawanTokenId)

        val outstandingClaim = token.getOutstandingClaim()

        val payment = originator.findOldestScheduledPaymentById(basisTokenId.basisTokenId)
        val paymentId = payment!!.state.data.id
        assertEquals(payment.state.data.state, PaymentState.SCHEDULED)
        // Post an update to the BasisToken
        val paymentAmount = Amount.parseCurrency("123.45 EUR")
        originator.startFlow(
            PostBasisTokenUpdateInitiator(
                originatorAccount.get(),
                basisTokenId.basisTokenId,
                BasisTokenUpdate(paymentAmount.toDecimal(), 0)
            )
        )
        network.runNetwork()
        val paymentAfterUpdate = originator.findPaymentById(paymentId)
        assertEquals(paymentAfterUpdate!!.state.data.state, PaymentState.CONFIRMED)
        // Make sure the update is visible to Manawan
        token = manawan.findBasisTokenWithId(basisTokenId.basisTokenId)

        assertEquals(outstandingClaim.minus(paymentAmount), token.getOutstandingClaim())
    }

    @Test
    fun `test update basis token flow with late paymnet get yellow status`() {
        // Create required accounts
        manawan.startFlow(CreateNewManawanAccountFlow())
        val originatorAccount = originator.startFlow(CreateNewOriginatorAccountFlow("Originator1"))
        investor.startFlow(CreateNewInvestorAccountFlow(ManawanTokenDataBuilder().investorName))
        network.runNetwork()

        // Create a ManawanToken
        val manawanTokenFuture: Future<FlowResult<UUID>> = manawan.startFlow(
            ProposeManawanToken(
                ManawanTokenDataBuilder().withCustomerCrefoScoreBand(100, 200).build()
            )
        )
        network.runNetwork()

        // Approve the token
        manawan.startFlow(ApproveManawanToken(manawanTokenFuture.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        // Create a BasisToken to fill into the ManawanToken
        val basisTokenData = BasisTokenDataBuilder()
            .withCustomerCrefoScore(150)
            .build()
        val basisFuture: Future<FlowResult<BasisTokenIdentifier>> = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount.get(),
                basisTokenData
            )
        )
        network.runNetwork()

        // Check that the BasisToken has been updated and that the state is propagated to the originator
        val basisTokenId = basisFuture.get().result!!
        var token = originator.findBasisTokenWithId(basisTokenId.basisTokenId)
        assertEquals(BasisTokenStatus.FILLED_INTO_manawan_TOKEN, token.status)
        assertEquals(manawanTokenFuture.get().result, token.manawanTokenId)

        val outstandingClaim = token.getOutstandingClaim()

        // Post an update to the BasisToken
        val paymentAmount = Amount.parseCurrency("123.45 EUR")
        originator.startFlow(
            PostBasisTokenUpdateInitiator(
                originatorAccount.get(),
                basisTokenId.basisTokenId,
                BasisTokenUpdate(paymentAmount.toDecimal(), 12)
            )
        )
        network.runNetwork()

        // Make sure the update is visible to Manawan
        token = manawan.findBasisTokenWithId(basisTokenId.basisTokenId)

        assertEquals(outstandingClaim.minus(paymentAmount), token.getOutstandingClaim())
        assertEquals(token.paymentStateStatus, PaymentStateStatus.GREEN)

        // Post an update to the BasisToken
        val paymentAmount1 = Amount.parseCurrency("123.45 EUR")
        originator.startFlow(
            PostBasisTokenUpdateInitiator(
                originatorAccount.get(),
                basisTokenId.basisTokenId,
                BasisTokenUpdate(paymentAmount1.toDecimal(), 12)
            )
        )
        network.runNetwork()

        // Make sure the update is visible to Manawan
        token = manawan.findBasisTokenWithId(basisTokenId.basisTokenId)
        assertEquals(token.paymentStateStatus, PaymentStateStatus.YELLOW)
    }

    @Test
    fun `test update basis token flow with late paymnet get red status`() {
        // Create required accounts
        manawan.startFlow(CreateNewManawanAccountFlow())
        val originatorAccount = originator.startFlow(CreateNewOriginatorAccountFlow("Originator1"))
        investor.startFlow(CreateNewInvestorAccountFlow(ManawanTokenDataBuilder().investorName))
        network.runNetwork()

        // Create a ManawanToken
        val manawanTokenFuture: Future<FlowResult<UUID>> = manawan.startFlow(
            ProposeManawanToken(
                ManawanTokenDataBuilder().withCustomerCrefoScoreBand(100, 200).build()
            )
        )
        network.runNetwork()

        // Approve the token
        manawan.startFlow(ApproveManawanToken(manawanTokenFuture.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        // Create a BasisToken to fill into the ManawanToken
        val basisTokenData = BasisTokenDataBuilder()
            .withCustomerCrefoScore(150)
            .build()
        val basisFuture: Future<FlowResult<BasisTokenIdentifier>> = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount.get(),
                basisTokenData
            )
        )
        network.runNetwork()

        // Check that the BasisToken has been updated and that the state is propagated to the originator
        val basisTokenId = basisFuture.get().result!!
        var token = originator.findBasisTokenWithId(basisTokenId.basisTokenId)
        assertEquals(BasisTokenStatus.FILLED_INTO_manawan_TOKEN, token.status)
        assertEquals(manawanTokenFuture.get().result, token.manawanTokenId)

        val outstandingClaim = token.getOutstandingClaim()

        // Post an update to the BasisToken
        val paymentAmount = Amount.parseCurrency("123.45 EUR")
        originator.startFlow(
            PostBasisTokenUpdateInitiator(
                originatorAccount.get(),
                basisTokenId.basisTokenId,
                BasisTokenUpdate(paymentAmount.toDecimal(), 12)
            )
        )
        network.runNetwork()

        // Make sure the update is visible to Manawan
        token = manawan.findBasisTokenWithId(basisTokenId.basisTokenId)
        val tokenOriginator1 = originator.findBasisTokenWithId(basisTokenId.basisTokenId)

        assertEquals(outstandingClaim.minus(paymentAmount), token.getOutstandingClaim())
        assertEquals(token.paymentStateStatus, PaymentStateStatus.GREEN)
        assertEquals(tokenOriginator1.paymentStateStatus, PaymentStateStatus.GREEN)

        // Post an update to the BasisToken
        val paymentAmount1 = Amount.parseCurrency("10.45 EUR")
        originator.startFlow(
            PostBasisTokenUpdateInitiator(
                originatorAccount.get(),
                basisTokenId.basisTokenId,
                BasisTokenUpdate(paymentAmount1.toDecimal(), 12)
            )
        )
        network.runNetwork()

        // Make sure the update is visible to Manawan
        token = manawan.findBasisTokenWithId(basisTokenId.basisTokenId)
        val tokenOriginator2 = originator.findBasisTokenWithId(basisTokenId.basisTokenId)
        assertEquals(token.paymentStateStatus, PaymentStateStatus.YELLOW)
        assertEquals(tokenOriginator2.paymentStateStatus, PaymentStateStatus.YELLOW)

        // Post an update to the BasisToken
        val paymentAmount2 = Amount.parseCurrency("10.45 EUR")
        originator.startFlow(
            PostBasisTokenUpdateInitiator(
                originatorAccount.get(),
                basisTokenId.basisTokenId,
                BasisTokenUpdate(paymentAmount2.toDecimal(), 12)
            )
        )
        network.runNetwork()

        // Make sure the update is visible to Manawan
        token = manawan.findBasisTokenWithId(basisTokenId.basisTokenId)
        val tokenOriginator3 = originator.findBasisTokenWithId(basisTokenId.basisTokenId)
        assertEquals(token.paymentStateStatus, PaymentStateStatus.RED)
        assertEquals(tokenOriginator3.paymentStateStatus, PaymentStateStatus.RED)
    }

    @Test
    fun `test update basis token flow with late paymnet when late payment is allowed`() {
        // Create required accounts
        manawan.startFlow(CreateNewManawanAccountFlow())
        val originatorAccount = originator.startFlow(CreateNewOriginatorAccountFlow("Originator1"))
        investor.startFlow(CreateNewInvestorAccountFlow(ManawanTokenDataBuilder().investorName))
        network.runNetwork()

        // Create a ManawanToken
        val manawanTokenFuture: Future<FlowResult<UUID>> = manawan.startFlow(
            ProposeManawanToken(
                ManawanTokenDataBuilder().withCustomerCrefoScoreBand(100, 200).build()
            )
        )
        network.runNetwork()

        // Approve the token
        manawan.startFlow(ApproveManawanToken(manawanTokenFuture.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        // Create a BasisToken to fill into the ManawanToken
        val basisTokenData = BasisTokenDataBuilder()
            .withCustomerCrefoScore(150)
            .build()
        val basisFuture: Future<FlowResult<BasisTokenIdentifier>> = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount.get(),
                basisTokenData
            )
        )
        network.runNetwork()

        // Check that the BasisToken has been updated and that the state is propagated to the originator
        val basisTokenId = basisFuture.get().result!!
        var token = originator.findBasisTokenWithId(basisTokenId.basisTokenId)
        assertEquals(BasisTokenStatus.FILLED_INTO_manawan_TOKEN, token.status)
        assertEquals(manawanTokenFuture.get().result, token.manawanTokenId)

        val outstandingClaim = token.getOutstandingClaim()

        // Post an update to the BasisToken
        val paymentAmount = Amount.parseCurrency("123.45 EUR")
        originator.startFlow(
            PostBasisTokenUpdateInitiator(
                originatorAccount.get(),
                basisTokenId.basisTokenId,
                BasisTokenUpdate(paymentAmount.toDecimal(), 12)
            )
        )
        network.runNetwork()

        // Make sure the update is visible to Manawan
        token = manawan.findBasisTokenWithId(basisTokenId.basisTokenId)

        assertEquals(outstandingClaim.minus(paymentAmount), token.getOutstandingClaim())
        assertEquals(PaymentStateStatus.GREEN, token.paymentStateStatus)

        // Post an update to the BasisToken
        val paymentAmount1 = Amount.parseCurrency("123.45 EUR")
        originator.startFlow(
            PostBasisTokenUpdateInitiator(
                originatorAccount.get(),
                basisTokenId.basisTokenId,
                BasisTokenUpdate(paymentAmount1.toDecimal(), 12)
            )
        )
        network.runNetwork()

        // Make sure the update is visible to Manawan, and that payment state is now YELLOW (late)
        token = manawan.findBasisTokenWithId(basisTokenId.basisTokenId)
        assertEquals(PaymentStateStatus.YELLOW, token.paymentStateStatus)

        // Post an update to the BasisToken
        val paymentAmount2 = Amount.parseCurrency("1 EUR")
        originator.startFlow(
            PostBasisTokenUpdateInitiator(
                originatorAccount.get(),
                basisTokenId.basisTokenId,
                BasisTokenUpdate(paymentAmount2.toDecimal(), 12)
            )
        )
        network.runNetwork()

        // Make sure the update is visible to Manawan, and that payment state is now RED (super-late)
        token = manawan.findBasisTokenWithId(basisTokenId.basisTokenId)
        assertEquals(PaymentStateStatus.RED, token.paymentStateStatus)
    }
}