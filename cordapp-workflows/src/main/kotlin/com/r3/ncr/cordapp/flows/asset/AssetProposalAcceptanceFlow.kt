package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.contracts.AssetProposalContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.localDateTime
import com.r3.ncr.cordapp.states.ActionOwner
import com.r3.ncr.cordapp.states.asset.*
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.flows.*
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker

object AssetProposalAcceptanceFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(val proposalId: UniqueIdentifier) : FlowLogic<FlowResult<UpdateAssetData>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<UpdateAssetData> {
            // Retrieving the input from the vault.
            val inputProposalStateCriteria = QueryCriteria.LinearStateQueryCriteria(linearId = listOf(proposalId))
            val inputProposalStateAndRef = serviceHub.vaultService.queryBy<AssetProposalState>(inputProposalStateCriteria).states.single()
            val inputProposalState = inputProposalStateAndRef.state.data

            val inputAssetCriteria = QueryCriteria.LinearStateQueryCriteria(linearId = listOf(UniqueIdentifier.fromString(inputProposalState.assetId)))
            val inputAssetStateAndRef = serviceHub.vaultService.queryBy<AssetState>(inputAssetCriteria).states.single()
            val inputAssetState = inputAssetStateAndRef.state.data

            // Creating the output.
            val outputProposalState = inputProposalState.copy(status = AssetProposalStatus.ACCEPTED, assetStateRef = inputAssetStateAndRef.ref)

            //TODO:: Compare the latest AssetState and update the flag accordingly
            val locationUpdated = inputAssetState.locationId != inputProposalState.locationId || inputAssetState.atDestination != inputProposalState.atDestination
            val contractUpdated = false
            val serviceUpdated  = false
            val ownerUpdated = inputProposalState.customerId != inputAssetState.customerId
            val serviceMismatched = false

            val outputAssetState = inputAssetState.copy(status = AssetStatus.UPDATED,
                serviceProviderId = inputProposalState.serviceProviderId,
                softwareKeyId = inputProposalState.softwareKeyId,
                customerId = if(ownerUpdated) inputProposalState.customerId else inputAssetState.customerId,
                locationId = if(locationUpdated) inputProposalState.locationId else inputAssetState.locationId,
                atDestination = if(locationUpdated) inputProposalState.atDestination else inputAssetState.atDestination,
                retired = inputProposalState.retired,
                lastUpdate = serviceHub.localDateTime(),
                services = if(serviceUpdated) inputProposalState.services else inputAssetState.services,
                contracts = if(contractUpdated) inputProposalState.contracts else inputAssetState.contracts,
                actionOwner = ActionOwner.valueOf(ourIdentity.name.organisation),
                locationUpdated = locationUpdated,
                contractUpdated = contractUpdated,
                serviceUpdated  = serviceUpdated,
                ownerUpdated = ownerUpdated,
                serviceMismatched = serviceMismatched
            )

            // Creating the command.
            val requiredSigners = listOf(inputProposalState.proposer.owningKey, inputProposalState.proposee.owningKey)

            // Building the transaction.
            val notary = inputProposalStateAndRef.state.notary
            val txBuilder = TransactionBuilder(notary)
            txBuilder.addInputState(inputProposalStateAndRef)
            txBuilder.addInputState(inputAssetStateAndRef)

            txBuilder.addOutputState(outputProposalState, AssetProposalContract.ID)
            txBuilder.addOutputState(outputAssetState, AssetContract.ID)
            txBuilder.addCommand(AssetProposalContract.Commands.Accept(), requiredSigners)
            txBuilder.addCommand(AssetContract.Commands.Updated(), requiredSigners)

            // Signing the transaction ourselves.
            val partStx = serviceHub.signInitialTransaction(txBuilder)

            // Gathering the counterparty's signature.
            //val counterparty = if (ourIdentity == inputProposalState.proposer) inputProposalState.proposee else inputProposalState.proposer
            val counterparty = inputProposalState.proposee
            val counterpartySession = initiateFlow(counterparty)
            val fullyStx = subFlow(CollectSignaturesFlow(partStx, listOf(counterpartySession)))

            // Finalising the transaction.
            subFlow(FinalityFlow(fullyStx, listOf(counterpartySession)))

            return FlowResult.Success(UpdateAssetData(outputAssetState.linearId.id.toString(),
                outputAssetState.serviceProviderId,
                outputAssetState.softwareKeyId,
                outputAssetState.customerId,
                outputAssetState.locationId,
                outputAssetState.atDestination,
                outputAssetState.retired,
                outputProposalState.services,
                outputProposalState.contracts
            ))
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
                        throw FlowException("Only the proposee can accept a proposal.")
                    }
                }
            }

            val txId = subFlow(signTransactionFlow).id

            subFlow(ReceiveFinalityFlow(counterpartySession, txId))
        }
    }
}