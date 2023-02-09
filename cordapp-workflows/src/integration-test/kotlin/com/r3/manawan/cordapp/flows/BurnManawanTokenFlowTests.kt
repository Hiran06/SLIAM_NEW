package com.r3.manawan.cordapp.flows

import com.r3.manawan.cordapp.BasisTokenDataBuilder
import com.r3.manawan.cordapp.ManawanTokenDataBuilder
import com.r3.manawan.cordapp.flows.basistoken.BasisTokenIssueInitiator
import com.r3.manawan.cordapp.flows.basistoken.BurnBasisTokenFlow
import com.r3.manawan.cordapp.flows.manawantoken.ApproveManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.BurnManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.BurnReasons
import com.r3.manawan.cordapp.states.ManawanToken
import java.time.Duration
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.Future
import kotlin.test.assertEquals
import net.corda.core.node.services.Vault
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.builder
import net.corda.testing.node.TestClock
import org.junit.Test

class BurnManawanTokenFlowTests : NetworkSetup(true) {

    @Test
    fun `burning a manawan token with a valid ramp up period fails`() {

        val manawanTokenData = ManawanTokenDataBuilder().build()

        val manawanTokenFuture: Future<FlowResult<UUID>> = manawan.startFlow(ProposeManawanToken(manawanTokenData))
        network.runNetwork()

        val manawanTokenId = manawanTokenFuture.get().result!!

        manawan.startFlow(ApproveManawanToken(manawanTokenId, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        val basisTokenData = BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
        val basisTokenIssueFuture = originator.startFlow(BasisTokenIssueInitiator(originatorAccount1, basisTokenData))
        network.runNetwork()
        val basisToken = basisTokenIssueFuture.get()

        originator.startFlow(BurnBasisTokenFlow(basisToken.result!!.basisTokenId, BurnReasons.Default))
        network.runNetwork()

//        (manawan.services.clock as TestClock).advanceBy(Duration.ofDays(180))
//        (network.defaultNotaryNode.services.clock as TestClock).advanceBy(Duration.ofDays(180))

        val burnResult = manawan.startFlow(BurnManawanToken(manawanTokenId))
        network.runNetwork()

        assertEquals(StatusCode.CONTRACT_VERIFICATION_FAILURE.code, burnResult.get().code)

        val inputCriteria = QueryCriteria.VaultCustomQueryCriteria(builder {
            ManawanSchemaV1.PersistentManawanToken::uuid.equal(manawanTokenId, true)
        }).and(QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED))

        val result =
            manawanRepository.serviceHub.vaultService.queryBy(ManawanToken::class.java, inputCriteria).states.size

        assertEquals(result, 1)
    }

    @Test
    fun `burning a manawan token with basis tokens fails`() {

        // Create a ManawanToken with expired ramp up period
        val manawanTokenData = ManawanTokenDataBuilder()
            .withCustomStartDateAndRampUpPeriod(LocalDate.now(), 6).build()

        val manawanTokenFuture: Future<FlowResult<UUID>> = manawan.startFlow(ProposeManawanToken(manawanTokenData))
        network.runNetwork()

        val manawanTokenId = manawanTokenFuture.get().result!!

        manawan.startFlow(ApproveManawanToken(manawanTokenId, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        // Create a BasisToken to fill into the ManawanToken
        val basisTokenData = BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
        originator.startFlow(BasisTokenIssueInitiator(originatorAccount1, basisTokenData))
        network.runNetwork()

        val burnResult = manawan.startFlow(BurnManawanToken(manawanTokenId))
        network.runNetwork()

        assertEquals(StatusCode.UNCONSUMED_BASIS_TOKENS_EXIST.code, burnResult.get().code)

        val inputCriteria = QueryCriteria.VaultCustomQueryCriteria(builder {
            ManawanSchemaV1.PersistentManawanToken::uuid.equal(manawanTokenId, true)
        }).and(QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED))

        val result = manawanRepository.serviceHub.vaultService.queryBy(ManawanToken::class.java, inputCriteria).states.size

        assertEquals(result, 1)

    }

    @Test
    fun `burning a manawan token with expired ramp up period`() {

        val manawanTokenData = ManawanTokenDataBuilder()
            .withCustomStartDateAndRampUpPeriod(LocalDate.parse("2022-01-01"), 6).build()

        val manawanTokenFuture: Future<FlowResult<UUID>> = manawan.startFlow(ProposeManawanToken(manawanTokenData))
        network.runNetwork()

        val manawanTokenId = manawanTokenFuture.get().result!!

        manawan.startFlow(ApproveManawanToken(manawanTokenId, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        manawan.startFlow(BurnManawanToken(manawanTokenId))
        network.runNetwork()

        val inputCriteria = QueryCriteria.VaultCustomQueryCriteria(builder {
            ManawanSchemaV1.PersistentManawanToken::uuid.equal(manawanTokenId, true)
        }).and(QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED))

        val result = manawanRepository.serviceHub.vaultService.queryBy(ManawanToken::class.java, inputCriteria).states.size

        assertEquals(result, 0)
    }

    @Test
    fun `burning a manawan token without burning basis tokens fails`() {
        val manawanTokenData = ManawanTokenDataBuilder().build()

        val manawanTokenFuture: Future<FlowResult<UUID>> = manawan.startFlow(ProposeManawanToken(manawanTokenData))
        network.runNetwork()

        val manawanTokenId = manawanTokenFuture.get().result!!

        manawan.startFlow(ApproveManawanToken(manawanTokenId, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        val basisTokenData = BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
        val basisTokenIssueFuture = originator.startFlow(BasisTokenIssueInitiator(originatorAccount1, basisTokenData))
        network.runNetwork()
        basisTokenIssueFuture.get()

        (manawan.services.clock as TestClock).advanceBy(Duration.ofDays(180))
        (network.defaultNotaryNode.services.clock as TestClock).advanceBy(Duration.ofDays(180))

        val burnResult = manawan.startFlow(BurnManawanToken(manawanTokenId))
        network.runNetwork()

        assertEquals(StatusCode.UNCONSUMED_BASIS_TOKENS_EXIST.code, burnResult.get().code)
    }

    @Test
    fun `burning a manawan token with zero basis tokens`() {
        val manawanTokenData = ManawanTokenDataBuilder().build()

        val manawanTokenFuture: Future<FlowResult<UUID>> = manawan.startFlow(ProposeManawanToken(manawanTokenData))
        network.runNetwork()

        val manawanTokenId = manawanTokenFuture.get().result!!

        manawan.startFlow(ApproveManawanToken(manawanTokenId, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        val basisTokenData = BasisTokenDataBuilder().withCustomerCrefoScore(150).build()
        val basisTokenIssueFuture = originator.startFlow(BasisTokenIssueInitiator(originatorAccount1, basisTokenData))
        network.runNetwork()
        val basisTokenId = basisTokenIssueFuture.get().result!!.basisTokenId

        val burnBasisTokenFuture = originator.startFlow(BurnBasisTokenFlow(basisTokenId = basisTokenId, burnReason = BurnReasons.EarlyRepayment))
        network.runNetwork()
        burnBasisTokenFuture.get()

        (network.defaultNotaryNode.services.clock as TestClock).advanceBy(Duration.ofDays(180))

        val burnResult = manawan.startFlow(BurnManawanToken(manawanTokenId))
        network.runNetwork()
        burnResult.get()

        val inputCriteria = QueryCriteria.VaultCustomQueryCriteria(builder {
            ManawanSchemaV1.PersistentManawanToken::uuid.equal(manawanTokenId, true)
        })

        val result = manawanRepository.serviceHub.vaultService.queryBy<ManawanToken>(inputCriteria).states.size

        assertEquals(result, 0)
    }
}
