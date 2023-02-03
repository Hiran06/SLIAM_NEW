package com.r3.manawan.cordapp.flows

import com.r3.manawan.cordapp.BasisTokenDataBuilder
import com.r3.manawan.cordapp.ManawanTokenDataBuilder
import com.r3.manawan.cordapp.flows.basistoken.BasisTokenIssueInitiator
import com.r3.manawan.cordapp.flows.manawantoken.ApproveManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.UpdateManawanTokenAnalytics
import com.r3.manawan.cordapp.states.ApprovalStatus
import java.util.UUID
import java.util.concurrent.Future
import kotlin.test.assertEquals
import org.junit.Test

class UpdateManawanTokenAnalyticsTests : NetworkSetup() {

    @Test
    fun `ensure weighted crefo score is updated`() {
        val manawanFuture1: Future<FlowResult<UUID>> = manawan.startFlow(
            ProposeManawanToken(
                ManawanTokenDataBuilder().withCustomerCrefoScoreBand(100, 200).build()
            )
        )
        val manawanFuture2: Future<FlowResult<UUID>> = manawan.startFlow(
            ProposeManawanToken(
                ManawanTokenDataBuilder().withCustomerCrefoScoreBand(201, 300).build()
            )
        )
        val manawanFuture3: Future<FlowResult<UUID>> = manawan.startFlow(
            ProposeManawanToken(
                ManawanTokenDataBuilder().withCustomerCrefoScoreBand(301, 400).build()
            )
        )

        val manawanFuture4: Future<FlowResult<UUID>> = manawan.startFlow(
            ProposeManawanToken(
                ManawanTokenDataBuilder().withCustomerCrefoScoreBand(401, 500).build()
            )
        )

        network.runNetwork()

        manawan.startFlow(ApproveManawanToken(manawanFuture1.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        manawan.startFlow(ApproveManawanToken(manawanFuture2.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        manawan.startFlow(ApproveManawanToken(manawanFuture3.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        manawan.startFlow(ApproveManawanToken(manawanFuture4.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        // Create BasisTokens to fill into each ManawanToken
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
            )
        )
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(250).build()
            )
        )
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(350).build()
            )
        )
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(120).build()
            )
        )
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(165).build()
            )
        )
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(178).build()
            )
        )

        network.runNetwork()

        val analyticsFuture: Future<FlowResult<List<UUID>>> = manawan.startFlow(UpdateManawanTokenAnalytics())
        network.runNetwork()

        val analyticsResult = analyticsFuture.get().result!!
        assertEquals(4, analyticsResult.size)

        val manawanToken1 = manawan.findManawanTokenWithId(id = manawanFuture1.get().result!!)
        assertEquals(manawanToken1.weightedCrefoScore, 153.25)

        val manawanToken2 = manawan.findManawanTokenWithId(id = manawanFuture2.get().result!!)
        assertEquals(manawanToken2.weightedCrefoScore, 250.toDouble())

        val manawanToken3 = manawan.findManawanTokenWithId(id = manawanFuture3.get().result!!)
        assertEquals(manawanToken3.weightedCrefoScore, 350.toDouble())

        val manawanToken4 = manawan.findManawanTokenWithId(id = manawanFuture4.get().result!!)
        assertEquals(manawanToken4.weightedCrefoScore, 0.0)
    }
}