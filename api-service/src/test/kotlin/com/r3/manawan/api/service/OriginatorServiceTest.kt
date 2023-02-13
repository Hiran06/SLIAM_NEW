package com.r3.manawan.api.service

import com.r3.manawan.api.model.Originator
import com.r3.manawan.api.repository.OriginatorRepository
import com.r3.manawan.cordapp.flows.accounts.CreateNewOriginatorAccountFlow
import java.time.LocalDate
import java.util.UUID
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.concurrent.CordaFuture
import net.corda.core.identity.Party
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

class OriginatorServiceTest {

    @Test
    fun verify_that_create_originator_calls_account_creation_flow() {
        val manawanMock: Party = mock()
        val originatorUuid = UUID.randomUUID()
        val originatorRepoMock: OriginatorRepository = mock()
        val mockFuture = mock<CordaFuture<UUID>> {
            on { get() } doReturn originatorUuid
        }
        val mockFlowHandle = mock<FlowHandle<UUID>> {
            on { returnValue } doReturn mockFuture
        }
        val rpcMock = mock<CordaRPCOps> {
            on { partiesFromName("Manawan", false) } doReturn setOf(manawanMock)
            on { startFlowDynamic(MockitoHelper.anyObject<Class<CreateNewOriginatorAccountFlow>>(), any()) } doReturn mockFlowHandle
        }
        val connMock = mock<CordaRPCConnection> {
            on { proxy } doReturn rpcMock
        }

        val originator = Originator(
            originatorName = "BikeLeasing",
            legalEntity = "BikeLeasing GmBH",
            country = "DE",
            tradeRegisterNumber = "12345",
            licenceType = "licence",
            regulator = "BaFin",
            address = "123 Bike St, Uslar, Germany",
            legalRepresentative = "Mr BikeLeasing",
            businessActivityType = "BikeLeasing",
            incorporationDate = "01/01/01",
            primaryPhone = "123456",
            primaryEmail = "admin@bikeleasing.de",
            createdBy = "",
            createdDate = LocalDate.now()
        )
        originator.id = originatorUuid.toString()

        val service = OriginatorServiceImpl(connMock, originatorRepoMock)
        service.createOriginatorAccount(originator)
        
        verify(rpcMock).startFlowDynamic(MockitoHelper.anyObject<Class<CreateNewOriginatorAccountFlow>>(), eq(originator.originatorName))
        verify(originatorRepoMock).save(originator)
    }

    @After
    fun validate() {
        validateMockitoUsage()
    }
}