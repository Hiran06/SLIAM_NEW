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

object AssetUpdateProposalFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(val assetUpdateData: AssetUpdateData) : FlowLogic<Unit>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): Unit {
            val inputAssetCriteria = QueryCriteria.LinearStateQueryCriteria(linearId = listOf(UniqueIdentifier(null, assetUpdateData.assetId)))
            val inputAssetStateAndRef = serviceHub.vaultService.queryBy<AssetState>(inputAssetCriteria).states.single()

            //Flow Constraints
            if(inputAssetStateAndRef != null){
                //TODO:: Flow Constraints: exist the flow if no such On-ledger Asset Exist or No Customer assigned to asset to complete Update proposal lifecycle

            }

            //TODO:: Find existing Pending Proposal by same proposer for same Asset and same carried forward with new update
            /*
            val inputExistProposalCriteria = QueryCriteria.LinearStateQueryCriteria(externalId = listOf(updateAssetData.id))
            val inputStateAndRef = serviceHub.vaultService.queryBy<AssetUpdateProposalState>(inputExistProposalCriteria).states.single()
            val input = inputStateAndRef.state.data*/

            val owner: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            val proposer = ourIdentity
            val proposee : Party = if(Parties.CLIENT.name == ourIdentity.name.organisation){owner}else{client}

            // Creating the output.
            val output = AssetProposalState(
                assetStateRef = inputAssetStateAndRef.ref,
                status = AssetProposalStatus.Proposed,
                assetId = assetUpdateData.assetId,
                serviceProviderId = assetUpdateData.serviceProviderId,
                softwareKeyId = assetUpdateData.softwareKeyId,
                customerId = assetUpdateData.customerId,
                siteId = assetUpdateData.siteId,
                atDestination = assetUpdateData.atDestination,
                retired = assetUpdateData.retired,
                services = assetUpdateData.services,
                contracts = assetUpdateData.contracts,
                owner = owner,
                client = client,
                proposer = proposer,
                proposee = proposee,
                actionOwner = ourIdentity.name.organisation,
                createdAt = serviceHub.localDateTime(),
                updatedAt = serviceHub.localDateTime()
            )

            // Obtain a reference from a notary we wish to use.
            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            // Building the transaction.
            val txBuilder = TransactionBuilder(notary)
            txBuilder.addOutputState(output, AssetContract.ID)
            txBuilder.addCommand(Command(AssetProposalContract.Commands.ProposeUpdate(), listOf(proposer.owningKey, proposee.owningKey)))

            // Signing the transaction ourselves.
            val partStx = serviceHub.signInitialTransaction(txBuilder)

            // Gathering the counterparty's signature.
            val counterpartySession = initiateFlow(owner)
            val fullyStx = subFlow(CollectSignaturesFlow(partStx, listOf(counterpartySession)))

            // Finalising the transaction.
            val finalisedTx = subFlow(FinalityFlow(fullyStx, listOf(counterpartySession)))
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
