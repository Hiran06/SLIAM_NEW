package com.r3.manawan.cordapp.flows

import co.paralleluniverse.fibers.Suspendable
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC

/**
 * It is used only for testing purposes
 */
@StartableByRPC
@InitiatingFlow
class SimpleFlow : FlowLogic<Unit>() {

    @Suspendable
    override fun call() {
        logger.info("Running SimpleFlow...")
    }
}