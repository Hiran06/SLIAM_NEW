package com.r3.ncr.api.service

import com.r3.ncr.api.dto.AssetDto
import com.r3.ncr.api.events.EventPublisher
import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.ServiceProviderRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.asset.ProposeAssetIssuanceFlow
import com.r3.ncr.cordapp.states.asset.AssetIdentifier
import com.r3.ncr.cordapp.states.asset.AssetStatus
import io.restassured.RestAssured
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.concurrent.CordaFuture
import net.corda.core.messaging.CordaRPCOps
import net.corda.core.messaging.FlowHandle
import org.junit.After
import org.junit.Test
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.ArgumentMatchers
import org.mockito.Mockito
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.boot.web.server.LocalServerPort
import org.springframework.test.context.junit.jupiter.SpringExtension
import java.time.LocalDateTime
import java.util.*

@ExtendWith(SpringExtension::class)
@SpringBootTest(
    classes = [com.r3.ncr.api.NcrAppApplication::class],
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)

class AssetServiceTest {

    @LocalServerPort
    val port = 0

    @MockBean
    private lateinit var assetService: AssetService

    @BeforeEach
    fun setup() {
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails()
        RestAssured.port = port
    }

    @AfterEach
    fun clean() {}

    @Test
    fun test_propose_asset_issuance_and_starts_flow() {
        val assetRepoMock: AssetRepository = mock()
        val assetAuditServiceMock: AssetAuditService = mock()
        val serviceProviderRepoMock: ServiceProviderRepository = mock()
        val siteRepoMock: SiteRepository = mock()
        val eventPublisherMock: EventPublisher = mock()

        val asset = prepareSampleAsset()
        val mockFuture = mock<CordaFuture<FlowResult<AssetIdentifier>>> {
            on { get() } doReturn FlowResult.Success(AssetIdentifier(UUID.randomUUID(), UUID.randomUUID(), AssetStatus.PendingApproval, UUID.randomUUID()))
        }
        val mockFlowHandle = mock<FlowHandle<FlowResult<AssetIdentifier>>> {
            on { returnValue } doReturn mockFuture
        }

        val rpcMock = mock<CordaRPCOps> {
            on { startFlowDynamic(MockitoHelper.anyObject<Class<ProposeAssetIssuanceFlow.Initiator>>(), ArgumentMatchers.any()) } doReturn mockFlowHandle
        }

        val ncrConnMock = mock<CordaRPCConnection> {
            on { proxy } doReturn rpcMock
        }
        val customerConnMock = mock<CordaRPCConnection> {
            on { proxy } doReturn rpcMock
        }

        val service = AssetServiceImpl(assetRepoMock, assetAuditServiceMock, serviceProviderRepoMock, siteRepoMock, ncrConnMock, customerConnMock, eventPublisherMock)
        service.proposeAssetIssuance(asset, "unknown", false)

        verify(rpcMock).startFlowDynamic(MockitoHelper.anyObject<Class<ProposeAssetIssuanceFlow.Initiator>>(),
            ArgumentMatchers.any()
        )
    }

    private fun prepareSampleAsset(): AssetDto {
        return AssetDto(
            assetType = AssetType.ATM,
            itemInstance = "IT-ATM" + Random().nextInt(),
            manufacturer = "Test",
            productId = "PR-ATM-" + Random().nextInt(),
            serialNbr = "#SR-ATM-" + Random().nextInt(),
            softwareKeyId = "v2.1",
            owner = "Test",
            retired = false,
            status = AssetStatus.Initialized,
            atDestination = false,
            createdBy = "0",
            updatedBy = "0",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
            active = true,
            customer = null,
            serviceProvider = null,
            site = null,
            scanLatitude = "13.24215",
            scanLongitude = "-80.523517",
            contracts = emptyList(),
            services = emptyList()
        )
    }

    @After
    fun validate() {
        Mockito.validateMockitoUsage()
    }

}