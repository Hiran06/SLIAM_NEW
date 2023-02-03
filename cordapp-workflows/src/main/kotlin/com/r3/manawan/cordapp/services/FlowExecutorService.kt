package com.r3.manawan.cordapp.services

import com.r3.corda.lib.accounts.workflows.internal.accountService
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.accounts.CreateNewManawanAccountFlow
import net.corda.core.flows.FlowLogic
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.serialization.SingletonSerializeAsToken
import java.util.concurrent.Executors

@CordaService
class FlowExecutorService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    private val executor = Executors.newFixedThreadPool(5)

//    init {
//        serviceHub.register {
//            val party = serviceHub.myInfo.legalIdentities[0]
//            if (party.name.organisation.startsWith("Manawan")) {
//                try {
//                    startFlow(CreateNewManawanAccountFlow())
//                } catch (e: Exception) {
//                    // Ignore
//                }
//            }
//        }
//    }

    fun startFlow(flow: FlowLogic<*>) {
        val worker = Runnable { serviceHub.startFlow(flow) }
        executor.execute(worker)
    }
}

