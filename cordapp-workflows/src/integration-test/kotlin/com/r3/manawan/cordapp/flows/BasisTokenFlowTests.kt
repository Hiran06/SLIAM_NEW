package com.r3.manawan.cordapp.flows

import com.r3.manawan.cordapp.BasisTokenDataBuilder
import com.r3.manawan.cordapp.ManawanTokenDataBuilder
import com.r3.manawan.cordapp.flows.basistoken.BasisTokenIssueInitiator
import com.r3.manawan.cordapp.flows.manawantoken.ApproveManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.BasisToken
import com.r3.manawan.cordapp.states.BasisTokenIdentifier
import com.r3.manawan.cordapp.states.BasisTokenStatus
import com.r3.manawan.cordapp.states.Payment
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.Future
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.builder
import org.junit.Test

class BasisTokenFlowTests : NetworkSetup() {

    @Test
    fun `create BasisToken and make sure it is scoped to originator`() {
        // Create a ManawanToken to fill into
        val manawanTokenFuture = manawan.startFlow(
            ProposeManawanToken(ManawanTokenDataBuilder().withCustomerCrefoScoreBand(100, 200).build())
        )
        network.runNetwork()

        manawan.startFlow(ApproveManawanToken(manawanTokenFuture.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        val basisTokenData = BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
        originator.startFlow(BasisTokenIssueInitiator(originatorAccount1, basisTokenData))
        network.runNetwork()

        //successful query means the state is stored at manawan's vault. Flow went through.
        manawan.findAllBasisTokens()

        // make sure originator 1 can see the token state
        assertEquals(1, originator.findAllBasisTokens(originatorAccount1).size)

        val token: BasisToken = originator.findAllBasisTokens(originatorAccount1).first().state.data
        val paymentCriteria =
            QueryCriteria.VaultCustomQueryCriteria(builder { ManawanSchemaV1.PersistentPayment::tokenId.equal(token.id) })

        // make sure originator 1 can see the payment states

        assertEquals(
            basisTokenData.termMonths,
            originator.services.vaultService.queryBy(Payment::class.java, paymentCriteria).states.size
        )

        // make sure originator 2 can't see the state
        assertEquals(0, originator.findAllBasisTokens(originatorAccount2).size)
    }

    @Test
    fun `ensure BasisTokens are filled into the correct ManawanTokens`() {
        // Create some ManawanTokens with non-overlapping crefo bands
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

        // Create BasisTokens to fill into each ManawanToken
        val basisFuture1: Future<FlowResult<BasisTokenIdentifier>> = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
            )
        )
        val basisFuture2: Future<FlowResult<BasisTokenIdentifier>> = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(250).build()
            )
        )
        val basisFuture3: Future<FlowResult<BasisTokenIdentifier>> = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(350).build()
            )
        )
        network.runNetwork()

        // Fill the BasisTokens
        val basisToken1Id = basisFuture1.get().result!!
        val basisToken2Id = basisFuture2.get().result!!
        val basisToken3Id = basisFuture3.get().result!!

        // Check that the BasisToken has been updated and that the state is propagated to the originator
        var token = originator.findBasisTokenWithId(originatorAccount1, basisToken1Id.basisTokenId)
        assertEquals(BasisTokenStatus.FILLED_INTO_manawan_TOKEN, token.status)
        assertEquals(manawanFuture1.get().result, token.manawanTokenId)

        token = originator.findBasisTokenWithId(originatorAccount1, basisToken2Id.basisTokenId)
        assertEquals(BasisTokenStatus.FILLED_INTO_manawan_TOKEN, token.status)
        assertEquals(manawanFuture2.get().result, token.manawanTokenId)

        token = originator.findBasisTokenWithId(originatorAccount1, basisToken3Id.basisTokenId)
        assertEquals(BasisTokenStatus.FILLED_INTO_manawan_TOKEN, token.status)
        assertEquals(manawanFuture3.get().result, token.manawanTokenId)
    }

    @Test
    fun `ensure ineligible ManawanToken prevents BasisToken creation`() {
        // Create ManawanTokens - one with not matchable crefoScore, one with expired rampUpPeriod
        val manawanFuture1: Future<FlowResult<UUID>> = manawan.startFlow(
            ProposeManawanToken(ManawanTokenDataBuilder().withCustomerCrefoScoreBand(100, 200).build())
        )
        val manawanFuture2: Future<FlowResult<UUID>> = manawan.startFlow(
            ProposeManawanToken(ManawanTokenDataBuilder()
                .withCustomerCrefoScoreBand(200, 300)
                .withCustomStartDateAndRampUpPeriod(LocalDate.now().minusYears(1), 6)
                .build())
        )
        network.runNetwork()

        manawan.startFlow(ApproveManawanToken(manawanFuture1.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        manawan.startFlow(ApproveManawanToken(manawanFuture2.get().result!!, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        // Create a BasisToken that won't match
        val basisFuture1: Future<FlowResult<BasisTokenIdentifier>> = originator.startFlow(
            BasisTokenIssueInitiator(
                originatorAccount1,
                BasisTokenDataBuilder().withCustomerCrefoScore(250).build()
            )
        )
        network.runNetwork()

        assertEquals(StatusCode.NO_ELIGIBLE_manawan_TOKEN.code, basisFuture1.get().code)
        assertTrue(originator.findAllBasisTokens().isEmpty())
    }
}