package com.r3.manawan.api.health

import com.r3.manawan.api.corda.NodeRPCConnection
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import net.corda.client.rpc.CordaRPCConnection
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.actuate.health.Health
import org.springframework.boot.actuate.health.HealthIndicator
import org.springframework.boot.actuate.health.Status
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component

@Component("node-health-manawan")
@Profile("corda")
class ManawanNodeHealthIndicator(@Autowired nodeRPCConnection: NodeRPCConnection) :
    NodeHealthIndicator(nodeRPCConnection.manawanRpcConnection)

@Component("node-health-investor")
@Profile("corda")
class InvestorNodeHealthIndicator(@Autowired nodeRPCConnection: NodeRPCConnection) :
    NodeHealthIndicator(nodeRPCConnection.investorRpcConnection)

@Component("node-health-originator")
@Profile("corda")
class OriginatorNodeHealthIndicator(@Autowired nodeRPCConnection: NodeRPCConnection) :
    NodeHealthIndicator(nodeRPCConnection.originatorRpcConnection)

open class NodeHealthIndicator(val conn: CordaRPCConnection) : HealthIndicator {

    companion object {
        val UNAVAILABLE = Status("UNAVAILABLE")
    }

    override fun health(): Health {
        val builder = Health.up()

        try {
            val rslt = CompletableFuture.runAsync {
                val nodeInfo = conn.proxy.nodeInfo()
                builder.withDetail("nodeIdentity", nodeInfo.legalIdentities.first().name.toString())
                builder.withDetail("notaries", getNotaries())
            }
            rslt.get(3000, TimeUnit.MILLISECONDS)
        } catch (e: Exception) {
            e.printStackTrace()
            return Health.status(UNAVAILABLE).withException(e).build()
        }

        return builder.build()
    }

    private fun getNotaries(): String {
        return conn.proxy.notaryIdentities()
            .map{ it -> it.name.toString() }
            .fold(""){ acc, s -> if (acc.length == 0)  s else "$acc, ${s}" }
    }
}