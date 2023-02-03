package com.r3.manawan.cordapp.flows.payment

import com.r3.manawan.cordapp.BasisTokenDataBuilder
import com.r3.manawan.cordapp.ManawanTokenDataBuilder
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.NetworkSetup
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.accounts.CreateNewManawanAccountFlow
import com.r3.manawan.cordapp.flows.accounts.CreateNewInvestorAccountFlow
import com.r3.manawan.cordapp.flows.basistoken.BasisTokenIssueInitiator
import com.r3.manawan.cordapp.flows.manawantoken.ApproveManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.DefaultPaymentData
import com.r3.manawan.cordapp.states.InsurancePaymentData
import com.r3.manawan.cordapp.states.PaymentConfirmation
import com.r3.manawan.cordapp.states.PaymentData
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.Future
import kotlin.test.assertEquals
import net.corda.core.utilities.getOrThrow
import org.junit.Test

class ConfirmPaymentFlowTests : NetworkSetup() {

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
        val payments = future.getOrThrow()
        assertEquals(StatusCode.SUCCESS.code, payments.code)

        // confirm a payment
        manawan.startFlow(
            ConfirmPayment(
                PaymentConfirmation(
                    id = payments.result!!.single(),
                    paidDate = LocalDate.now(),
                    paidAmount = 11.11,
                    confirmedByUsername = "Plamena",
                    paymentLateDays = 0
                )
            )
        )
        network.runNetwork()

        // make sure investor 1 can see the state
        val confirmPaymentInvestor = investorRepository.findAllByAccountId(investorAccount)
        assertEquals(1, confirmPaymentInvestor.size)
        assertEquals("Plamena", confirmPaymentInvestor.single().state.data.confirmedByUsername)
        assertEquals(PaymentState.CONFIRMED, confirmPaymentInvestor.single().state.data.state)

        // make sure manawan  can see the state
        val confirmPaymentManawan = manawanRepository.findAllByAccountId(manawanAccount)
        assertEquals(1, confirmPaymentManawan.size)
        assertEquals("Plamena", confirmPaymentManawan.single().state.data.confirmedByUsername)
        assertEquals(PaymentState.CONFIRMED, confirmPaymentManawan.single().state.data.state)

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
        val payments = future.getOrThrow()
        assertEquals(StatusCode.SUCCESS.code, payments.code)

        val payment = payments.result!!.first()
        // confirm a payment
        manawan.startFlow(
            ConfirmPayment(
                PaymentConfirmation(
                    id = payment,
                    paidDate = LocalDate.now(),
                    paidAmount = 11.11,
                    confirmedByUsername = "Plamena",
                    paymentLateDays = 0
                )
            )
        )
        network.runNetwork()

        // make sure investor 1 can see the state
        assertEquals(3, investorRepository.findAllByStateForAccount(PaymentState.SCHEDULED, investorAccount).size)
        val confirmPaymentInvestor =
            investorRepository.findAllByStateForAccount(PaymentState.CONFIRMED, investorAccount)
        assertEquals(1, confirmPaymentInvestor.size)
        assertEquals("Plamena", confirmPaymentInvestor.single().state.data.confirmedByUsername)
        assertEquals(PaymentState.CONFIRMED, confirmPaymentInvestor.single().state.data.state)

        // make sure manawan  can see the state
        assertEquals(3, manawanRepository.findAllByStateForAccount(PaymentState.SCHEDULED, investorAccount).size)
        val confirmPaymentManawan =
            investorRepository.findAllByStateForAccount(PaymentState.CONFIRMED, investorAccount)
        assertEquals(1, confirmPaymentManawan.size)
        assertEquals("Plamena", confirmPaymentManawan.single().state.data.confirmedByUsername)
        assertEquals(PaymentState.CONFIRMED, confirmPaymentManawan.single().state.data.state)

