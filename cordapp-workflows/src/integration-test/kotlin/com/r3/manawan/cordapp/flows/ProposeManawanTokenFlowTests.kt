package com.r3.manawan.cordapp.flows

import com.r3.manawan.cordapp.ManawanTokenDataBuilder
import com.r3.manawan.cordapp.flows.accounts.CreateNewManawanAccountFlow
import com.r3.manawan.cordapp.flows.accounts.CreateNewInvestorAccountFlow
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.states.ManawanToken
import java.util.UUID
import java.util.concurrent.Future
import kotlin.test.assertEquals
import net.corda.core.node.services.Vault
import net.corda.core.node.services.vault.QueryCriteria
import org.junit.Test

class ProposeManawanTokenFlowTests : NetworkSetup(false) {

    @Test
    fun create_manawan_token_fails_when_no_investor_account_exists() {
        val manawanToken = ManawanTokenDataBuilder().build()

        val future: Future<FlowResult<UUID>> = manawan.startFlow(ProposeManawanToken(manawanToken))
        network.runNetwork()

        assertEquals(StatusCode.UNKNOWN_ACCOUNT.code, future.get().code)
    }

    @Test
    fun create_manawan_token_fails_when_no_manawan_account_exists() {
        val manawanToken = ManawanTokenDataBuilder().build()

        investor.startFlow(CreateNewInvestorAccountFlow(manawanToken.investorName))
        network.runNetwork()

        val future: Future<FlowResult<UUID>> = manawan.startFlow(ProposeManawanToken(manawanToken))
        network.runNetwork()

        assertEquals(StatusCode.UNKNOWN_ACCOUNT.code, future.get().code)
    }

    @Test
    fun create_manawan_token_succeeds_and_token_not_visible_to_other_investor() {
        val manawanTokenData = ManawanTokenDataBuilder().build()

        manawan.startFlow(CreateNewManawanAccountFlow())
        val investorAccount1 = investor.startFlow(CreateNewInvestorAccountFlow(manawanTokenData.investorName))
        val investorAccount2 = investor.startFlow(CreateNewInvestorAccountFlow("Investor2"))
        network.runNetwork()

        val future: Future<FlowResult<UUID>> = manawan.startFlow(ProposeManawanToken(manawanTokenData))
        network.runNetwork()

        assertEquals(StatusCode.SUCCESS.code, future.get().code)

        // make sure investor 1 can see the state
        val inputCriteriaIssuer1: QueryCriteria = QueryCriteria.VaultQueryCriteria()
            .withStatus(Vault.StateStatus.UNCONSUMED)
            .withExternalIds(listOf(investorAccount1.get()))
        assertEquals(
            1,
            investor.services.vaultService.queryBy(ManawanToken::class.java, inputCriteriaIssuer1).states.size
        )

        // make sure investor 2 can't see the state
        val inputCriteriaIssuer2: QueryCriteria = QueryCriteria.VaultQueryCriteria()
            .withStatus(Vault.StateStatus.UNCONSUMED)
            .withExternalIds(listOf(investorAccount2.get()))
        assertEquals(
            0,
            investor.services.vaultService.queryBy(ManawanToken::class.java, inputCriteriaIssuer2).states.size
        )
    }
}

