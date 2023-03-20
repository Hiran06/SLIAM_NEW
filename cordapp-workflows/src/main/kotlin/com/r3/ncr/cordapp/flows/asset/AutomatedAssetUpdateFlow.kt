package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.contracts.AssetProposalContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.equalsIgnoreOrder
import com.r3.ncr.cordapp.flows.localDateTime
import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.Command
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.util.*

object AutomatedAssetUpdateFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(val assetId: String, val assetData: AssetData) : FlowLogic<FlowResult<UUID>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<UUID> {

            val inputAssetCriteria = QueryCriteria.LinearStateQueryCriteria(linearId = listOf(UniqueIdentifier.fromString(assetId)))
            val inputAssetStateAndRef = serviceHub.vaultService.queryBy<AssetState>(inputAssetCriteria).states.single()
            val inputAssetState = inputAssetStateAndRef.state.data

            //Flow Constraints
            if(inputAssetStateAndRef != null){
                //TODO:: Flow Constraints: exist the flow if no such On-ledger Asset Exist

            }

            val owner: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            val proposer = ourIdentity
            val proposee : Party = if(Parties.CLIENT.name == ourIdentity.name.organisation){ owner } else { client }

            // Creating the output.
            val outputProposalState = AssetProposalState(
                assetStateRef = inputAssetStateAndRef.ref,
                status = AssetProposalStatus.AutoAccepted,
                assetId = UUID.fromString(assetId),
                serviceProviderId = assetData.serviceProviderId,
                softwareKeyId = assetData.softwareKeyId,
                customerId = assetData.customerId,
                siteId = assetData.siteId,
                atDestination = assetData.atDestination,
                retired = assetData.retired,
                services = assetData.services,
                contracts = assetData.contracts,
                owner = owner,
                client = client,
                proposer = proposer,
                proposee = proposee,
                actionOwner = ourIdentity.name.organisation,
                createdAt = serviceHub.localDateTime(),
                updatedAt = serviceHub.localDateTime()
            )

            val locationUpdated = inputAssetState.siteId != outputProposalState.siteId || inputAssetState.atDestination != outputProposalState.atDestination
            val contractUpdated = (inputAssetState.contracts?: emptyList()) equalsIgnoreOrder (outputProposalState.contracts?: emptyList())
            val serviceUpdated  = (inputAssetState.services?: emptyList()) equalsIgnoreOrder (outputProposalState.services?: emptyList())
            val ownerUpdated = outputProposalState.customerId != inputAssetState.customerId
            val serviceMismatched = false

            val outputAssetState = inputAssetState.copy(status = AssetStatus.Updated,
                serviceProviderId = outputProposalState.serviceProviderId,
                softwareKeyId = outputProposalState.softwareKeyId,
                customerId = if(ownerUpdated) outputProposalState.customerId else outputProposalState.customerId,
                siteId = if(locationUpdated) outputProposalState.siteId else outputProposalState.siteId,
                atDestination = if(locationUpdated && outputProposalState.atDestination != null) outputProposalState.atDestination!! else false,
                retired = if(outputProposalState.retired != null) outputProposalState.retired!! else false,
                updatedAt = serviceHub.localDateTime(),
                services = if(serviceUpdated) outputProposalState.services else outputProposalState.services,
                contracts = if(contractUpdated) outputProposalState.contracts else outputProposalState.contracts,
                actionOwner = ourIdentity.name.organisation,
                locationUpdated = locationUpdated,
                contractUpdated = contractUpdated,
                serviceUpdated  = serviceUpdated,
                ownerUpdated = ownerUpdated,
                serviceMismatched = serviceMismatched
            )

            // Creating the command.
            //TODO:: Add multiple Commands based on
            // Building the transaction.

            // Obtain a reference from a notary we wish to use.
            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            val txBuilder = TransactionBuilder(notary)
            txBuilder.addOutputState(outputProposalState, AssetProposalContract.ID)
            txBuilder.addOutputState(outputAssetState, AssetContract.ID)

            txBuilder.addCommand(Command(AssetProposalContract.Commands.AutoAccept(), listOf(proposer.owningKey, proposee.owningKey)))
            txBuilder.addCommand(Command(AssetContract.Commands.AutoUpdate(), listOf(owner.owningKey, client.owningKey)))

            // Signing the transaction ourselves.
            val partStx = serviceHub.signInitialTransaction(txBuilder)

            // Gathering the counterparty's signature.
            val counterpartySession = initiateFlow(owner)
            val fullyStx = subFlow(CollectSignaturesFlow(partStx, listOf(counterpartySession)))

            // Finalising the transaction.
            val finalisedTx = subFlow(FinalityFlow(fullyStx, listOf(counterpartySession)))
            return FlowResult.Success(finalisedTx.tx.outputsOfType<AssetState>().single().linearId.id)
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
