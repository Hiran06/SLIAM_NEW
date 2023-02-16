package com.r3.ncr.cordapp.flows.ncrtoken

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.localDate
import com.r3.ncr.cordapp.util.Parties
import com.r3.ncr.cordapp.flows.BaseInitiator
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.services.manawantoken.ManawanTokenFinderService
import com.r3.ncr.cordapp.states.NcrToken
import java.util.UUID
import net.corda.core.contracts.StateAndRef
import net.corda.core.contracts.TimeWindow
import net.corda.core.flows.FinalityFlow
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.FlowSession
import net.corda.core.flows.InitiatedBy
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.ReceiveFinalityFlow
import net.corda.core.flows.StartableByRPC
import net.corda.core.node.services.Vault
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.transactions.TransactionBuilder

@InitiatingFlow
@StartableByRPC
class BurnManawanToken(
    val manawanTokenId: UUID
) : BaseInitiator<UUID>() {

    @Suspendable
    override fun call(): FlowResult<UUID> {
        log("calling BurnManawanToken flow with manawanTokenId $manawanTokenId")

        //val notary = serviceHub.networkMapCache.notaryIdentities[0]
        val finderService: ManawanTokenFinderService = serviceHub.cordaService(ManawanTokenFinderService::class.java)
        log("Looking up for Manawan account")
        val (manawanAccount, _) = try {
            lookupManawanAccountAndParty()
        } catch (e: Exception) {
            e.printStackTrace()
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, Parties.ncr.partyName)
        }

        // Find the ManawanToken input state with the correct id
        lateinit var currentTokenState: StateAndRef<NcrToken>
        try {
            currentTokenState = finderService.findStateAndRefById(manawanTokenId)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.UNKNOWN_manawan_TOKEN, e, manawanTokenId.toString())
        }

        val (investorAccountInfo, investorParty) = try {
            lookupAccountAndParty(Parties.CUSTOMER, currentTokenState.state.data.investorName)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, currentTokenState.state.data.investorName)
        }

        val session = mutableListOf<FlowSession>()
        session.add(initiateFlow(investorParty))
        lateinit var builder: TransactionBuilder
        try{

        } catch (e: Exception) {
            return FlowResult.Error(
                StatusCode.CONTRACT_VERIFICATION_FAILURE,
                e,
                "ManawanTokenContract",
                "BurnManawanToken"
            )
        }
        return FlowResult.Success(manawanTokenId)
    }
}

@InitiatedBy(BurnManawanToken::class)
class BurnManawanTokenResponder(val counterpartySession: FlowSession) : FlowLogic<Unit>() {
    @Suspendable
    override fun call(): Unit {
        logger.info("Running Flow: BurnManawanTokenResponder on " + ourIdentity)
        subFlow(ReceiveFinalityFlow(counterpartySession))
    }
}