        // make sure investor 2 can't see the state
        assertEquals(0, investorRepository.findAllByAccountId(investorAccount2.getOrThrow()).size)
    }


    @Test
    fun `default payments is created & confirmed successfully`() {
        // Create a ManawanToken to fill into
        val manawanTokenFuture = manawan.startFlow(
            ProposeManawanToken(ManawanTokenDataBuilder().build())
        )
        network.runNetwork()

        manawan.startFlow(ApproveManawanToken(manawanTokenFuture.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        val basisTokenData = BasisTokenDataBuilder(originatorId = originatorAccount1).build()
        originator.startFlow(BasisTokenIssueInitiator(originatorAccount1, basisTokenData))
        network.runNetwork()

        // make sure originator 1 can see the token state
        assertEquals(1, originator.findAllBasisTokens(originatorAccount1).size)

        // create default payment state for the above basis token
        val defaultPayments = listOf<DefaultPaymentData>(
            DefaultPaymentData(
                originatorId = originatorAccount1,
                basisTokenId = paymentData1.tokenId,
                paymentAmount = BigDecimal(87878.56)
            )
        )
        val paymentFuture = originator.startFlow(
            CreateDefaultPayments(defaultPayments)
        )
        network.runNetwork()

        val paymentUUID = paymentFuture.getOrThrow()
        assertEquals(StatusCode.SUCCESS.code, paymentUUID.code)

        // confirm a payment
        manawan.startFlow(
            ConfirmPayment(
                PaymentConfirmation(
                    id = paymentUUID.result!!.single(),
                    paidDate = LocalDate.now(),
                    paidAmount = 11.11,
                    confirmedByUsername = "Plamena",
                    paymentLateDays = 0
                )
            )
        )
        network.runNetwork()

        val confirmPaymentOriginator =
            originatorRepository.findAllByStateForAccount(PaymentState.CONFIRMED, originatorAccount1)
        assert(confirmPaymentOriginator.size == 1)
        assert(confirmPaymentOriginator.single().state.data.state == PaymentState.CONFIRMED)
        assert(confirmPaymentOriginator.single().state.data.type == PaymentStatus.DEFAULT_PAYMENT)

        val confirmPaymentManawan =
            manawanRepository.findAllByStateForAccount(PaymentState.CONFIRMED, originatorAccount1)
        assert(confirmPaymentManawan.size == 1)
        assert(confirmPaymentManawan.single().state.data.state == PaymentState.CONFIRMED)
        assert(confirmPaymentManawan.single().state.data.type == PaymentStatus.DEFAULT_PAYMENT)
    }

    @Test
    fun `insurance payments is created & confirmed successfully`() {
        // Create a ManawanToken to fill into
        val manawanTokenFuture = manawan.startFlow(
            ProposeManawanToken(ManawanTokenDataBuilder().build())
        )
        network.runNetwork()

        manawan.startFlow(ApproveManawanToken(manawanTokenFuture.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        val basisTokenData = BasisTokenDataBuilder(originatorId = originatorAccount1).build()
        originator.startFlow(BasisTokenIssueInitiator(originatorAccount1, basisTokenData))
        network.runNetwork()

        // make sure originator 1 can see the token state
        assertEquals(1, originator.findAllBasisTokens(originatorAccount1).size)

        // create default payment state for the above basis token
        val insurancePayments = listOf<InsurancePaymentData>(
            InsurancePaymentData(
                originatorId = originatorAccount1,
                basisTokenId = paymentData1.tokenId,
                paymentAmount = BigDecimal(87878.56)
            )
        )
        val paymentFuture = originator.startFlow(
            CreateInsurancePayments(insurancePayments)
        )
        network.runNetwork()

        val paymentUUID = paymentFuture.getOrThrow()
        assertEquals(StatusCode.SUCCESS.code, paymentUUID.code)

        // confirm a payment
        manawan.startFlow(
            ConfirmPayment(
                PaymentConfirmation(
                    id = paymentUUID.result!!.single(),
                    paidDate = LocalDate.now(),
                    paidAmount = 11.11,
                    confirmedByUsername = "Plamena",
                    paymentLateDays = 0
                )
            )
        )
        network.runNetwork()

        val confirmPaymentOriginator =
            originatorRepository.findAllByStateForAccount(PaymentState.CONFIRMED, originatorAccount1)
        assert(confirmPaymentOriginator.size == 1)
        assert(confirmPaymentOriginator.single().state.data.state == PaymentState.CONFIRMED)
        assert(confirmPaymentOriginator.single().state.data.type == PaymentStatus.EARLY_REPAYMENT)

        val confirmPaymentManawan =
            manawanRepository.findAllByStateForAccount(PaymentState.CONFIRMED, originatorAccount1)
        assert(confirmPaymentManawan.size == 1)
        assert(confirmPaymentManawan.single().state.data.state == PaymentState.CONFIRMED)
        assert(confirmPaymentManawan.single().state.data.type == PaymentStatus.EARLY_REPAYMENT)
    }
}