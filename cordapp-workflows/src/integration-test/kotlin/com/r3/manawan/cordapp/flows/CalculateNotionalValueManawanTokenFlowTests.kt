package com.r3.manawan.cordapp.flows

import com.r3.corda.lib.accounts.workflows.internal.accountService
import com.r3.manawan.cordapp.BasisTokenDataBuilder
import com.r3.manawan.cordapp.ManawanTokenDataBuilder
import com.r3.manawan.cordapp.flows.basistoken.BasisTokenIssueInitiator
import com.r3.manawan.cordapp.flows.manawantoken.ApproveManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.CalculateNotionalValueFlow
import com.r3.manawan.cordapp.flows.manawantoken.CalculateNotionalValueManawanTokenFlow
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.flows.payment.ConfirmPayment
import com.r3.manawan.cordapp.flows.payment.IssueSchedulePayments
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenFinderService
import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.PaymentConfirmation
import com.r3.manawan.cordapp.states.PaymentData
import com.r3.manawan.cordapp.states.PaymentStatus
import java.time.Duration
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import net.corda.core.utilities.getOrThrow
import net.corda.testing.node.TestClock
import org.junit.Test

class CalculateNotionalValueManawanTokenFlowTests : NetworkSetup() {

    val manawanTokenFinderService get() = manawan.services.cordaService(ManawanTokenFinderService::class.java)

    @Test
    fun `calculate the notional value wiht one basis token linked to Manawan Token`() {
        // Create a ManawanToken to fill into
        val manawanTokenFuture = manawan.startFlow(
            ProposeManawanToken(ManawanTokenDataBuilder().withCustomerCrefoScoreBand(100, 200).build())
        )
        network.runNetwork()
        val manawanTokenId = manawanTokenFuture.getOrThrow().result!!

        manawan.startFlow(ApproveManawanToken(manawanTokenId, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
            )
        )
        network.runNetwork()

        var manawanTokenStateAndRef = manawanTokenFinderService.findStateAndRefById(manawanTokenId)

        val investorUUID =
            manawan.services.accountService.accountIdForKey(manawanTokenStateAndRef.state.data.investor.owningKey)
        val manawanUUID =
            manawan.services.accountService.accountIdForKey(manawanTokenStateAndRef.state.data.manawan.owningKey)
        //create investment payment
        val investmentPayment = investor.startFlow(
            IssueSchedulePayments(
                listOf(
                    PaymentData(
                        id = UUID.randomUUID(),
                        type = PaymentStatus.INVESTMENT_PAYMENT,
                        tokenId = manawanTokenStateAndRef.state.data.id,
                        fromAccount = investorUUID!!,
                        toAccount = manawanUUID!!,
                        scheduledDate = LocalDate.now(),
                        scheduledAmount = 111290.0
                    )
                )
            )
        )
        network.runNetwork()
        val investmentPayments = investmentPayment.getOrThrow().result!!.single()

        //approve investment payment amount
        manawan.startFlow(
            ConfirmPayment(
                PaymentConfirmation(
                    id = investmentPayments,
                    paidDate = LocalDate.now(),
                    paidAmount = 111290.0,
                    confirmedByUsername = "Nitesh",
                    paymentLateDays = 0
                )
            )
        )
        network.runNetwork()

        manawan.startFlow(CalculateNotionalValueManawanTokenFlow(manawanTokenStateAndRef))
        network.runNetwork()

        var manawanToken = investor.services.vaultService.queryBy(ManawanToken::class.java).states.single().state.data
        assertEquals(111290.0, manawanToken.notionalValue)

        //after ramp up
        (originator.services.clock as TestClock).advanceBy(Duration.ofDays(300))
        (manawan.services.clock as TestClock).advanceBy(Duration.ofDays(300))
        (investor.services.clock as TestClock).advanceBy(Duration.ofDays(300))
        network.runNetwork()

        manawanTokenStateAndRef = manawanTokenFinderService.findStateAndRefById(manawanTokenId)
        manawan.startFlow(CalculateNotionalValueManawanTokenFlow(manawanTokenStateAndRef))
        network.runNetwork()

        manawanToken = investor.services.vaultService.queryBy(ManawanToken::class.java).states.single().state.data
        assertEquals(5030.8024000000005, manawanToken.notionalValue)
    }

    @Test
    fun `calculate the notional value wiht four basis tokens linked to Manawan Token`() {
        // Create a ManawanToken to fill into
        val manawanTokenFuture = manawan.startFlow(
            ProposeManawanToken(ManawanTokenDataBuilder().withCustomerCrefoScoreBand(100, 200).build())
        )
        network.runNetwork()
        val manawanTokenId = manawanTokenFuture.get().result!!

        manawan.startFlow(ApproveManawanToken(manawanTokenId, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
            )
        )
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
            )
        )
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
            )
        )
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
            )
        )
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
            )
        )
        network.runNetwork()

        val manawanTokenStateAndRef = manawanTokenFinderService.findStateAndRefById(manawanTokenId)

        //after ramp up
        (originator.services.clock as TestClock).advanceBy(Duration.ofDays(300))
        (manawan.services.clock as TestClock).advanceBy(Duration.ofDays(300))
        (investor.services.clock as TestClock).advanceBy(Duration.ofDays(300))
        network.runNetwork()

        manawan.startFlow(CalculateNotionalValueManawanTokenFlow(manawanTokenStateAndRef))
        network.runNetwork()

        val manawanToken = investor.services.vaultService.queryBy(ManawanToken::class.java).states.single().state.data
        assertEquals(25154.032000000003, manawanToken.notionalValue)
    }

    @Test
    fun `calculate the notional value for all Manawan Token`() {
        // Create a ManawanToken to fill into
        val manawanTokenFuture1 = manawan.startFlow(
            ProposeManawanToken(ManawanTokenDataBuilder().withCustomerCrefoScoreBand(100, 200).build())
        )

        val manawanTokenFuture2 = manawan.startFlow(
            ProposeManawanToken(ManawanTokenDataBuilder().withCustomerCrefoScoreBand(600, 700).build())
        )
        network.runNetwork()
        val manawanTokenId1 = manawanTokenFuture1.get().result!!
        val manawanTokenId2 = manawanTokenFuture2.get().result!!

        manawan.startFlow(ApproveManawanToken(manawanTokenId1, "Mr Approver", ApprovalStatus.APPROVED))
        manawan.startFlow(ApproveManawanToken(manawanTokenId2, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
            )
        )
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
            )
        )
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
            )
        )
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
            )
        )
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(650).build()
            )
        )
        network.runNetwork()

        //after ramp up
        (originator.services.clock as TestClock).advanceBy(Duration.ofDays(300))
        (manawan.services.clock as TestClock).advanceBy(Duration.ofDays(300))
        (investor.services.clock as TestClock).advanceBy(Duration.ofDays(300))
        network.runNetwork()

        manawan.startFlow(CalculateNotionalValueFlow())
        network.runNetwork()

        val manawanTokens = investor.services.vaultService.queryBy(ManawanToken::class.java).states
        assertEquals(manawanTokens.size, 2)
        manawanTokens.forEach {
            val token = it.state.data
            if (token.id == manawanTokenId1) assertEquals(20123.229600000002, token.notionalValue)
            else assertEquals(4639.8024000000005, token.notionalValue)
        }
    }
}