package com.r3.manawan.api.service

import com.r3.manawan.api.client.dto.convertToDto
import com.r3.manawan.api.model.Investor
import net.corda.core.concurrent.CordaFuture
import net.corda.core.contracts.StateAndRef
import net.corda.core.contracts.TransactionState
import net.corda.core.identity.Party
import net.corda.core.messaging.CordaRPCOps
import net.corda.core.messaging.FlowHandle
import net.corda.core.node.services.Vault
import org.junit.After
import org.junit.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.validateMockitoUsage
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import java.util.UUID
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.accounts.LookUpInvestorAccountFlow
import com.r3.manawan.cordapp.flows.accounts.LookUpOriginatorAccountFlow
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.states.ManawanToken
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.node.services.vault.PageSpecification
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.Sort

class ManawanTokenServiceTest {

    @Test
    fun test_propose_manawan_token_looks_up_parties_and_starts_flow() {
        val investorMock: Party = mock()
        val manawanMock: Party = mock()
        val token = ManawanTokenBuilder(investorMock, manawanMock).build()
        val dto = token.convertToDto()

        val investor = Investor(UUID.randomUUID().toString(), "Investor")

        val mockFlowResultFuture = mock<CordaFuture<FlowResult<UUID>>> {
            on { get() } doReturn FlowResult.Success(UUID.randomUUID())
        }
        val mockFlowHandle = mock<FlowHandle<FlowResult<UUID>>> {
            on { returnValue } doReturn mockFlowResultFuture
        }
        val rpcMock = mock<CordaRPCOps> {
            on { startFlowDynamic(MockitoHelper.anyObject<Class<ProposeManawanToken>>(), any()) } doReturn mockFlowHandle
        }
        val connMock = mock<CordaRPCConnection> {
            on { proxy } doReturn rpcMock
        }

        val service = ManawanTokenServiceImpl(connMock)
        service.proposeToken(investor, dto)

        verify(rpcMock).startFlowDynamic(MockitoHelper.anyObject<Class<LookUpInvestorAccountFlow>>(), any())
        verify(rpcMock).startFlowDynamic(MockitoHelper.anyObject<Class<LookUpOriginatorAccountFlow>>(), any())
        verify(rpcMock).startFlowDynamic(MockitoHelper.anyObject<Class<ProposeManawanToken>>(), any())
    }

    @Test
    fun get_manawan_tokens_correctly_calls_converter() {
        val investorMock: Party = mock()
        val manawanMock: Party = mock()
        val token = ManawanTokenBuilder(investorMock, manawanMock).build()

        val txStateMock: TransactionState<ManawanToken> = mock {
            on { data } doReturn token
        }
        val stateAndRefMock: StateAndRef<ManawanToken> = mock {
            on { state } doReturn txStateMock
        }
        val pageMock: Vault.Page<ManawanToken> = mock {
            on { states } doReturn listOf(stateAndRefMock)
        }
        val rpcMock = mock<CordaRPCOps> {
            on { vaultQuery(MockitoHelper.anyObject<Class<ManawanToken>>()) } doReturn pageMock
            on { vaultQueryBy(
                MockitoHelper.anyObject<QueryCriteria>(),
                MockitoHelper.anyObject<PageSpecification>(),
                MockitoHelper.anyObject<Sort>(),
                MockitoHelper.anyObject<Class<ManawanToken>>()
            ) } doReturn pageMock
        }
        val connMock = mock<CordaRPCConnection> {
            on { proxy } doReturn rpcMock
        }

        val service = ManawanTokenServiceImpl(connMock)
        service.getTokens(listOf("manawan-admin"), "")

        verify(rpcMock).vaultQueryBy(
            MockitoHelper.anyObject<QueryCriteria>(),
            MockitoHelper.anyObject<PageSpecification>(),
            MockitoHelper.anyObject<Sort>(),
            MockitoHelper.anyObject<Class<ManawanToken>>()
        )
    }

    @After
    fun validate() {
        validateMockitoUsage()
    }
}