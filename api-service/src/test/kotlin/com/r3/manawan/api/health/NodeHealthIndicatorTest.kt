package com.r3.manawan.api.health

import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.identity.CordaX500Name
import net.corda.core.identity.Party
import net.corda.core.messaging.CordaRPCOps
import net.corda.core.node.NodeInfo
import org.junit.Assert
import org.junit.jupiter.api.Test
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.mock
import org.mockito.stubbing.Answer
import org.springframework.boot.actuate.health.Status

class NodeHealthIndicatorTest {

    @Test
    fun testNotariesIncludedInIndicatorResponse() {
        val identityMock = mock<Party> {
            on { name } doReturn CordaX500Name("manawan", "manawan", "DE")
        }
        val notaryMock = mock<Party> {
            on { name } doReturn CordaX500Name("notary", "manawan", "DE")
        }
        val nodeInfoMock = mock<NodeInfo> {
            on { legalIdentities } doReturn listOf(identityMock)
        }
        val proxyMock = mock<CordaRPCOps> {
            on { notaryIdentities() } doReturn listOf(notaryMock)
            on { nodeInfo() } doReturn nodeInfoMock
        }
        val connMock = mock<CordaRPCConnection> {
            on { proxy } doReturn proxyMock
        }

        val indicator = NodeHealthIndicator(connMock)

        val healthResponse = indicator.health()

        Assert.assertEquals(Status.UP, healthResponse.status)
        Assert.assertEquals(identityMock.name.toString(), healthResponse.details.get("nodeIdentity") as String)
        Assert.assertEquals(notaryMock.name.toString(), healthResponse.details.get("notaries") as String)
    }

    @Test
    fun testEmptyNotaries() {
        val identityMock = mock<Party> {
            on { name } doReturn CordaX500Name("manawan", "manawan", "DE")
        }
        val nodeInfoMock = mock<NodeInfo> {
            on { legalIdentities } doReturn listOf(identityMock)
        }
        val proxyMock = mock<CordaRPCOps> {
            on { notaryIdentities() } doReturn emptyList()
            on { nodeInfo() } doReturn nodeInfoMock
        }
        val connMock = mock<CordaRPCConnection> {
            on { proxy } doReturn proxyMock
        }

        val indicator = NodeHealthIndicator(connMock)

        val healthResponse = indicator.health()

        Assert.assertEquals(Status.UP, healthResponse.status)
        Assert.assertEquals(identityMock.name.toString(), healthResponse.details.get("nodeIdentity") as String)
        Assert.assertEquals("", healthResponse.details.get("notaries") as String)
    }


    @Test
    fun testBlockingNodeCall() {
        val proxyMock = mock<CordaRPCOps> {
            on { notaryIdentities() } doAnswer Answer() {
                Thread.sleep(4000)
            }
            on { nodeInfo() } doAnswer Answer() {
                Thread.sleep(4000)
            }
        }
        val connMock = mock<CordaRPCConnection> {
            on { proxy } doReturn proxyMock
        }

        val indicator = NodeHealthIndicator(connMock)

        val healthResponse = indicator.health()

        Assert.assertEquals(NodeHealthIndicator.UNAVAILABLE, healthResponse.status)
    }
}