package com.r3.manawan.cordapp.flows

import java.time.LocalDate
import java.time.ZoneId
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.StartableByRPC

@StartableByRPC
class GetClockDate : FlowLogic<FlowResult<LocalDate>>() {
    override fun call(): FlowResult<LocalDate> =
        FlowResult.Success(serviceHub.clock.instant().atZone(ZoneId.of("UTC")).toLocalDate())
}