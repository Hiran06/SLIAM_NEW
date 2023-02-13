package com.r3.manawan.cordapp.flows.payment

import com.r3.manawan.cordapp.BasisTokenDataBuilder
import com.r3.manawan.cordapp.ManawanTokenDataBuilder
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.NetworkSetup
import com.r3.manawan.cordapp.flows.basistoken.BasisTokenIssueInitiator
import com.r3.manawan.cordapp.flows.basistoken.PostBasisTokenUpdateInitiator
import com.r3.manawan.cordapp.flows.manawantoken.ApproveManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.services.basistoken.BasisTokenFinderService
import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.BasisTokenIdentifier
import com.r3.manawan.cordapp.states.BasisTokenStatus
import com.r3.manawan.cordapp.states.BasisTokenUpdate
import com.r3.manawan.cordapp.states.PaymentState
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.Future
import kotlin.test.assertEquals
import net.corda.core.contracts.Amount
import org.junit.Test

class CreateLeasingPaymentsFlowTest : NetworkSetup()  {

    private val originatorBasisTokenFinderService get() = originator.services.cordaService(BasisTokenFinderService::class.java)

    @Test
    fun `test create Monthly Leasing Payments after updating 2 out of 3 basis tokens`() {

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

        // Create 3 BasisToken to fill into the ManawanToken
        val basisTokenData = BasisTokenDataBuilder()
            .withCustomerCrefoScore(150)
            .withOriginator(originatorAccount1)
            .build()
        val basisFuture1: Future<FlowResult<BasisTokenIdentifier>> = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                basisTokenData
            )
        )
        val basisFuture2: Future<FlowResult<BasisTokenIdentifier>> = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                basisTokenData
            )
        )
        val basisFuture3: Future<FlowResult<BasisTokenIdentifier>> = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                basisTokenData
            )
        )
        network.runNetwork()

        // Check that the BasisToken has been updated and that the state is propagated to the originator
        val basisTokenId1 = basisFuture1.get().result!!
        val basisTokenId2 = basisFuture2.get().result!!
        val basisTokenId3 = basisFuture3.get().result!!
        var token1 = originator.findBasisTokenWithId(basisTokenId1.basisTokenId)
        assertEquals(BasisTokenStatus.FILLED_INTO_manawan_TOKEN, token1.status)
        assertEquals(manawanTokenFuture.get().result, token1.manawanTokenId)

        val outstandingClaim1 = token1.getOutstandingClaim()

        val payment1 = originatorBasisTokenFinderService.findOldestScheduledPaymentById(basisTokenId1.basisTokenId)
        val paymentId1 = payment1!!.state.data.id
        assertEquals(payment1.state.data.state, PaymentState.SCHEDULED)

        val payment2 = originatorBasisTokenFinderService.findOldestScheduledPaymentById(basisTokenId2.basisTokenId)
        val paymentId2 = payment2!!.state.data.id
        val payment3 = originatorBasisTokenFinderService.findOldestScheduledPaymentById(basisTokenId3.basisTokenId)
        val paymentId3 = payment3!!.state.data.id

        // Post an update to the BasisTokens
        val paymentAmount1 = Amount.parseCurrency("100.00 EUR")
        val paymentAmount2 = Amount.parseCurrency("200.00 EUR")
        originator.startFlow(
            PostBasisTokenUpdateInitiator(
                originatorAccount1,
                basisTokenId1.basisTokenId,
                BasisTokenUpdate(paymentAmount1.toDecimal(), 0),
                LocalDate.of(2022, 1, 1)
            )
        )
        originator.startFlow(
            PostBasisTokenUpdateInitiator(
                originatorAccount1,
                basisTokenId2.basisTokenId,
                BasisTokenUpdate(paymentAmount2.toDecimal(), 0),
                LocalDate.of(2022, 1, 1)
            )
        )
        // post update to the third token with current date
        originator.startFlow(
            PostBasisTokenUpdateInitiator(
                originatorAccount1,
                basisTokenId3.basisTokenId,
                BasisTokenUpdate(paymentAmount2.toDecimal(), 0)
            )
        )
        network.runNetwork()
        val paymentAfterUpdate1 = originator.findPaymentById(paymentId1)
        assertEquals(paymentAfterUpdate1!!.state.data.state, PaymentState.CONFIRMED)
        // Make sure the update is visible to Manawan
        token1 = manawan.findBasisTokenWithId(basisTokenId1.basisTokenId)

        assertEquals(outstandingClaim1.minus(paymentAmount1), token1.getOutstandingClaim())

        val paymentAfterUpdate2 = originator.findPaymentById(paymentId2)
        val paymentAfterUpdate3 = originator.findPaymentById(paymentId3)

        // Create Monthly Payment
        val montlyLeasingPayment: Future<FlowResult<List<UUID>>> =
            originator.startFlow(CreateLeasingPayments(originatorAccount1, LocalDate.of(2022, 1, 1)))
        val montlyLeasingPaymentNow: Future<FlowResult<List<UUID>>> =
            originator.startFlow(CreateLeasingPayments(originatorAccount1))
        network.runNetwork()

        val paymentId = montlyLeasingPayment.get().result!!.get(0)
        val paymentIdNow = montlyLeasingPaymentNow.get().result!!.get(0)
        val payment = originator.findPaymentById(paymentId)
        val paymentNow = originator.findPaymentById(paymentIdNow)
        assertEquals(payment!!.state.data.state, PaymentState.SCHEDULED)
        assertEquals(paymentNow!!.state.data.state, PaymentState.SCHEDULED)
        assertEquals(
            payment.state.data.scheduledAmount,
            paymentAfterUpdate1.state.data.paidAmount.plus(paymentAfterUpdate2!!.state.data.paidAmount)
        )
        assertEquals(
            paymentNow.state.data.scheduledAmount,
            paymentAfterUpdate3!!.state.data.paidAmount
        )
    }

    @Test
    fun `test create Monthly Leasing Payments after posting 2 updates to 1 token`() {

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
            .withOriginator(originatorAccount1)
            .build()
        val basisFuture1: Future<FlowResult<BasisTokenIdentifier>> = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                basisTokenData
            )
        )
        network.runNetwork()

        // Check that the BasisToken has been updated and that the state is propagated to the originator
        val basisTokenId1 = basisFuture1.get().result!!
        val token = originator.findBasisTokenWithId(basisTokenId1.basisTokenId)
        assertEquals(BasisTokenStatus.FILLED_INTO_manawan_TOKEN, token.status)
        assertEquals(manawanTokenFuture.get().result, token.manawanTokenId)

        val payment1 = originatorBasisTokenFinderService.findOldestScheduledPaymentById(basisTokenId1.basisTokenId)
        val paymentId1 = payment1!!.state.data.id
        assertEquals(payment1.state.data.state, PaymentState.SCHEDULED)

        // Post an update to the BasisTokens
        val paymentAmount1 = Amount.parseCurrency("100.00 EUR")
        originator.startFlow(
            PostBasisTokenUpdateInitiator(
                originatorAccount1,
                basisTokenId1.basisTokenId,
                BasisTokenUpdate(paymentAmount1.toDecimal(), 0),
                LocalDate.of(2022, 1, 1)
            )
        )
        network.runNetwork()
        val paymentAfterUpdate1 = originator.findPaymentById(paymentId1)
        assertEquals(paymentAfterUpdate1!!.state.data.state, PaymentState.CONFIRMED)

        val payment2 = originatorBasisTokenFinderService.findOldestScheduledPaymentById(basisTokenId1.basisTokenId)
        val paymentId2 = payment2!!.state.data.id
        assertEquals(payment2.state.data.state, PaymentState.SCHEDULED)
        // Post another update
        originator.startFlow(
            PostBasisTokenUpdateInitiator(
                originatorAccount1,
                basisTokenId1.basisTokenId,
                BasisTokenUpdate(paymentAmount1.toDecimal(), 0),
                LocalDate.of(2022, 1, 1)
            )
        )
        network.runNetwork()
        val paymentAfterUpdate2 = originator.findPaymentById(paymentId2)
        assertEquals(paymentAfterUpdate2!!.state.data.state, PaymentState.CONFIRMED)

        // Create Monthly Payment
        val montlyLeasingPayment: Future<FlowResult<List<UUID>>> =
            originator.startFlow(CreateLeasingPayments(originatorAccount1, LocalDate.of(2022, 1, 1)))
        network.runNetwork()

        val paymentId = montlyLeasingPayment.get().result!!.get(0)
        val payment = originator.findPaymentById(paymentId)
        assertEquals(payment!!.state.data.state, PaymentState.SCHEDULED)
        assertEquals(
            payment.state.data.scheduledAmount,
            paymentAfterUpdate1.state.data.paidAmount.plus(paymentAfterUpdate2.state.data.paidAmount)
        )
    }
}
