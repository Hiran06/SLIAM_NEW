package com.r3.manawan.cordapp.flows

import com.r3.corda.lib.accounts.workflows.internal.accountService
import com.r3.manawan.cordapp.BasisTokenDataBuilder
import com.r3.manawan.cordapp.ManawanTokenDataBuilder
import com.r3.manawan.cordapp.flows.basistoken.BasisTokenIssueInitiator
import com.r3.manawan.cordapp.flows.basistoken.PostBasisTokenUpdateInitiator
import com.r3.manawan.cordapp.flows.manawantoken.ApproveManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.BurnManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.CalculateCashValueManawanTokenFlow
import com.r3.manawan.cordapp.flows.manawantoken.CalculateNotionalValueFlow
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.flows.payment.ConfirmPayment
import com.r3.manawan.cordapp.flows.payment.CreateAmortisationPayments
import com.r3.manawan.cordapp.flows.payment.CreateLeasingPayments
import com.r3.manawan.cordapp.flows.payment.CreatePendingPayments
import com.r3.manawan.cordapp.flows.payment.IssueSchedulePayments
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenCalculationService
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenFinderService
import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.BasisTokenIdentifier
import com.r3.manawan.cordapp.states.BasisTokenUpdate
import com.r3.manawan.cordapp.states.BurnReasons
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.PaymentConfirmation
import com.r3.manawan.cordapp.states.PaymentData
import com.r3.manawan.cordapp.states.PaymentStatus
import java.math.BigDecimal
import java.time.Duration
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.Future
import kotlin.test.assertEquals
import net.corda.core.contracts.Amount
import net.corda.core.node.services.Vault
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.builder
import net.corda.core.utilities.getOrThrow
import net.corda.testing.node.TestClock
import org.junit.Test

class RemainingCashDistributionFlowTests: NetworkSetup(true) {

    val manawanTokenCalculationService get() = manawan.services.cordaService(ManawanTokenCalculationService::class.java)
    val manawanTokenFinderService get() = manawan.services.cordaService(ManawanTokenFinderService::class.java)

    @Test
    fun `100% remaining cash distribution to investor`() {
        // Create a ManawanToken to fill into
        val manawanTokenFuture = manawan.startFlow(
            ProposeManawanToken(ManawanTokenDataBuilder().withCustomerCrefoScoreBand(100, 200)
                .build())
        )
        network.runNetwork()
        val manawanTokenId = manawanTokenFuture.getOrThrow().result!!

        manawan.startFlow(ApproveManawanToken(manawanTokenId, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        val basisFuture1 = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).withOriginator(originatorId = originatorAccount1).build()
            )
        )
        network.runNetwork()

        val basisTokenId1 = basisFuture1.get().result!!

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

        manawan.startFlow(CalculateNotionalValueFlow())
        network.runNetwork()

        // confirm platform fees
        val platformFeesPayments = manawanRepository.findAllStateAndRefForPayments()
            .filter { it.state.data.type == PaymentStatus.PLATFORM_MONTHLY_RUNNING_FEE }
        platformFeesPayments.forEach {
            val confirmPaymentFuture = manawan.startFlow(
                ConfirmPayment(
                    PaymentConfirmation(
                        id = it.state.data.id,
                        paidDate = LocalDate.now(),
                        paidAmount = it.state.data.scheduledAmount,
                        confirmedByUsername = "Nitesh",
                        paymentLateDays = 0
                    )
                )
            )
            network.runNetwork()
            confirmPaymentFuture.getOrThrow()
        }

        // Create Leasing Monthly Payment
        val monthlyLeasingPayment: Future<FlowResult<List<UUID>>> =
            originator.startFlow(CreateLeasingPayments(originatorAccount1, LocalDate.of(2022, 1, 1)))
        network.runNetwork()

        // approve leasing payments
        monthlyLeasingPayment.get().result!!.forEach {
            val paymentStates =
                manawanRepository.findStateAndRefByIdPayment(it)
            val confirmPaymentFuture = manawan.startFlow(
                ConfirmPayment(
                    PaymentConfirmation(
                        id = paymentStates!!.state.data.id,
                        paidDate = LocalDate.now(),
                        paidAmount = paymentStates.state.data.scheduledAmount,
                        confirmedByUsername = "Nitesh",
                        paymentLateDays = 0
                    )
                )
            )
            network.runNetwork()
            confirmPaymentFuture.getOrThrow()
        }

