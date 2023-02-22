package com.r3.manawan.cordapp.flows.payment

import com.r3.manawan.cordapp.BasisTokenDataBuilder
import com.r3.manawan.cordapp.ManawanTokenDataBuilder
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.NetworkSetup
import com.r3.manawan.cordapp.flows.basistoken.BasisTokenIssueInitiator
import com.r3.manawan.cordapp.flows.manawantoken.ApproveManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.BasisTokenIdentifier
import com.r3.manawan.cordapp.states.InsurancePaymentData
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import java.math.BigDecimal
import java.util.UUID
import java.util.concurrent.Future
import kotlin.test.assertEquals
import org.junit.Test

class CreateInsurancePaymentFlowTests : NetworkSetup() {

    @Test
    fun `create_insurance fee_payments_from_originator_to_manawan`() {

        // Create a ManawanToken to fill into
        val manawanTokenFuture = manawan.startFlow(
            ProposeManawanToken(ManawanTokenDataBuilder().build())
        )
        network.runNetwork()

        manawan.startFlow(ApproveManawanToken(manawanTokenFuture.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        val basisTokenData = BasisTokenDataBuilder().build()
        originator.startFlow(BasisTokenIssueInitiator(originatorAccount1, basisTokenData))
        network.runNetwork()

        //successful query means the state is stored at manawan's vault. Flow went through.
        manawan.findAllBasisTokens()

        // make sure originator 1 can see the token state
        assertEquals(1, originator.findAllBasisTokens(originatorAccount1).size)


        // create default payment state for the above basis token
        val insurancePayments = listOf<InsurancePaymentData>(
            InsurancePaymentData(
                originatorId = originatorAccount1,
                basisTokenId = basisTokenData.assetId,
                paymentAmount = BigDecimal(87878.56)
            )
        )
        val paymentFuture = originator.startFlow(
            CreateInsurancePayments(insurancePayments)
        )
        network.runNetwork()

        val paymentUUID = paymentFuture.get().result!!.single()
        val payment = originator.findPaymentById(paymentUUID)

        assertEquals(PaymentState.PROCESSING, payment!!.state.data.state)
        assertEquals(PaymentStatus.EARLY_REPAYMENT, payment.state.data.type)

        // make sure originator 2 can't see the state
        assertEquals(null, originatorRepository.findPaymentStateAndRefForAccount(paymentUUID, originatorAccount2))
    }

    @Test
    fun `create_3_insurance_fee_payments_from_3_originators_to_manawan`() {

        // Create a ManawanToken
        val manawanTokenFuture: Future<FlowResult<UUID>> = manawan.startFlow(
            ProposeManawanToken(
                ManawanTokenDataBuilder().build()
            )
        )
        network.runNetwork()

        // Approve the token
        manawan.startFlow(ApproveManawanToken(manawanTokenFuture.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        // Create 3 BasisToken to fill into the ManawanToken
        val basisTokenData = BasisTokenDataBuilder()
            .withOriginator(originatorAccount1)
            .build()

        val basisTokenData2 = BasisTokenDataBuilder()
            .withOriginator(originatorAccount2)
            .build()

        val basisTokenData3 = BasisTokenDataBuilder()
            .withOriginator(originatorAccount3)
            .build()

        val basisFuture1: Future<FlowResult<BasisTokenIdentifier>> = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                basisTokenData
            )
        )
        network.runNetwork()

        val basisFuture2: Future<FlowResult<BasisTokenIdentifier>> = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount2,
                basisTokenData2
            )
        )
        network.runNetwork()

        val basisFuture3: Future<FlowResult<BasisTokenIdentifier>> = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount3,
                basisTokenData3
            )
        )
        network.runNetwork()

        // Check that the BasisToken has been updated and that the state is propagated to the originator
        val basisTokenId1 = basisFuture1.get().result!!
        val basisTokenId2 = basisFuture2.get().result!!
        val basisTokenId3 = basisFuture3.get().result!!

        val basisToken1 = originator.findBasisTokenWithId(basisTokenId1.basisTokenId)
        val basisToken2 = originator.findBasisTokenWithId(basisTokenId2.basisTokenId)
        val basisToken3 = originator.findBasisTokenWithId(basisTokenId3.basisTokenId)

        val defaultPayments1 =
            InsurancePaymentData(
                originatorId = basisToken1.originatorId,
                basisTokenId = basisToken1.id,
                paymentAmount = BigDecimal(87878.56)
            )
        val insurancePayments2 = InsurancePaymentData(
            originatorId = basisToken2.originatorId,
            basisTokenId = basisToken2.id,
            paymentAmount = BigDecimal(87878.56)
        )

        val insurancePayments3 = InsurancePaymentData(
            originatorId = basisToken3.originatorId,
            basisTokenId = basisToken3.id,
            paymentAmount = BigDecimal(87878.56)
        )

        val paymentFuture1 = originator.startFlow(
            CreateInsurancePayments(listOf(defaultPayments1))
        )
        network.runNetwork()

        val paymentFuture2 = originator.startFlow(
            CreateInsurancePayments(listOf(insurancePayments2))
        )
        network.runNetwork()

        val paymentFuture3 = originator.startFlow(
            CreateInsurancePayments(listOf(insurancePayments3))
        )
        network.runNetwork()

        val payment1 = originator.findPaymentById(paymentFuture1.get().result!!.single())
        assertEquals(PaymentState.PROCESSING, payment1!!.state.data.state)
        assertEquals(PaymentStatus.EARLY_REPAYMENT, payment1.state.data.type)

        val paymentUUID1 = paymentFuture1.get().result!!.single()

        // make sure originator 2&3 can't see the state
        assertEquals(null, originatorRepository.findPaymentStateAndRefForAccount(paymentUUID1, originatorAccount2))
        assertEquals(null, originatorRepository.findPaymentStateAndRefForAccount(paymentUUID1, originatorAccount3))

        val payment2 = originator.findPaymentById(paymentFuture2.get().result!!.single())
        assertEquals(PaymentState.PROCESSING, payment2!!.state.data.state)
        assertEquals(PaymentStatus.EARLY_REPAYMENT, payment2.state.data.type)

        val paymentUUID2 = paymentFuture2.get().result!!.single()

        // make sure originator 1&3 can't see the state
        assertEquals(null, originatorRepository.findPaymentStateAndRefForAccount(paymentUUID2, originatorAccount3))
        assertEquals(null, originatorRepository.findPaymentStateAndRefForAccount(paymentUUID2, originatorAccount1))

        val payment3 = originator.findPaymentById(paymentFuture3.get().result!!.single())
        assertEquals(PaymentState.PROCESSING, payment3!!.state.data.state)
        assertEquals(PaymentStatus.EARLY_REPAYMENT, payment3.state.data.type)

        val paymentUUID3 = paymentFuture3.get().result!!.single()

        // make sure originator 1&2 can't see the state
        assertEquals(null, originatorRepository.findPaymentStateAndRefForAccount(paymentUUID3, originatorAccount1))
        assertEquals(null, originatorRepository.findPaymentStateAndRefForAccount(paymentUUID3, originatorAccount2))
    }

    @Test
    fun create_multiple_insurance_payments_for_a_originator() {
        // Create a ManawanToken to fill into
        val manawanTokenFuture = manawan.startFlow(
            ProposeManawanToken(ManawanTokenDataBuilder().build())
        )
        network.runNetwork()

        manawan.startFlow(ApproveManawanToken(manawanTokenFuture.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        val basisTokenData = BasisTokenDataBuilder().build()
        originator.startFlow(BasisTokenIssueInitiator(originatorAccount1, basisTokenData))
        network.runNetwork()

        val basisTokenData2 = BasisTokenDataBuilder()
            .withOriginator(originatorAccount2)
            .build()

        val basisTokenData3 = BasisTokenDataBuilder()
            .withOriginator(originatorAccount3)
            .build()

        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                basisTokenData2
            )
        )
        network.runNetwork()

        originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                basisTokenData3
            )
        )
        network.runNetwork()

        //successful query means the state is stored at manawan's vault. Flow went through.
        manawan.findAllBasisTokens()

        // make sure originator 1 can see the token state
        assertEquals(3, originator.findAllBasisTokens(originatorAccount1).size)

        // create default payment state for the above basis token
        val insurancePayments = listOf<InsurancePaymentData>(
            InsurancePaymentData(
                originatorId = originatorAccount1,
                basisTokenId = basisTokenData.assetId,
                paymentAmount = BigDecimal(87878.56)
            ),
            InsurancePaymentData(
                originatorId = originatorAccount1,
                basisTokenId = basisTokenData2.assetId,
                paymentAmount = BigDecimal(87878.56)
            ),
            InsurancePaymentData(
                originatorId = originatorAccount1,
                basisTokenId = basisTokenData3.assetId,
                paymentAmount = BigDecimal(87878.56)
            )
        )
        val paymentFuture = originator.startFlow(
            CreateInsurancePayments(insurancePayments)
        )
        network.runNetwork()

        val paymentUUIDs = paymentFuture.get().result!!
        paymentUUIDs.forEach {
            val payment = originator.findPaymentById(it)
            assertEquals(PaymentState.PROCESSING, payment!!.state.data.state)
            assertEquals(PaymentStatus.EARLY_REPAYMENT, payment.state.data.type)

            // make sure originator 2 can't see the state
            assertEquals(null, originatorRepository.findPaymentStateAndRefForAccount(it, originatorAccount2))
        }

    }
}