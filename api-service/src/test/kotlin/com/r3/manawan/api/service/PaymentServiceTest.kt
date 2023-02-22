package com.r3.manawan.api.service

import com.r3.manawan.api.client.dto.DefaultPaymentDto
import com.r3.manawan.api.client.dto.InsurancePaymentDto
import com.r3.manawan.api.client.dto.convertToDto
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.payment.CreateDefaultPayments
import com.r3.manawan.cordapp.flows.payment.CreateInsurancePayments
import com.r3.manawan.cordapp.flows.payment.RunningFeePayments
import java.math.BigDecimal
import java.util.UUID
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.concurrent.CordaFuture
import net.corda.core.identity.Party
import net.corda.core.messaging.CordaRPCOps
import net.corda.core.messaging.FlowHandle
import org.junit.After
import org.junit.Test
import org.mockito.ArgumentMatchers
import org.mockito.Mockito
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify

class PaymentServiceTest {

    @Test
    fun test_create_running_fee_payment_flow() {
        val investorMock: Party = mock()
        val manawanMock: Party = mock()
        val token = ManawanTokenBuilder(investorMock, manawanMock).build().copy(notionalValue = 1000450.0)
        token.convertToDto()

        val mockFlowResultFuture = mock<CordaFuture<FlowResult<List<UUID>>>> {
            on { get() } doReturn FlowResult.Success(listOf(UUID.randomUUID()))
        }
        val mockFlowHandle = mock<FlowHandle<FlowResult<List<UUID>>>> {
            on { returnValue } doReturn mockFlowResultFuture
        }
        val mock = mock<CordaRPCOps> {
            on { startFlowDynamic(MockitoHelper.anyObject<Class<RunningFeePayments>>(), ArgumentMatchers.any()) } doReturn mockFlowHandle
        }

        val connMock = mock<CordaRPCConnection> {
            on { proxy } doReturn mock
        }

        val service = InvestorPaymentServiceImpl(connMock)
        val id = service.createRunningFeePayments()
        verify(mock).startFlowDynamic(MockitoHelper.anyObject<Class<RunningFeePayments>>())
        assert(id!! == mockFlowResultFuture.get().result)
    }

    @Test
    fun test_create_default_fee_payment_flow() {
        val defaultPayments = listOf<DefaultPaymentDto>(DefaultPaymentDto(originatorAccountId = UUID.randomUUID(), basisTokenId = UUID.randomUUID(), paymentAmount = BigDecimal(
            1245.09)))

        val mockFuture = mock<CordaFuture<FlowResult<List<UUID>>>> {
            on { get() } doReturn FlowResult.Success(listOf(UUID.randomUUID()))
        }
        val mockFlowHandle = mock<FlowHandle<FlowResult<List<UUID>>>> {
            on { returnValue } doReturn mockFuture
        }
        val rpcMock = mock<CordaRPCOps> {
            on { startFlowDynamic(MockitoHelper.anyObject<Class<CreateDefaultPayments>>(), ArgumentMatchers.any()) } doReturn mockFlowHandle
        }
        val connMock = mock<CordaRPCConnection> {
            on { proxy } doReturn rpcMock
        }

        val service = ManawanPaymentServiceImpl(connMock)
        val id = service.createDefaultPayment(defaultPayments)

        verify(rpcMock).startFlowDynamic(
            MockitoHelper.anyObject<Class<CreateDefaultPayments>>(),
            ArgumentMatchers.any()
        )
        assert(id == mockFuture.get().result)
    }

    @Test
    fun test_create_insurance_fee_payment_flow() {
        val insurancePayments = listOf<InsurancePaymentDto>(InsurancePaymentDto(originatorAccountId = UUID.randomUUID(), basisTokenId = UUID.randomUUID(), paymentAmount = BigDecimal(
            1245.09)))

        val mockFuture = mock<CordaFuture<FlowResult<List<UUID>>>> {
            on { get() } doReturn FlowResult.Success(listOf(UUID.randomUUID()))
        }
        val mockFlowHandle = mock<FlowHandle<FlowResult<List<UUID>>>> {
            on { returnValue } doReturn mockFuture
        }
        val rpcMock = mock<CordaRPCOps> {
            on { startFlowDynamic(MockitoHelper.anyObject<Class<CreateInsurancePayments>>(), ArgumentMatchers.any()) } doReturn mockFlowHandle
        }
        val connMock = mock<CordaRPCConnection> {
            on { proxy } doReturn rpcMock
        }

        val service = ManawanPaymentServiceImpl(connMock)
        val id = service.createInsurancePayment(insurancePayments)

        verify(rpcMock).startFlowDynamic(
            MockitoHelper.anyObject<Class<CreateInsurancePayments>>(),
            ArgumentMatchers.any()
        )
        assert(id == mockFuture.get().result)
    }

    @After
    fun validate() {
        Mockito.validateMockitoUsage()
    }
}