package com.r3.manawan.api.corda

import javax.annotation.PostConstruct
import javax.annotation.PreDestroy
import kotlin.concurrent.thread
import net.corda.client.rpc.CordaRPCClient
import net.corda.client.rpc.CordaRPCConnection
import net.corda.client.rpc.GracefulReconnect
import net.corda.core.utilities.NetworkHostAndPort
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component

/**
 * Wraps RPC connections to a set of Corda nodes.
 */
@Component
@Profile("corda")
open class NodeRPCConnection(
    @Value("\${corda-rpc.manawan.host}") private val manawanHost: String,
    @Value("\${corda-rpc.manawan.username}") private val manawanUsername: String,
    @Value("\${corda-rpc.manawan.password}") private val manawanPassword: String,
    @Value("\${corda-rpc.manawan.port}") private val manawanRpcPort: Int,

    @Value("\${corda-rpc.originator.host}") private val originatorHost: String,
    @Value("\${corda-rpc.originator.username}") private val originatorUsername: String,
    @Value("\${corda-rpc.originator.password}") private val originatorPassword: String,
    @Value("\${corda-rpc.originator.port}") private val originatorRpcPort: Int,

    @Value("\${corda-rpc.investor.host}") private val investorHost: String,
    @Value("\${corda-rpc.investor.username}") private val investorUsername: String,
    @Value("\${corda-rpc.investor.password}") private val investorPassword: String,
    @Value("\${corda-rpc.investor.port}") private val investorRpcPort: Int,

    @Value("\${corda-rpc.notary.host}") private val notaryHost: String,
    @Value("\${corda-rpc.notary.username}") private val notaryUsername: String,
    @Value("\${corda-rpc.notary.password}") private val notaryPassword: String,
    @Value("\${corda-rpc.notary.port}") private val notaryRpcPort: Int,
    @Value("\${development}") private val isDevEnv: Boolean
) : AutoCloseable {

    private val logger: Logger = LoggerFactory.getLogger(NodeRPCConnection::class.java)

    lateinit var manawanRpcConnection: CordaRPCConnection

    lateinit var originatorRpcConnection: CordaRPCConnection

    lateinit var investorRpcConnection: CordaRPCConnection

    var notaryRpcConnection: CordaRPCConnection? = null

    @PostConstruct
    fun initialiseNodeRPCConnection() {

        logger.info("Connecting to Manawan node on $manawanHost:$manawanRpcPort as $manawanUsername")
        var rpcAddress = NetworkHostAndPort(manawanHost, manawanRpcPort)
        var rpcClient = CordaRPCClient(rpcAddress)

        manawanRpcConnection = rpcClient.start(
            manawanUsername,
            manawanPassword,
            GracefulReconnect(
                maxAttempts = -1,
                onDisconnect = { logger.warn("Disconnected from Manawan node!") },
                onReconnect = { logger.warn("Reconnecting to Manawan node...") }
            )
        )

        logger.info("Connecting to Originator node on $originatorHost:$originatorRpcPort as $originatorUsername")
        rpcAddress = NetworkHostAndPort(originatorHost, originatorRpcPort)
        rpcClient = CordaRPCClient(rpcAddress)

        originatorRpcConnection = rpcClient.start(
            originatorUsername,
            originatorPassword,
            GracefulReconnect(
                maxAttempts = -1,
                onDisconnect = { logger.warn("Disconnected from Originator node!") },
                onReconnect = { logger.warn("Reconnecting to Originator node...") }
            )
        )

        logger.info("Connecting to Investor node on $investorHost:$investorRpcPort as $investorUsername")
        rpcAddress = NetworkHostAndPort(investorHost, investorRpcPort)
        rpcClient = CordaRPCClient(rpcAddress)

        investorRpcConnection = rpcClient.start(
            investorUsername,
            investorPassword,
            GracefulReconnect(
                maxAttempts = -1,
                onDisconnect = { logger.warn("Disconnected from Investor node!") },
                onReconnect = { logger.warn("Reconnecting to Investor node...") }
            )
        )

        logger.info("Connecting to Notary node on $notaryHost:$notaryRpcPort as $notaryUsername")
        rpcAddress = NetworkHostAndPort(notaryHost, notaryRpcPort)
        rpcClient = CordaRPCClient(rpcAddress)

        if (isDevEnv)
            notaryRpcConnection = rpcClient.start(
                notaryUsername,
                notaryPassword,
                GracefulReconnect(
                    maxAttempts = -1,
                    onDisconnect = { logger.warn("Disconnected from Notary node!") },
                    onReconnect = { logger.warn("Reconnecting to Notary node...") }
                )
            )
    }

    @PreDestroy
    override fun close() {
        manawanRpcConnection.notifyServerAndClose()
        originatorRpcConnection.notifyServerAndClose()
        investorRpcConnection.notifyServerAndClose()
        notaryRpcConnection?.notifyServerAndClose()
    }
}