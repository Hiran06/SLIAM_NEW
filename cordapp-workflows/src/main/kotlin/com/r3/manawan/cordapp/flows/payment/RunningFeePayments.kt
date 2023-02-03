package com.r3.manawan.cordapp.flows.payment

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.services.ManawanRepository
import com.r3.manawan.cordapp.states.ManawanToken
import java.util.UUID
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC

/**
 * Top level flow running on an investor node via cron job from api-service at end of every month
 * Compute running fees for tokens which are approved and notional value has been calculated
 */
@InitiatingFlow
@StartableByRPC
class RunningFeePayments: BaseInitiator<List<UUID>>() {

    @Suspendable
    override fun call(): FlowResult<List<UUID>> {
        logger.info("Running RunningFeePayments flow")
        val manawanRepository: ManawanRepository = serviceHub.cordaService(ManawanRepository::class.java)
        // We compute running fees for tokens which are approved and notional value is calculated
        val tokens: List<StateAndRef<ManawanToken>> = manawanRepository.findAllApprovedAndNonNullNotionalTokens()
        val result = tokens.map {  token ->
            subFlow(CreateRunningFeePayments(token))
            token.state.data.id
        }
        return FlowResult.Success(result)
    }
}