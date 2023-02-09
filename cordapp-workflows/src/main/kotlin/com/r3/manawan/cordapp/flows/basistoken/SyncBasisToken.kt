package com.r3.manawan.cordapp.flows.basistoken

import co.paralleluniverse.fibers.Suspendable
import com.r3.corda.lib.accounts.workflows.flows.ShareStateAndSyncAccounts
import com.r3.manawan.cordapp.services.ManawanRepository
import java.util.UUID
import net.corda.core.flows.FlowException
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC
import net.corda.core.identity.Party
import net.corda.core.utilities.ProgressTracker

@InitiatingFlow
@StartableByRPC
class SyncBasisToken(
    private val uuid: UUID,
    private val party: Party
) : FlowLogic<Unit>() {
    override val progressTracker = ProgressTracker()

    @Suspendable
    override fun call() {
        val manawanRepository: ManawanRepository = serviceHub.cordaService(ManawanRepository::class.java)
        manawanRepository.findStateAndRefByIdBasisToken(uuid)?.let {
            subFlow(ShareStateAndSyncAccounts(it, party))
        } ?: throw FlowException("State with Id $uuid not fount")
    }
}