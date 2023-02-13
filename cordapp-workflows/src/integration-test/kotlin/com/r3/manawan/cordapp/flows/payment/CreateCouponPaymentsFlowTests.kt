package com.r3.manawan.cordapp.flows.payment

import com.r3.corda.lib.accounts.workflows.internal.accountService
import com.r3.manawan.cordapp.BasisTokenDataBuilder
import com.r3.manawan.cordapp.ManawanTokenDataBuilder
import com.r3.manawan.cordapp.flows.NetworkSetup
import com.r3.manawan.cordapp.flows.basistoken.BasisTokenIssueInitiator
import com.r3.manawan.cordapp.flows.manawantoken.ApproveManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.CalculateNotionalValueManawanTokenFlow
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenFinderService
import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.Payment
import com.r3.manawan.cordapp.states.PaymentConfirmation
import com.r3.manawan.cordapp.states.PaymentData
import com.r3.manawan.cordapp.states.PaymentStatus
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import net.corda.core.node.services.Vault.StateStatus
import net.corda.core.node.services.vault.QueryCriteria.*
import net.corda.core.node.services.vault.Sort
import net.corda.core.node.services.vault.SortAttribute
import net.corda.core.node.services.vault.builder
import net.corda.core.utilities.getOrThrow
import org.junit.Test

class CreateCouponPaymentsFlowTests : NetworkSetup() {

    val manawanTokenFinderService get() = manawan.services.cordaService(ManawanTokenFinderService::class.java)

    @Test
    fun `calculate coupon payments for a manawan token`() {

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

        // calculate the notional value of the manawan token
        manawan.startFlow(CalculateNotionalValueManawanTokenFlow(manawanTokenStateAndRef))
        network.runNetwork()

        val token1 =
            investor.services.vaultService.queryBy(ManawanToken::class.java).states.single().state.data

        // create coupon payment for the manawan token
        manawan.startFlow(CreateCouponPaymentsManawanToken(token1))
        network.runNetwork()

        // calculate the notional value for the second time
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

        // create coupon payment for the manawan token
        manawan.startFlow(CreateCouponPaymentsManawanToken(token2))
        network.runNetwork()

        val couponPayments = manawan.services.vaultService.queryBy(
            Payment::class.java,
            VaultCustomQueryCriteria(builder {
                ManawanSchemaV1.PersistentPayment::tokenId.equal(manawanTokenId, true)
            }).and(VaultCustomQueryCriteria(builder {
                ManawanSchemaV1.PersistentPayment::type.equal(PaymentStatus.COUPON_PAYMENT)
            })).and(VaultQueryCriteria(StateStatus.UNCONSUMED)),
            sorting = Sort(
                listOf(
                    Sort.SortColumn(
                        SortAttribute.Custom(ManawanSchemaV1.PersistentPayment::class.java, "scheduledDate"),
                        Sort.Direction.ASC
                    )
                )
            )
        ).states

        assertEquals(couponPayments.size, 2)

        assertEquals(couponPayments.get(0).state.data.scheduledDate, LocalDate.now().plusMonths(1))
        assertEquals(
            couponPayments.get(1).state.data.scheduledDate,
            couponPayments.get(0).state.data.scheduledDate.plusMonths(1)
        )

        assertEquals(
            couponPayments.get(0).state.data.scheduledAmount,
            (token1.notionalValue!! * token1.nominalCouponPercent * 0.01) / 12
        )

        assertEquals(
            couponPayments.get(1).state.data.scheduledAmount,
            (token2.notionalValue!! * token2.nominalCouponPercent * 0.01) / 12
        )
    }
}
