package com.r3.manawan.cordapp.flows

import com.r3.corda.lib.accounts.workflows.internal.accountService
import com.r3.manawan.cordapp.BasisTokenDataBuilder
import com.r3.manawan.cordapp.ManawanTokenDataBuilder
import com.r3.manawan.cordapp.flows.accounts.CreateNewManawanAccountFlow
import com.r3.manawan.cordapp.flows.accounts.CreateNewInvestorAccountFlow
import com.r3.manawan.cordapp.flows.accounts.CreateNewOriginatorAccountFlow
import com.r3.manawan.cordapp.flows.basistoken.BasisTokenIssueInitiator
import com.r3.manawan.cordapp.flows.basistoken.PostBasisTokenUpdateInitiator
import com.r3.manawan.cordapp.flows.manawantoken.ApproveManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.CalculateCashValueManawanTokenFlow
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.flows.payment.ConfirmPayment
import com.r3.manawan.cordapp.flows.payment.CreateAmortisationPayments
import com.r3.manawan.cordapp.flows.payment.CreateLeasingPayments
import com.r3.manawan.cordapp.flows.payment.CreatePendingPayments
import com.r3.manawan.cordapp.flows.payment.IssueSchedulePayments
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenCalculationService
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenFinderService
import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.BasisTokenIdentifier
import com.r3.manawan.cordapp.states.BasisTokenStatus
import com.r3.manawan.cordapp.states.BasisTokenUpdate
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.PaymentConfirmation
import com.r3.manawan.cordapp.states.PaymentData
import com.r3.manawan.cordapp.states.PaymentStatus
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.Future
import kotlin.test.assertEquals
import net.corda.core.contracts.Amount
import net.corda.core.utilities.getOrThrow
import org.junit.Test

class ManawanTokenCalculationTests : NetworkSetup() {
    private val manawanTokenCalculationService get() = manawan.services.cordaService(ManawanTokenCalculationService::class.java)
    val manawanTokenFinderService get() = manawan.services.cordaService(ManawanTokenFinderService::class.java)

    @Test
    fun `check residual value calculation`() {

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

        // Create a BasisTokens to fill into the ManawanToken
        val basisTokenData1 = BasisTokenDataBuilder()
            .withCustomerCrefoScore(150)
            .withAssetPurchasePrice(BigDecimal(3105.04))
            .build()
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount.get(),
                basisTokenData1
            )
        )
        val basisTokenData2 = BasisTokenDataBuilder()
            .withCustomerCrefoScore(150)
            .withAssetPurchasePrice(BigDecimal(2300.65))
            .build()
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount.get(),
                basisTokenData2
            )
        )
        val basisTokenData3 = BasisTokenDataBuilder()
            .withCustomerCrefoScore(150)
            .withAssetPurchasePrice(BigDecimal(1890.50))
            .build()
        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount.get(),
                basisTokenData3
            )
        )
        network.runNetwork()

        val manawanTokenCalculationService =
            manawan.services.cordaService(ManawanTokenCalculationService::class.java)
        val residualValue = manawanTokenCalculationService.calculateResidualValue(manawanTokenFuture.get().result!!)
        assertEquals(BigDecimal(729.62).setScale(2, RoundingMode.HALF_UP), residualValue)

    }

    @Test
    fun `check cash value calculation`() {
        // Create a ManawanToken
        val manawanTokenFuture: Future<FlowResult<UUID>> = manawan.startFlow(
            ProposeManawanToken(
                ManawanTokenDataBuilder(notionalValue = 797979.0).withCustomerCrefoScoreBand(100, 200).build()
            )
        )
        network.runNetwork()
        val manawanTokenId = manawanTokenFuture.getOrThrow().result!!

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
        couponPaymentStates.forEach {
            val couponPaymentsFuture = manawan.startFlow(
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
            couponPaymentsFuture.getOrThrow()
        }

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
    }
}
