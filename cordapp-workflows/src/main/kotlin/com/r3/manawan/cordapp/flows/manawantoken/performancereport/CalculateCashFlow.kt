package com.r3.manawan.cordapp.flows.manawantoken.performancereport

import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenCalculationService
import java.util.UUID
import net.corda.core.flows.StartableByRPC

@StartableByRPC
class CalculateCashFlow(private val manawanTokenId: UUID) : BaseInitiator<Double>() {

    override fun call(): FlowResult<Double> =
        FlowResult.Success(
            serviceHub.cordaService(ManawanTokenCalculationService::class.java)
                .calculateCashFlow(manawanTokenId)
        )
}