        // create investment payment
        val manawanToken = manawanRepository.findAllStateAndRefForManawanToken()
            .filter { it.state.data.id == manawanTokenFuture.get().result }
        val investorUUID =
            manawan.services.accountService.accountIdForKey(manawanToken.single().state.data.investor.owningKey)
        val manawanUUID =
            manawan.services.accountService.accountIdForKey(manawanToken.single().state.data.manawan.owningKey)
        val investmentPayment = investor.startFlow(
            IssueSchedulePayments(
                listOf(
                    PaymentData(
                        id = UUID.randomUUID(),
                        type = PaymentStatus.INVESTMENT_PAYMENT,
                        tokenId = manawanTokenFuture.get().result!!,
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

        val couponPaymentStates = manawanRepository.findAllStateAndRefForPayments()
            .filter { it.state.data.type == PaymentStatus.COUPON_PAYMENT }

        //approve coupon payment
        manawan.startFlow(
            ConfirmPayment(
                PaymentConfirmation(
                    id = couponPaymentStates.single().state.data.id,
                    paidDate = LocalDate.now(),
                    paidAmount = couponPaymentStates.single().state.data.scheduledAmount,
                    confirmedByUsername = "Nitesh",
                    paymentLateDays = 0
                )
            )
        )
        network.runNetwork()

        // create investment release payments
        val investmentReleasePayments: Future<FlowResult<List<UUID>>> =
            manawan.startFlow(CreatePendingPayments(originatorAccount1))
        network.runNetwork()

        // approve investmentReleasePayments
        investmentReleasePayments.get().result!!.forEach {
            val paymentStates =
                manawanRepository.findStateAndRefByIdPayment(it)
            val confirmPaymentFuture = manawan.startFlow(
                ConfirmPayment(
                    PaymentConfirmation(
                        id = paymentStates!!.state.data.id,
                        paidDate = LocalDate.now(),
                        paidAmount = paymentStates.state.data.scheduledAmount,
                        confirmedByUsername = "Nitesh",
                        paymentLateDays = 0
                    )
                )
            )
            network.runNetwork()
            confirmPaymentFuture.getOrThrow()
        }

        // create amortisation payment
        val amortisationPayment = manawan.startFlow(
            CreateAmortisationPayments(
                manawanToken.single().state.data
            )
        )
        network.runNetwork()
        val amortisationPaymentId = amortisationPayment.getOrThrow().result!!.single()

        val amortisationPaymentStates =
            manawanRepository.findStateAndRefByIdPayment(amortisationPaymentId)

        //approve amortisation payment
        manawan.startFlow(
            ConfirmPayment(
                PaymentConfirmation(
                    id = amortisationPaymentId,
                    paidDate = LocalDate.now(),
                    paidAmount = amortisationPaymentStates!!.state.data.scheduledAmount,
                    confirmedByUsername = "Nitesh",
                    paymentLateDays = 0
                )
            )
        )
        network.runNetwork()

        val manawanTokenStateAndRef = manawanTokenFinderService.findStateAndRefById(manawanTokenId)
        manawan.startFlow(CalculateCashValueManawanTokenFlow(manawanTokenStateAndRef))
        network.runNetwork()

        val manawanTokenInvestor = investor.services.vaultService.queryBy(ManawanToken::class.java).states.single().state.data
        val cashValue = manawanTokenCalculationService.calculateCashValue(manawanToken.single().state.data.id, BigDecimal.ZERO)
        assert(manawanTokenInvestor.cashValue == cashValue.toDouble())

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
        assertEquals(reasons.size, 1)

        val reason = reasons.single().state.data
        assertEquals(reason.burnReason, BurnReasons.EndOfLife)

        (manawan.services.clock as TestClock).advanceBy(Duration.ofDays(365))
        (originator.services.clock as TestClock).advanceBy(Duration.ofDays(365))
        (investor.services.clock as TestClock).advanceBy(Duration.ofDays(365))
        (network.defaultNotaryNode.services.clock as TestClock).advanceBy(Duration.ofDays(365))

        val burnManawan = manawan.startFlow(
            BurnManawanToken(manawanTokenId)
        )
        network.runNetwork()
        burnManawan.getOrThrow()
        val payments = manawan.findAllPaymentForBasisToken(manawanTokenId)
        val cashDistributionPayments = payments.filter { it.state.data.type == PaymentStatus.CASH_DISTRIBUTION_EOL }
       assert(cashDistributionPayments.single().state.data.scheduledAmount == cashValue.toDouble())
    }

    @Test
    fun `80% remaining cash distribution to investor and 20% to originator`() {
        // Create a ManawanToken to fill into
        val manawanTokenFuture = manawan.startFlow(
            ProposeManawanToken(ManawanTokenDataBuilder(cashPayoutPercent = 80.0).withCustomerCrefoScoreBand(100, 200)
                .build())
        )
        network.runNetwork()
        val manawanTokenId = manawanTokenFuture.getOrThrow().result!!

        manawan.startFlow(ApproveManawanToken(manawanTokenId, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        val basisFuture1 = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).withOriginator(originatorId = originatorAccount1).build()
            )
        )
        network.runNetwork()

        val basisTokenId1 = basisFuture1.get().result!!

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

        manawan.startFlow(CalculateNotionalValueFlow())
        network.runNetwork()

        // confirm platform fees
        val platformFeesPayments = manawanRepository.findAllStateAndRefForPayments()
            .filter { it.state.data.type == PaymentStatus.PLATFORM_MONTHLY_RUNNING_FEE }
        platformFeesPayments.forEach {
            val confirmPaymentFuture = manawan.startFlow(
                ConfirmPayment(
                    PaymentConfirmation(
                        id = it.state.data.id,
                        paidDate = LocalDate.now(),
                        paidAmount = it.state.data.scheduledAmount,
                        confirmedByUsername = "Nitesh",
                        paymentLateDays = 0
                    )
                )
            )
            network.runNetwork()
            confirmPaymentFuture.getOrThrow()
        }

        // Create Leasing Monthly Payment
        val monthlyLeasingPayment: Future<FlowResult<List<UUID>>> =
            originator.startFlow(CreateLeasingPayments(originatorAccount1, LocalDate.of(2022, 1, 1)))
        network.runNetwork()

        // approve leasing payments
        monthlyLeasingPayment.get().result!!.forEach {
            val paymentStates =
                manawanRepository.findStateAndRefByIdPayment(it)
            val confirmPaymentFuture = manawan.startFlow(
                ConfirmPayment(
                    PaymentConfirmation(
                        id = paymentStates!!.state.data.id,
                        paidDate = LocalDate.now(),
                        paidAmount = paymentStates.state.data.scheduledAmount,
                        confirmedByUsername = "Nitesh",
                        paymentLateDays = 0
                    )
                )
            )
            network.runNetwork()
            confirmPaymentFuture.getOrThrow()
        }

        // create investment payment
        val manawanToken = manawanRepository.findAllStateAndRefForManawanToken()
            .filter { it.state.data.id == manawanTokenFuture.get().result }
        val investorUUID =
            manawan.services.accountService.accountIdForKey(manawanToken.single().state.data.investor.owningKey)
        val manawanUUID =
            manawan.services.accountService.accountIdForKey(manawanToken.single().state.data.manawan.owningKey)
        val investmentPayment = investor.startFlow(
            IssueSchedulePayments(
                listOf(
                    PaymentData(
                        id = UUID.randomUUID(),
                        type = PaymentStatus.INVESTMENT_PAYMENT,
                        tokenId = manawanTokenFuture.get().result!!,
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

        val couponPaymentStates = manawanRepository.findAllStateAndRefForPayments()
            .filter { it.state.data.type == PaymentStatus.COUPON_PAYMENT }

        //approve coupon payment
        manawan.startFlow(
            ConfirmPayment(
                PaymentConfirmation(
                    id = couponPaymentStates.single().state.data.id,
                    paidDate = LocalDate.now(),
                    paidAmount = couponPaymentStates.single().state.data.scheduledAmount,
                    confirmedByUsername = "Nitesh",
                    paymentLateDays = 0
                )
            )
        )
        network.runNetwork()

        // create investment release payments
        val investmentReleasePayments: Future<FlowResult<List<UUID>>> =
            manawan.startFlow(CreatePendingPayments(originatorAccount1))
        network.runNetwork()

        // approve investmentReleasePayments
        investmentReleasePayments.get().result!!.forEach {
            val paymentStates =
                manawanRepository.findStateAndRefByIdPayment(it)
            val confirmPaymentFuture = manawan.startFlow(
                ConfirmPayment(
                    PaymentConfirmation(
                        id = paymentStates!!.state.data.id,
                        paidDate = LocalDate.now(),
                        paidAmount = paymentStates.state.data.scheduledAmount,
                        confirmedByUsername = "Nitesh",
                        paymentLateDays = 0
                    )
                )
            )
            network.runNetwork()
            confirmPaymentFuture.getOrThrow()
        }

        // create amortisation payment
        val amortisationPayment = manawan.startFlow(
            CreateAmortisationPayments(
                manawanToken.single().state.data
            )
        )
        network.runNetwork()
        val amortisationPaymentId = amortisationPayment.getOrThrow().result!!.single()

        val amortisationPaymentStates =
            manawanRepository.findStateAndRefByIdPayment(amortisationPaymentId)

        //approve amortisation payment
        manawan.startFlow(
            ConfirmPayment(
                PaymentConfirmation(
                    id = amortisationPaymentId,
                    paidDate = LocalDate.now(),
                    paidAmount = amortisationPaymentStates!!.state.data.scheduledAmount,
                    confirmedByUsername = "Nitesh",
                    paymentLateDays = 0
                )
            )
        )
        network.runNetwork()

        val manawanTokenStateAndRef = manawanTokenFinderService.findStateAndRefById(manawanTokenId)
        manawan.startFlow(CalculateCashValueManawanTokenFlow(manawanTokenStateAndRef))
        network.runNetwork()

        val manawanTokenInvestor = investor.services.vaultService.queryBy(ManawanToken::class.java).states.single().state.data
        val cashValue = manawanTokenCalculationService.calculateCashValue(manawanToken.single().state.data.id, BigDecimal.ZERO)
        assert(manawanTokenInvestor.cashValue == cashValue.toDouble())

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
        assertEquals(reasons.size, 1)

        val reason = reasons.single().state.data
        assertEquals(reason.burnReason, BurnReasons.EndOfLife)

        (manawan.services.clock as TestClock).advanceBy(Duration.ofDays(365))
        (originator.services.clock as TestClock).advanceBy(Duration.ofDays(365))
        (investor.services.clock as TestClock).advanceBy(Duration.ofDays(365))
        (network.defaultNotaryNode.services.clock as TestClock).advanceBy(Duration.ofDays(365))

        val burnManawan = manawan.startFlow(
            BurnManawanToken(manawanTokenId)
        )
        network.runNetwork()
        burnManawan.getOrThrow()
        val payments = manawan.findAllPaymentForBasisToken(manawanTokenId)
        val cashDistributionPayments = payments.filter { it.state.data.type == PaymentStatus.CASH_DISTRIBUTION_EOL }
        assert(cashDistributionPayments.first().state.data.scheduledAmount == cashValue.toDouble() * manawanTokenInvestor.cashPayoutPercent * 0.01)
        assert(cashDistributionPayments.last().state.data.scheduledAmount == cashValue.toDouble() * (100 - manawanTokenInvestor.cashPayoutPercent) * 0.01)
    }

    @Test
    fun `100% remaining cash distribution to originator`() {
        // Create a ManawanToken to fill into
        val manawanTokenFuture = manawan.startFlow(
            ProposeManawanToken(ManawanTokenDataBuilder(cashPayoutPercent = 0.0).withCustomerCrefoScoreBand(100, 200)
                .build())
        )
        network.runNetwork()
        val manawanTokenId = manawanTokenFuture.getOrThrow().result!!

        manawan.startFlow(ApproveManawanToken(manawanTokenId, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        val basisFuture1 = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).withOriginator(originatorId = originatorAccount1).build()
            )
        )
        network.runNetwork()

        val basisTokenId1 = basisFuture1.get().result!!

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

        manawan.startFlow(CalculateNotionalValueFlow())
        network.runNetwork()

        // confirm platform fees
        val platformFeesPayments = manawanRepository.findAllStateAndRefForPayments()
            .filter { it.state.data.type == PaymentStatus.PLATFORM_MONTHLY_RUNNING_FEE }
        platformFeesPayments.forEach {
            val confirmPaymentFuture = manawan.startFlow(
                ConfirmPayment(
                    PaymentConfirmation(
                        id = it.state.data.id,
                        paidDate = LocalDate.now(),
                        paidAmount = it.state.data.scheduledAmount,
                        confirmedByUsername = "Nitesh",
                        paymentLateDays = 0
                    )
                )
            )
            network.runNetwork()
            confirmPaymentFuture.getOrThrow()
        }

        // Create Leasing Monthly Payment
        val monthlyLeasingPayment: Future<FlowResult<List<UUID>>> =
            originator.startFlow(CreateLeasingPayments(originatorAccount1, LocalDate.of(2022, 1, 1)))
        network.runNetwork()

        // approve leasing payments
        monthlyLeasingPayment.get().result!!.forEach {
            val paymentStates =
                manawanRepository.findStateAndRefByIdPayment(it)
            val confirmPaymentFuture = manawan.startFlow(
                ConfirmPayment(
                    PaymentConfirmation(
                        id = paymentStates!!.state.data.id,
                        paidDate = LocalDate.now(),
                        paidAmount = paymentStates.state.data.scheduledAmount,
                        confirmedByUsername = "Nitesh",
                        paymentLateDays = 0
                    )
                )
            )
            network.runNetwork()
            confirmPaymentFuture.getOrThrow()
        }

        // create investment payment
        val manawanToken = manawanRepository.findAllStateAndRefForManawanToken()
            .filter { it.state.data.id == manawanTokenFuture.get().result }
        val investorUUID =
            manawan.services.accountService.accountIdForKey(manawanToken.single().state.data.investor.owningKey)
        val manawanUUID =
            manawan.services.accountService.accountIdForKey(manawanToken.single().state.data.manawan.owningKey)
        val investmentPayment = investor.startFlow(
            IssueSchedulePayments(
                listOf(
                    PaymentData(
                        id = UUID.randomUUID(),
                        type = PaymentStatus.INVESTMENT_PAYMENT,
                        tokenId = manawanTokenFuture.get().result!!,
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

        val couponPaymentStates = manawanRepository.findAllStateAndRefForPayments()
            .filter { it.state.data.type == PaymentStatus.COUPON_PAYMENT }

        //approve coupon payment
        manawan.startFlow(
            ConfirmPayment(
                PaymentConfirmation(
                    id = couponPaymentStates.single().state.data.id,
                    paidDate = LocalDate.now(),
                    paidAmount = couponPaymentStates.single().state.data.scheduledAmount,
                    confirmedByUsername = "Nitesh",
                    paymentLateDays = 0
                )
            )
        )
        network.runNetwork()

        // create investment release payments
        val investmentReleasePayments: Future<FlowResult<List<UUID>>> =
            manawan.startFlow(CreatePendingPayments(originatorAccount1))
        network.runNetwork()

        // approve investmentReleasePayments
        investmentReleasePayments.get().result!!.forEach {
            val paymentStates =
                manawanRepository.findStateAndRefByIdPayment(it)
            val confirmPaymentFuture = manawan.startFlow(
                ConfirmPayment(
                    PaymentConfirmation(
                        id = paymentStates!!.state.data.id,
                        paidDate = LocalDate.now(),
                        paidAmount = paymentStates.state.data.scheduledAmount,
                        confirmedByUsername = "Nitesh",
                        paymentLateDays = 0
                    )
                )
            )
            network.runNetwork()
            confirmPaymentFuture.getOrThrow()
        }

        // create amortisation payment
        val amortisationPayment = manawan.startFlow(
            CreateAmortisationPayments(
                manawanToken.single().state.data
            )
        )
        network.runNetwork()
        val amortisationPaymentId = amortisationPayment.getOrThrow().result!!.single()

        val amortisationPaymentStates =
            manawanRepository.findStateAndRefByIdPayment(amortisationPaymentId)

        //approve amortisation payment
        manawan.startFlow(
            ConfirmPayment(
                PaymentConfirmation(
                    id = amortisationPaymentId,
                    paidDate = LocalDate.now(),
                    paidAmount = amortisationPaymentStates!!.state.data.scheduledAmount,
                    confirmedByUsername = "Nitesh",
                    paymentLateDays = 0
                )
            )
        )
        network.runNetwork()

        val manawanTokenStateAndRef = manawanTokenFinderService.findStateAndRefById(manawanTokenId)
        manawan.startFlow(CalculateCashValueManawanTokenFlow(manawanTokenStateAndRef))
        network.runNetwork()

        val manawanTokenInvestor = investor.services.vaultService.queryBy(ManawanToken::class.java).states.single().state.data
        val cashValue = manawanTokenCalculationService.calculateCashValue(manawanToken.single().state.data.id, BigDecimal.ZERO)
        assert(manawanTokenInvestor.cashValue == cashValue.toDouble())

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
        assertEquals(reasons.size, 1)

        val reason = reasons.single().state.data
        assertEquals(reason.burnReason, BurnReasons.EndOfLife)

        (manawan.services.clock as TestClock).advanceBy(Duration.ofDays(365))
        (originator.services.clock as TestClock).advanceBy(Duration.ofDays(365))
        (investor.services.clock as TestClock).advanceBy(Duration.ofDays(365))
        (network.defaultNotaryNode.services.clock as TestClock).advanceBy(Duration.ofDays(365))

        val burnManawan = manawan.startFlow(
            BurnManawanToken(manawanTokenId)
        )
        network.runNetwork()
        burnManawan.getOrThrow()
        val payments = manawan.findAllPaymentForBasisToken(manawanTokenId)
        val cashDistributionPayments = payments.filter { it.state.data.type == PaymentStatus.CASH_DISTRIBUTION_EOL }
        assert(cashDistributionPayments.single().state.data.scheduledAmount == cashValue.toDouble())
    }
}
