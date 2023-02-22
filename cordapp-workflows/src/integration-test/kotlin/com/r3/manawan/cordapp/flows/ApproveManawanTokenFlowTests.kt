package com.r3.manawan.cordapp.flows

import com.r3.manawan.cordapp.ManawanTokenBuilder
import com.r3.manawan.cordapp.ManawanTokenDataBuilder
import com.r3.manawan.cordapp.flows.accounts.CreateNewManawanAccountFlow
import com.r3.manawan.cordapp.flows.accounts.CreateNewInvestorAccountFlow
import com.r3.manawan.cordapp.flows.manawantoken.ApproveManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.ManawanToken
import java.util.UUID
import java.util.concurrent.Future
import kotlin.test.assertEquals
import net.corda.core.node.services.Vault.StateStatus
import net.corda.core.node.services.vault.QueryCriteria
import org.junit.Test

class ApproveManawanTokenFlowTests : NetworkSetup() {

    @Test
    fun approve_manawan_token_flow_sets_approval_status() {
        val manawanTokenData = ManawanTokenDataBuilder().build()

        manawan.startFlow(CreateNewManawanAccountFlow())
        investor.startFlow(CreateNewInvestorAccountFlow(manawanTokenData.investorName))
        network.runNetwork()

        val future: Future<FlowResult<UUID>> = manawan.startFlow(ProposeManawanToken(manawanTokenData))
        network.runNetwork()

        assertEquals(StatusCode.SUCCESS.code, future.get().code)

        //successful query means the state is stored at investor's vault. Flow went through.
        val inputCriteria: QueryCriteria = QueryCriteria.VaultQueryCriteria().withStatus(StateStatus.UNCONSUMED)
        var states = investor.services.vaultService.queryBy(ManawanToken::class.java, inputCriteria).states
        assertEquals(1, states.size)
        assertEquals(ApprovalStatus.UNAPPROVED, states[0].state.data.approvalStatus)

        // Approve
        manawan.startFlow(ApproveManawanToken(states[0].state.data.id, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        // Make sure investor 1 can see the approval status
        states = investor.services.vaultService.queryBy(ManawanToken::class.java, inputCriteria).states
        assertEquals(1, states.size)
        assertEquals(ApprovalStatus.APPROVED, states[0].state.data.approvalStatus)
    }

    @Test
    fun approving_an_already_approved_token_fails() {
        val manawanTokenData = ManawanTokenDataBuilder().build()

        manawan.startFlow(CreateNewManawanAccountFlow())
        investor.startFlow(CreateNewInvestorAccountFlow(manawanTokenData.investorName))
        network.runNetwork()

        manawan.startFlow(ProposeManawanToken(manawanTokenData))
        network.runNetwork()

        //successful query means the state is stored at investor's vault. Flow went through.
        val inputCriteria1: QueryCriteria = QueryCriteria.VaultQueryCriteria().withStatus(StateStatus.UNCONSUMED)
        var token =
            investor.services.vaultService.queryBy(ManawanToken::class.java, inputCriteria1).states[0].state.data

        // Approve
        var approveResult = manawan.startFlow(ApproveManawanToken(token.id, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        assertEquals(StatusCode.SUCCESS.code, approveResult.get().code)

        // assert that our token has been approved
        token = manawan.services.vaultService.queryBy(ManawanToken::class.java, inputCriteria1).states[0].state.data
        assertEquals(ApprovalStatus.APPROVED, token.approvalStatus)

        // Now try to approve again - the contract should fail this.
        approveResult = manawan.startFlow(ApproveManawanToken(token.id, "Mr Approver", ApprovalStatus.APPROVED))
        network.runNetwork()

        assertEquals(StatusCode.CONTRACT_VERIFICATION_FAILURE.code, approveResult.get().code)
    }

    @Test
    fun approving_by_token_creator_fails() {
        val manawanTokenData = ManawanTokenDataBuilder().build()

        manawan.startFlow(CreateNewManawanAccountFlow())
        investor.startFlow(CreateNewInvestorAccountFlow(manawanTokenData.investorName))
        network.runNetwork()

        manawan.startFlow(ProposeManawanToken(manawanTokenData))
        network.runNetwork()

        //successful query means the state is stored at investor's vault. Flow went through.
        val inputCriteria1: QueryCriteria = QueryCriteria.VaultQueryCriteria().withStatus(StateStatus.UNCONSUMED)
        val token =
            investor.services.vaultService.queryBy(ManawanToken::class.java, inputCriteria1).states[0].state.data

        // Approve
        val approveResult = manawan.startFlow(ApproveManawanToken(token.id, manawanTokenData.createdBy, ApprovalStatus.APPROVED))
        network.runNetwork()

        assertEquals(StatusCode.CONTRACT_VERIFICATION_FAILURE.code, approveResult.get().code)
    }

    @Test
    fun approve_non_existing_manawan_token_fails() {
        val manawanTokenData =
            ManawanTokenBuilder(investor.info.legalIdentities[0], manawan.info.legalIdentities[0]).build()

        manawan.startFlow(CreateNewManawanAccountFlow())
        investor.startFlow(CreateNewInvestorAccountFlow(manawanTokenData.investorName))
        network.runNetwork()

        val approveFlow = ApproveManawanToken(manawanTokenData.id, "Mr Approver", ApprovalStatus.APPROVED)
        val approveFuture: Future<FlowResult<UUID>> = manawan.startFlow(approveFlow)
        manawan.startFlow(approveFlow)
        network.runNetwork()

        val error = approveFuture.get() as FlowResult.Error
        assertEquals(StatusCode.UNKNOWN_manawan_TOKEN.code, error.code)
    }
}