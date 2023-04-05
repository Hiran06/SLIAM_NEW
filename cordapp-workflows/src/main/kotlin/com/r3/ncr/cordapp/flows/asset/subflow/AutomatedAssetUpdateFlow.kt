package com.r3.ncr.cordapp.flows.asset.subflow

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.equalsIgnoreOrder
import com.r3.ncr.cordapp.flows.localDateTime
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.Command
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.util.*

object AutomatedAssetUpdateFlow {
    @InitiatingFlow
    class Initiator(val assetId: String, val assetData: AssetData) : FlowLogic<FlowResult<AssetIdentifier>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<AssetIdentifier> {
            val repository = serviceHub.cordaService(LedgerRepository::class.java)

            val inputAssetStateAndRef = repository.findStateAndRefByAssetId(UUID.fromString(assetId))
                ?: return FlowResult.Error(StatusCode.NO_SUCH_ASSET, null, assetId)
            val inputAssetState = inputAssetStateAndRef.state.data

            val owner: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            val proposer = ourIdentity
            val proposee : Party = if(Parties.CLIENT.name == ourIdentity.name.organisation){ owner } else { client }

            //TODO:: Check for available Proposal and accordingly update the status to Updated or Pending Approval
            // Creating the output.
            val locationUpdated = inputAssetState.siteId != assetData.siteId || inputAssetState.atDestination != assetData.atDestination
            val contractUpdated = !(inputAssetState.contracts equalsIgnoreOrder assetData.contracts)
            val serviceUpdated  = !(inputAssetState.services equalsIgnoreOrder assetData.services)
            val ownerUpdated = assetData.customerId != inputAssetState.customerId

            val outputAssetState = inputAssetState.copy(status = AssetStatus.Updated,
                serviceProviderId = assetData.serviceProviderId,
                softwareKeyId = assetData.softwareKeyId,
                customerId = if(ownerUpdated) assetData.customerId else inputAssetState.customerId,
                siteId = if(locationUpdated) assetData.siteId else assetData.siteId,
                atDestination = if(locationUpdated && assetData.atDestination != null) assetData.atDestination!! else false,
                retired = if(assetData.retired != null) assetData.retired!! else false,
                updatedAt = serviceHub.localDateTime(),
                services = if(serviceUpdated) assetData.services else assetData.services,
                contracts = if(contractUpdated) assetData.contracts else assetData.contracts,
                actionOwner = ourIdentity.name.organisation,
                locationUpdated = locationUpdated,
                contractUpdated = contractUpdated,
                serviceUpdated  = serviceUpdated,
                ownerUpdated = ownerUpdated
            )

            // Obtain a reference from a notary we wish to use.
            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            val txBuilder = TransactionBuilder(notary)
            txBuilder.addOutputState(outputAssetState, AssetContract.ID)
            txBuilder.addCommand(Command(AssetContract.Commands.AutoAccept(), listOf(owner.owningKey, client.owningKey)))

            // Signing the transaction ourselves.
            val partStx = serviceHub.signInitialTransaction(txBuilder)

            // Gathering the counter-party's signature.
            val counterpartySession = initiateFlow(owner)
            val fullyStx = subFlow(CollectSignaturesFlow(partStx, listOf(counterpartySession)))

            // Finalising the transaction.
            val finalisedTx = subFlow(FinalityFlow(fullyStx, listOf(counterpartySession)))
            val ledgerId = finalisedTx.tx.outputsOfType<AssetState>().single().linearId.id
            return FlowResult.Success(AssetIdentifier(outputAssetState.assetId, ledgerId, outputAssetState.status))
        }
    }

    @InitiatedBy(Initiator::class)
    class Responder(val counterpartySession: FlowSession) : FlowLogic<Unit>() {
        @Suspendable
        override fun call() {
            val signTransactionFlow = object : SignTransactionFlow(counterpartySession) {
                override fun checkTransaction(stx: SignedTransaction) {
                    val ledgerTx = stx.toLedgerTransaction(serviceHub, false)
                    val proposee = ledgerTx.inputsOfType<AssetProposalState>().single().proposee
                    if (proposee != counterpartySession.counterparty) {
                        throw FlowException("Only the proposee can modify a proposal.")
                    }
                }
            }

            val txId = subFlow(signTransactionFlow).id

            subFlow(ReceiveFinalityFlow(counterpartySession, txId))
        }
    }
}
