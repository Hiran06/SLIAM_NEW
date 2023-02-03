package com.r3.manawan.api.service

import com.r3.manawan.api.model.Investor
import com.r3.manawan.api.repository.InvestorRepository
import com.r3.manawan.cordapp.flows.accounts.CreateNewInvestorAccountFlow
import java.time.LocalDate
import java.util.UUID
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.concurrent.CordaFuture
import net.corda.core.messaging.CordaRPCOps
import net.corda.core.messaging.FlowHandle
import org.junit.After
import org.junit.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mockito.validateMockitoUsage
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify

class InvestorServiceTest {

    @Test
    fun verify_that_create_investor_calls_account_creation_flow() {
        val investorRepoMock: InvestorRepository = mock()
        val investorUuid = UUID.randomUUID()
        val mockFuture = mock<CordaFuture<UUID>> {
            on { get() } doReturn investorUuid
        }
        val mockFlowHandle = mock<FlowHandle<UUID>> {
            on { returnValue } doReturn mockFuture
        }
        val rpcMock = mock<CordaRPCOps> {
           on { startFlowDynamic(MockitoHelper.anyObject<Class<CreateNewInvestorAccountFlow>>(), any()) } doReturn mockFlowHandle
        }
        val connMock = mock<CordaRPCConnection> {
            on { proxy } doReturn rpcMock
        }

        val investor = Investor(
            id = investorUuid.toString(),
            investorName = "InvestorA",
            investorType = "Leasing",
            country = "DE",
            investorLEI = "12345",
            calculatedRiskLevel = "12345",
            investorAddress = "123 Investor ST, Berlin, Germany",
            primaryContactName = "Mr Investor",
            investorPrimaryPhone = "123445",
            investorPrimaryEmail = "investor@investor.com",
            state = null,
            createdBy = "john",
            createdDate = LocalDate.now()
        )

        val service = InvestorServiceImpl(connMock, investorRepoMock)
        service.createInvestorAccount(investor)

        verify(rpcMock).startFlowDynamic(MockitoHelper.anyObject<Class<CreateNewInvestorAccountFlow>>(), eq(investor.investorName))
        verify(investorRepoMock).save(eq(investor))
    }

    @After
    fun validate() {
        validateMockitoUsage()
    }
}