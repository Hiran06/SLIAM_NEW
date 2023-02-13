package com.r3.manawan.cordapp.flows

import com.r3.manawan.cordapp.BasisTokenDataBuilder
import com.r3.manawan.cordapp.ManawanTokenDataBuilder
import com.r3.manawan.cordapp.flows.basistoken.BasisTokenIssueInitiator
import com.r3.manawan.cordapp.flows.manawantoken.ApproveManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.CalculateNotionalValueManawanTokenFlow
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenCalculationService
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenFinderService
import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.ManawanToken
import java.time.Duration
import java.time.LocalDate
import kotlin.test.assertEquals
import net.corda.core.utilities.getOrThrow
import net.corda.testing.node.TestClock
import org.junit.Test

class CalculateAmortisationTests : NetworkSetup() {

    val manawanTokenFinderService get() = manawan.services.cordaService(ManawanTokenFinderService::class.java)
    val manawanTokenCalculationService get() = manawan.services.cordaService(ManawanTokenCalculationService::class.java)

    @Test
    fun `calculate the amortisation with one basis token linked to Manawan Token`() {
        // Create a ManawanToken to fill into
        val manawanTokenFuture = manawan.startFlow(
            ProposeManawanToken(ManawanTokenDataBuilder().withCustomerCrefoScoreBand(100, 200)
                .withCustomStartDateAndRampUpPeriod(LocalDate.now().minusMonths(7), 6).build())
        )
        network.runNetwork()
        val manawanTokenId = manawanTokenFuture.getOrThrow().result!!

        manawan.startFlow(ApproveManawanToken(manawanTokenId, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        (originator.services.clock as TestClock).advanceBy(Duration.ofDays(-300))
        (manawan.services.clock as TestClock).advanceBy(Duration.ofDays(-300))
        (investor.services.clock as TestClock).advanceBy(Duration.ofDays(-300))
        network.runNetwork()

        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
            )
        )
        network.runNetwork()

        var manawanTokenStateAndRef = manawanTokenFinderService.findStateAndRefById(manawanTokenId)

        (originator.services.clock as TestClock).advanceBy(Duration.ofDays(300))
        (manawan.services.clock as TestClock).advanceBy(Duration.ofDays(300))
        (investor.services.clock as TestClock).advanceBy(Duration.ofDays(300))
        network.runNetwork()

        // calculate the notional value of the manawan token
        manawan.startFlow(CalculateNotionalValueManawanTokenFlow(manawanTokenStateAndRef))
        network.runNetwork()

        val token1 =
            investor.services.vaultService.queryBy(ManawanToken::class.java).states.single().state.data
        val residualValue1 = manawanTokenCalculationService.calculateResidualValue(manawanTokenId)

        // calculate the notional value for the second time
        (originator.services.clock as TestClock).advanceBy(Duration.ofDays(31))
        (manawan.services.clock as TestClock).advanceBy(Duration.ofDays(31))
        (investor.services.clock as TestClock).advanceBy(Duration.ofDays(31))
        network.runNetwork()

        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
            )
        )
        network.runNetwork()
        manawanTokenStateAndRef = manawanTokenFinderService.findStateAndRefById(manawanTokenId)
        manawan.startFlow(CalculateNotionalValueManawanTokenFlow(manawanTokenStateAndRef))
        network.runNetwork()

        val token2 =
            investor.services.vaultService.queryBy(ManawanToken::class.java).states.single().state.data
        val residualValue2 = manawanTokenCalculationService.calculateResidualValue(manawanTokenId)

        val amortisationPayments = manawan.findAmortisationPaymentsById(manawanTokenId)

        assertEquals(amortisationPayments.size, 2)

        // GT created 7 months ago with LeasingTerm 36 months
        assertEquals(
            amortisationPayments.get(0).state.data.scheduledAmount,
            (token1.notionalValue!! - residualValue1.toDouble()) / 29
        )
        assertEquals(
            amortisationPayments.get(1).state.data.scheduledAmount,
            (token2.notionalValue!! - residualValue2.toDouble()) / 28
        )
    }
}
