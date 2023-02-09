package com.r3.manawan.cordapp.flows.payment

import com.r3.manawan.cordapp.BasisTokenDataBuilder
import com.r3.manawan.cordapp.ManawanTokenDataBuilder
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.NetworkSetup
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.basistoken.BasisTokenIssueInitiator
import com.r3.manawan.cordapp.flows.manawantoken.ApproveManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.PaymentStatus
import java.util.UUID
import java.util.concurrent.Future
import kotlin.test.assertEquals
import net.corda.core.utilities.getOrThrow
import org.junit.Test

class CreatePendingPaymentsFlowTests : NetworkSetup() {

    @Test
    fun `create Pending Payments to originator`() {

        // Create a ManawanToken to fill into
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
        network.runNetwork()

        manawan.startFlow(ApproveManawanToken(manawanFuture1.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        manawan.startFlow(ApproveManawanToken(manawanFuture2.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        manawan.startFlow(ApproveManawanToken(manawanFuture3.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        // Create basis tokens
        // 3 Basis tokens for Originator1 to fill into 2 manawan tokens
        // 2 Basis tokens for Originator2 to fill into 1 manawan token

        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).withOriginator(originatorAccount1).build()
            )
        )
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).withOriginator(originatorAccount1).build()
            )
        )
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(250).withOriginator(originatorAccount1).build()
            )
        )
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount2,
                BasisTokenDataBuilder().withCustomerCrefoScore(350).withOriginator(originatorAccount2).build()
            )
        )
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount2,
                BasisTokenDataBuilder().withCustomerCrefoScore(350).withOriginator(originatorAccount2).build()
            )
        )
        network.runNetwork()

        // create payments
        val payments1: Future<FlowResult<List<UUID>>> = manawan.startFlow(CreatePendingPayments(originatorAccount1))
        val payments2: Future<FlowResult<List<UUID>>> = manawan.startFlow(CreatePendingPayments(originatorAccount2))
        network.runNetwork()

        assertEquals(StatusCode.SUCCESS.code, payments1.getOrThrow().code)
        assertEquals(StatusCode.SUCCESS.code, payments2.getOrThrow().code)

        // make sure Originator1 has 2 payments for the 2 manawan tokens
        assertEquals(
            2,
            originatorRepository.findAllByTypeForAccount(PaymentStatus.INVESTMENT_RELEASE, originatorAccount1).size
        )

        // make sure Originator1 has 2 payment for the 2 basis tokens filled into 1 manawanToken
        assertEquals(
            1,
            originatorRepository.findAllByTypeForAccount(PaymentStatus.INVESTMENT_RELEASE, originatorAccount2).size
        )
    }
}
