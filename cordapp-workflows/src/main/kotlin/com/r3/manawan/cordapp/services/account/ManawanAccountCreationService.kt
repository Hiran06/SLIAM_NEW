package com.r3.manawan.cordapp.services.account

import com.r3.manawan.cordapp.flows.accounts.CreateNewManawanAccountFlow
import com.r3.manawan.cordapp.services.FlowExecutorService
import com.r3.manawan.cordapp.util.Parties
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.node.services.ServiceLifecycleEvent
import net.corda.core.serialization.SingletonSerializeAsToken
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@CordaService
class ManawanAccountCreationService(private val appServiceHub: AppServiceHub) : SingletonSerializeAsToken() {

    private val logger: Logger = LoggerFactory.getLogger(ManawanAccountCreationService::class.java)

    init {
        appServiceHub.register {
            val party = appServiceHub.myInfo.legalIdentities[0]
            if (party.name.equals(Parties.manawan.getX500Name())) {
                logger.info("Registering ManawanAccountCreationService on ${party.name}")
                if (it == ServiceLifecycleEvent.STATE_MACHINE_STARTED) {
                    val execService: FlowExecutorService = appServiceHub.cordaService(FlowExecutorService::class.java)
                    logger.info("Starting CreateNewManawanAccountFlow")
                    execService.startFlow(CreateNewManawanAccountFlow())
                }
            } else {
                logger.info("Not registering ManawanAccountCreationService as not on Manawan master node:  ${party.name}")
            }
        }
    }
}


