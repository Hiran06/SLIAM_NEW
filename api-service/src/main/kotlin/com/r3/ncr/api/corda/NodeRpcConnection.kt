package com.r3.ncr.api.corda

import com.r3.ncr.api.config.SecurityRole
import net.corda.client.rpc.CordaRPCClient
import net.corda.client.rpc.CordaRPCConnection
import net.corda.client.rpc.GracefulReconnect
import net.corda.core.utilities.NetworkHostAndPort
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Profile
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import jakarta.annotation.PostConstruct
import jakarta.annotation.PreDestroy

/**
 * Wraps RPC connections to a set of Corda nodes.
 */
@Component
@Profile("corda")
open class NodeRPCConnection(

    @Value("\${development}") private val isDevEnv: Boolean,

    @Value("\${corda-rpc.ncr.host}") private val ncrHost: String,
    @Value("\${corda-rpc.ncr.username}") private val ncrUsername: String,
    @Value("\${corda-rpc.ncr.password}") private val ncrPassword: String,
    @Value("\${corda-rpc.ncr.port}") private val ncrRpcPort: Int,

    @Value("\${corda-rpc.customer.host}") private val customerHost: String,
    @Value("\${corda-rpc.customer.username}") private val customerUsername: String,
    @Value("\${corda-rpc.customer.password}") private val customerPassword: String,
    @Value("\${corda-rpc.customer.port}") private val customerRpcPort: Int,

    @Value("\${corda-rpc.notary.host}") private val notaryHost: String,
    @Value("\${corda-rpc.notary.username}") private val notaryUsername: String,
    @Value("\${corda-rpc.notary.password}") private val notaryPassword: String,
    @Value("\${corda-rpc.notary.port}") private val notaryRpcPort: Int

) : AutoCloseable {

    private val logger: Logger = LoggerFactory.getLogger(NodeRPCConnection::class.java)

    lateinit var ncrRpcConnection: CordaRPCConnection
    lateinit var customerRpcConnection: CordaRPCConnection
    private var notaryRpcConnection: CordaRPCConnection? = null

    @PostConstruct
    fun initialiseNodeRPCConnection() {

        logger.info("Connecting to NCR node on $ncrHost:$ncrRpcPort as $ncrUsername")
        var rpcAddress = NetworkHostAndPort(ncrHost, ncrRpcPort)
        var rpcClient = CordaRPCClient(rpcAddress)

        ncrRpcConnection = rpcClient.start(
            ncrUsername,
            ncrPassword,
            GracefulReconnect(
                maxAttempts = -1,
                onDisconnect = { logger.warn("Disconnected from ncr node!") },
                onReconnect = { logger.warn("Reconnecting to ncr node...") }
            )
        )

        logger.info("Connecting to Client node on $customerHost:$customerRpcPort as $customerUsername")
        rpcAddress = NetworkHostAndPort(customerHost, customerRpcPort)
        rpcClient = CordaRPCClient(rpcAddress)

        customerRpcConnection = rpcClient.start(
            customerUsername,
            customerPassword,
            GracefulReconnect(
                maxAttempts = -1,
                onDisconnect = { logger.warn("Disconnected from customer node!") },
                onReconnect = { logger.warn("Reconnecting to customer node...") }
            )
        )

        if (isDevEnv) {
            logger.info("Connecting to Notary node on $notaryHost:$notaryRpcPort as $notaryUsername")
            rpcAddress = NetworkHostAndPort(notaryHost, notaryRpcPort)
            rpcClient = CordaRPCClient(rpcAddress)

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
    }

    @PreDestroy
    override fun close() {
        ncrRpcConnection.notifyServerAndClose()
        customerRpcConnection.notifyServerAndClose()
        notaryRpcConnection?.notifyServerAndClose()
    }

    fun getNodeConnectionByRole(): CordaRPCConnection {
        val auth: Authentication = SecurityContextHolder.getContext().authentication
        val roles = auth.authorities.map { a -> a.toString() }

        return if(roles.contains(SecurityRole.NCR_ADMIN.roleName)){
            ncrRpcConnection
        }else if(roles.contains(SecurityRole.NCR_CLIENT.roleName)){
            customerRpcConnection
        }else{
            ncrRpcConnection
        //throw InvalidUserRoleException("Role $roles is not associate to any Corda Node")
        }
    }

}