package com.r3.ncr.cordapp.flows.query

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.service.ServiceState
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.StartableByRPC
import net.corda.core.node.services.Vault
import net.corda.core.node.services.vault.PageSpecification

object ServiceQueryFlows {
    @StartableByRPC
    class ListServicesStatesForAsset(
        private val serialNbr: String,
        private val pageSpecification: PageSpecification = PageSpecification(pageNumber = 1, pageSize = 200)
    ) : FlowLogic<FlowResult<Vault.Page<ServiceState>>>() {
        @Suspendable
        override fun call(): FlowResult<Vault.Page<ServiceState>> {
            return try {
                val ledgerRepository = serviceHub.cordaService(LedgerRepository::class.java)
                FlowResult.Success(ledgerRepository.findServiceStatesByAsset(serialNbr, pageSpecification))
            } catch (e: Exception) {
                FlowResult.Error(StatusCode.SOMETHING_WENT_WRONG, e)
            }
        }
    }
}