package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.contracts.AssetProposalContract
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

object AssetUpdateReproposalFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(val proposalId: UniqueIdentifier, val updateAssetData: UpdateAssetData) : FlowLogic<Unit>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): Unit {
            val inputProposalStateCriteria = QueryCriteria.LinearStateQueryCriteria(linearId = listOf(proposalId))
            val inputProposalStateAndRef = serviceHub.vaultService.queryBy<AssetProposalState>(inputProposalStateCriteria).states.single()
            val inputProposalState = inputProposalStateAndRef.state.data

            val inputAssetCriteria = QueryCriteria.LinearStateQueryCriteria(linearId = listOf(UniqueIdentifier.fromString(updateAssetData.assetId)))
            val inputAssetStateAndRef = serviceHub.vaultService.queryBy<AssetState>(inputAssetCriteria).states.single()

            //Flow Constraints
            if(inputAssetStateAndRef != null){
                //TODO:: Flow Constraints: exist the flow if no such On-ledger Asset Exist or No Customer assigned to asset to complete Update proposal lifecycle

            }

            //TODO:: TBD:Find existing Pending Proposal by same proposer for same Asset and same carried forward with new update
            /*
            val inputExistProposalCriteria = QueryCriteria.LinearStateQueryCriteria(externalId = listOf(updateAssetData.id))
            val inputStateAndRef = serviceHub.vaultService.queryBy<AssetUpdateProposalState>(inputExistProposalCriteria).states.single()
            val input = inputStateAndRef.state.data*/

            val owner: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            val proposer = ourIdentity
            val proposee : Party = if(Parties.CLIENT.name == ourIdentity.name.organisation){ owner } else { client }

            // Creating the output.
            val output = AssetProposalState(
                assetStateRef = inputAssetStateAndRef.ref,
                status = AssetProposalStatus.PROPOSED,
                assetId = updateAssetData.assetId,
                serviceProviderId = updateAssetData.serviceProviderId,
                softwareKeyId = updateAssetData.softwareKeyId,
                customerId = updateAssetData.customerId,
                locationId = updateAssetData.locationId,
                atDestination = updateAssetData.atDestination,
                retired = updateAssetData.retired,
                lastUpdate = serviceHub.localDateTime(),
                services = updateAssetData.services,
                contracts = updateAssetData.contracts,
                owner = owner,
                client = client,
                proposer = proposer,
                proposee = proposee
            )

            // Creating the command.
            //TODO:: Add multiple Commands based on
            val commandType = AssetProposalContract.Commands.Repropose()
            val command = Command(commandType, listOf(proposer.owningKey, proposee.owningKey))

            // Building the transaction.

            // Obtain a reference from a notary we wish to use.
            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            val txBuilder = TransactionBuilder(notary)
            txBuilder.addOutputState(output, AssetProposalContract.ID)
            txBuilder.addCommand(command)

            // Signing the transaction ourselves.
            val partStx = serviceHub.signInitialTransaction(txBuilder)

            // Gathering the counterparty's signature.
            val counterpartySession = initiateFlow(owner)
            val fullyStx = subFlow(CollectSignaturesFlow(partStx, listOf(counterpartySession)))

            // Finalising the transaction.
            val finalisedTx = subFlow(FinalityFlow(fullyStx, listOf(counterpartySession)))
            //return finalisedTx.tx.outputsOfType<AssetUpdateProposalState>().single().linearId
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
