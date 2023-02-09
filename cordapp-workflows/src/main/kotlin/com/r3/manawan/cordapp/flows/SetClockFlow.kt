package com.r3.manawan.cordapp.flows

import co.paralleluniverse.fibers.Suspendable
import java.time.LocalDate
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.StartableByRPC
import net.corda.core.flows.StartableByService
import net.corda.node.utilities.DemoClock

/**
 * Flow to advance node clock for demo/test purpose. Not recommended to be used in production systems
 * To enable this, set useTestClock=true in node.conf
 */
@StartableByRPC
@StartableByService
class SetClockFlow(private val date: LocalDate) : FlowLogic<FlowResult<String>>() {

    @Suspendable
    override fun call(): FlowResult<String> {
        (serviceHub.clock as DemoClock).updateDate(date)
        logger.info("New clock is " + serviceHub.clock.instant())
        return FlowResult.Success("Clock update with instant ${serviceHub.clock.instant()}")
    }
}