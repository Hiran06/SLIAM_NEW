package com.r3.manawan.cordapp.flows.payment

import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.NetworkSetup
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.accounts.CreateNewManawanAccountFlow
import com.r3.manawan.cordapp.flows.accounts.CreateNewInvestorAccountFlow
import com.r3.manawan.cordapp.flows.accounts.CreateNewOriginatorAccountFlow
import com.r3.manawan.cordapp.states.PaymentData
import com.r3.manawan.cordapp.states.PaymentStatus
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.Future
import kotlin.test.assertEquals
import net.corda.core.utilities.getOrThrow
import org.junit.Test

class IssueSchedulePaymentsFlowTests : NetworkSetup() {

    private val paymentData1 = PaymentData(
        type = PaymentStatus.COUPON_PAYMENT,
        tokenId = UUID.randomUUID(),
        fromAccount = UUID.randomUUID(),
        toAccount = UUID.randomUUID(),
        scheduledDate = LocalDate.now(),
        scheduledAmount = 11.11
    )

    private val paymentData2 = paymentData1.copy(scheduledAmount = 22.22)
    private val paymentData3 = paymentData1.copy(scheduledAmount = 33.33)
    private val paymentData4 = paymentData1.copy(scheduledAmount = 44.44)

    @Test
    fun `create Payment and make sure it is scoped to originator`() {
        // Create required accounts
        val manawanAccountFuture = manawan.startFlow(CreateNewManawanAccountFlow())
        val originatorAccountFuture = originator.startFlow(CreateNewOriginatorAccountFlow("Originator1"))
        val originatorAccount2 = originator.startFlow(CreateNewOriginatorAccountFlow("Originator2"))
        network.runNetwork()
        val manawanAccount = manawanAccountFuture.getOrThrow()
        val originatorAccount = originatorAccountFuture.getOrThrow()

        // initiate a payment
        val future: Future<FlowResult<List<UUID>>> = manawan.startFlow(
            IssueSchedulePayments(
                listOf(
                    paymentData1.copy(fromAccount = manawanAccount, toAccount = originatorAccount)
                )
            )
        )
        network.runNetwork()
        assertEquals(StatusCode.SUCCESS.code, future.getOrThrow().code)

        // make sure originator 1 can see the state
        assertEquals(1, originatorRepository.findAllByAccountId(originatorAccount).size)

        // make sure manawan  can see the state
        assertEquals(1, manawanRepository.findAllByAccountId(manawanAccount).size)

        // make sure originator 2 can't see the state
        assertEquals(0, originatorRepository.findAllByAccountId(originatorAccount2.getOrThrow()).size)
    }

    @Test
    fun `create four payments and make sure it is scoped to originator`() {
        // Create required accounts
        val manawanAccountFuture = manawan.startFlow(CreateNewManawanAccountFlow())
        val originatorAccountFuture = originator.startFlow(CreateNewOriginatorAccountFlow("Originator1"))
        val originatorAccount2 = originator.startFlow(CreateNewOriginatorAccountFlow("Originator2"))
        network.runNetwork()
        val manawanAccount = manawanAccountFuture.getOrThrow()
        val originatorAccount = originatorAccountFuture.getOrThrow()

        // initiate a payment
        val future: Future<FlowResult<List<UUID>>> = manawan.startFlow(
            IssueSchedulePayments(
                listOf(
                    paymentData1.copy(fromAccount = manawanAccount, toAccount = originatorAccount),
                    paymentData2.copy(fromAccount = manawanAccount, toAccount = originatorAccount),
                    paymentData3.copy(fromAccount = manawanAccount, toAccount = originatorAccount),
                    paymentData4.copy(fromAccount = manawanAccount, toAccount = originatorAccount)
                )
            )
        )
        network.runNetwork()
        assertEquals(StatusCode.SUCCESS.code, future.getOrThrow().code)

        // make sure originator 1 can see the state
        assertEquals(4, originatorRepository.findAllByAccountId(originatorAccount).size)

        // make sure manawan  can see the state
        assertEquals(4, manawanRepository.findAllByAccountId(manawanAccount).size)

        // make sure originator 2 can't see the state
        assertEquals(0, originatorRepository.findAllByAccountId(originatorAccount2.getOrThrow()).size)
    }

    @Test
    fun `create Payment and make sure it is scoped to investor`() {
        // Create required accounts
        val manawanAccountFuture = manawan.startFlow(CreateNewManawanAccountFlow())
        val investorAccountFuture = investor.startFlow(CreateNewInvestorAccountFlow("Investor1"))
        val investorAccount2 = investor.startFlow(CreateNewInvestorAccountFlow("Investor2"))
        network.runNetwork()
        val manawanAccount = manawanAccountFuture.getOrThrow()
        val investorAccount = investorAccountFuture.getOrThrow()

        // initiate a payment
        val future: Future<FlowResult<List<UUID>>> = manawan.startFlow(
            IssueSchedulePayments(
                listOf(
                    paymentData1.copy(fromAccount = manawanAccount, toAccount = investorAccount)
                )
            )
        )
        network.runNetwork()
        assertEquals(StatusCode.SUCCESS.code, future.getOrThrow().code)

        // make sure investor 1 can see the state
        assertEquals(1, investorRepository.findAllByAccountId(investorAccount).size)

        // make sure manawan  can see the state
        assertEquals(1, manawanRepository.findAllByAccountId(manawanAccount).size)

        // make sure investor 2 can't see the state
        assertEquals(0, investorRepository.findAllByAccountId(investorAccount2.getOrThrow()).size)
    }

    @Test
    fun `create four payments and make sure it is scoped to investor`() {
        // Create required accounts
        val manawanAccountFuture = manawan.startFlow(CreateNewManawanAccountFlow())
        val investorAccountFuture = investor.startFlow(CreateNewInvestorAccountFlow("Investor1"))
        val investorAccount2 = investor.startFlow(CreateNewInvestorAccountFlow("Investor2"))
        network.runNetwork()
        val manawanAccount = manawanAccountFuture.getOrThrow()
        val investorAccount = investorAccountFuture.getOrThrow()

        // initiate a payment
        val future: Future<FlowResult<List<UUID>>> = manawan.startFlow(
            IssueSchedulePayments(
                listOf(
                    paymentData1.copy(fromAccount = manawanAccount, toAccount = investorAccount),
                    paymentData2.copy(fromAccount = manawanAccount, toAccount = investorAccount),
                    paymentData3.copy(fromAccount = manawanAccount, toAccount = investorAccount),
                    paymentData4.copy(fromAccount = manawanAccount, toAccount = investorAccount)
                )
            )
        )
        network.runNetwork()
        assertEquals(StatusCode.SUCCESS.code, future.getOrThrow().code)

        // make sure investor 1 can see the states
        assertEquals(4, investorRepository.findAllByAccountId(investorAccount).size)

        // make sure manawan  can see the states
        assertEquals(4, manawanRepository.findAllByAccountId(manawanAccount).size)

        // make sure investor 2 can't see the states
        assertEquals(0, investorRepository.findAllByAccountId(investorAccount2.getOrThrow()).size)
    }
}