package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.contracts.AssetProposalContract
import com.r3.ncr.cordapp.flows.localDate
import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.Command
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.flows.*
import net.corda.core.identity.AbstractParty
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker

object ProposalFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(val updateAssetData: UpdateAssetData) : FlowLogic<Unit>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): Unit {
            val inputAssetCriteria = QueryCriteria.LinearStateQueryCriteria(linearId = listOf(UniqueIdentifier.fromString(updateAssetData.id)))
            val inputAssetStateAndRef = serviceHub.vaultService.queryBy<AssetState>(inputAssetCriteria).states.single()

            //Flow Constraints
            if(inputAssetStateAndRef != null){
                //TODO:: exist the flow as no such Asset Exist
            }

            //TODO:: Find existing Pending Proposal by same proposer for same Asset and same carried forward with new update
            /*val inputExistProposalCriteria = QueryCriteria.LinearStateQueryCriteria(externalId = listOf(updateAssetData.id))
            val inputStateAndRef = serviceHub.vaultService.queryBy<AssetUpdateProposalState>(inputExistProposalCriteria).states.single()
            val input = inputStateAndRef.state.data*/

            val owner: AbstractParty = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: AbstractParty = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            var proposer = ourIdentity
            var proposee : AbstractParty? = if(Parties.CLIENT.name == ourIdentity.name.organisation){
                    owner
                }else{
                    client
                }

            // Creating the output.
            val output = AssetProposalState(
                assetStatus = AssetProposalStatus.PROPOSED,
                id = updateAssetData.id,
                serviceProviderId = updateAssetData.serviceProviderId,
                softwareKeyId = updateAssetData.softwareKeyId,
                clientId = updateAssetData.clientId,
                locationId = updateAssetData.locationId,
                geoTag = updateAssetData.geoTag,
                isLocationUpdate = updateAssetData.isLocationUpdate,
                isGeoCoordinateUpdate = updateAssetData.isGeoCoordinateUpdate,
                atDestination = updateAssetData.atDestination,
                isRetired = updateAssetData.isRetired,
                lastService = updateAssetData.lastService,
                lastUpdate = serviceHub.localDate(),
                services = updateAssetData.services,
                contracts = updateAssetData.contracts,
                owner = owner,
                client = client,
                proposer = proposer,
                proposee = proposee!!
            )

            // Creating the command.
            //TODO:: Add multiple Commands based on
            val commandType = AssetProposalContract.Commands.ProposeUpdate()

            val command = Command(commandType, listOf(proposer.owningKey, proposee.owningKey))

            // Building the transaction.

            // Obtain a reference from a notary we wish to use.
            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            val txBuilder = TransactionBuilder(notary)
            txBuilder.addOutputState(output, AssetContract.ID)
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
