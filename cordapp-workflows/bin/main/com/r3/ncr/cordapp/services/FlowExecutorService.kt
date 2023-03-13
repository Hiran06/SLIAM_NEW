package com.r3.ncr.cordapp.services

import net.corda.core.flows.FlowLogic
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.serialization.SingletonSerializeAsToken
import java.util.concurrent.Executors

@CordaService
class FlowExecutorService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    private val executor = Executors.newFixedThreadPool(5)

    fun startFlow(flow: FlowLogic<*>) {
        val worker = Runnable { serviceHub.startFlow(flow) }
        executor.execute(worker)
    }
}

