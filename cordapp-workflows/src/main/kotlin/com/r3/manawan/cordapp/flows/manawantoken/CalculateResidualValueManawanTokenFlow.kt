package com.r3.manawan.cordapp.flows.manawantoken

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenCalculationService
import java.util.UUID
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC

@InitiatingFlow
@StartableByRPC
class CalculateResidualValueManawanTokenFlow(
    private val tokenId: UUID
) : BaseInitiator<Double>() {

    @Suspendable
    override fun call(): FlowResult<Double> {
        log("Calculation residual value...")
        val calculationService = serviceHub.cordaService(ManawanTokenCalculationService::class.java)
        val residualValue = try {
            calculationService.calculateResidualValue(tokenId).toDouble()
        } catch (ex: NullPointerException) {
            0.0
        }
        return FlowResult.Success(residualValue)
    }
}
