package com.r3.manawan.api.service

import com.r3.manawan.api.model.BasisToken
import com.r3.manawan.api.model.enum.PaymentMethod
import com.r3.manawan.api.model.enum.Status
import com.r3.manawan.api.repository.BasisTokenRepository
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.basistoken.BasisTokenIssueInitiator
import com.r3.manawan.cordapp.states.BasisTokenIdentifier
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.concurrent.CordaFuture
import net.corda.core.messaging.CordaRPCOps
import net.corda.core.messaging.FlowHandle
import org.junit.After
import org.junit.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.validateMockitoUsage
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify

class BasisTokenServiceTest {

    @Test
    fun test_create_basis_token_looks_up_parties_and_starts_flow() {
        val basisTokenRepoMock: BasisTokenRepository = mock()
        val token = buildToken()
        val mockFuture = mock<CordaFuture<FlowResult<BasisTokenIdentifier>>> {
            on { get() } doReturn FlowResult.Success(BasisTokenIdentifier(UUID.randomUUID(), UUID.randomUUID()))
        }
        val mockFlowHandle = mock<FlowHandle<FlowResult<BasisTokenIdentifier>>> {
            on { returnValue } doReturn mockFuture
        }
        val rpcMock = mock<CordaRPCOps> {
           on { startFlowDynamic(MockitoHelper.anyObject<Class<BasisTokenIssueInitiator>>(), any()) } doReturn mockFlowHandle
        }
        val connMock = mock<CordaRPCConnection> {
            on { proxy } doReturn rpcMock
        }

        val service = BasisTokenServiceImpl(basisTokenRepoMock, connMock)
        service.createBasisToken(token, UUID.randomUUID().toString())

        verify(rpcMock).startFlowDynamic(MockitoHelper.anyObject<Class<BasisTokenIssueInitiator>>(), any())
    }

    fun buildToken() = BasisToken(
        id = null,
        originatorId = UUID.randomUUID().toString(),
        businessType = "String",
        customerId = UUID.randomUUID().toString(),
        customerGivenName = null,
        name1 = null,
        name2 = null,
        name3 = null,
        streetAddress = "100 High St",
        city = "Berlin",
        postalCode = "AAA",
        country = "DE",
        taxId = "123",
        vatId = "123",
        crefoId = "123",
        crefoPd = BigDecimal.valueOf(0),
        crefoScore = 100,
        dateIndex = LocalDate.now(),
        customerIndustryCode = "Leasing",
        commercialRegister = "ABC",
        commercialRegisterNumber = "ABC",
        contractNumber = 1,
        paymentCycle = 1,
        paymentMethod = PaymentMethod.L,
        activationDate = LocalDate.now(),
        dateOrderIncome = LocalDate.now(),
        assetClass = "Bike",
        assetModel = "Cube Stereo",
        assetSerial = "12345",
        assetPurchasePrice = BigDecimal.valueOf(2000.00),
        assetPurchaseCurrency = "EUR",
        legalContractStartDate = LocalDate.now(),
        legalContractEndDate = LocalDate.now().plusYears(2),
        deliveryDate = LocalDate.now(),
        legalContractTermMoths = 24,
        legalContractType = "",
        legalContractResidualValue = BigDecimal.valueOf(100.00),
        legalContractMonthlyRate = BigDecimal.valueOf(10.0),
        legalContractMonthlyInsuranceRate = BigDecimal.valueOf(1.0),
        legalContractLeasingFactor = BigDecimal.valueOf(1.0),
        originalClaim = BigDecimal.valueOf(2000.00),
        remainingTerm = 24,
        outstandingClaim = BigDecimal.valueOf(2000.00),
        overduePayments = 0,
        contractStatus = 0,
        status = Status.NonStarted,
        ledgerId = null,
        fileStorage = null,
        manawanTokenId = null,
        paymentState = null
    )

    @After
    fun validate() {
        validateMockitoUsage()
    }
}