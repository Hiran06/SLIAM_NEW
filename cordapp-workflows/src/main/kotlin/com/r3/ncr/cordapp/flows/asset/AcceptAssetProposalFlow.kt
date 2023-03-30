package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.contracts.AssetProposalContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.equalsIgnoreOrder
import com.r3.ncr.cordapp.flows.localDateTime
import com.r3.ncr.cordapp.services.NcrRepository
import com.r3.ncr.cordapp.states.asset.*
import net.corda.core.contracts.CommandData
import net.corda.core.contracts.StateAndRef
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.flows.*
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker

object AcceptAssetProposalFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(val proposalId: String) : FlowLogic<FlowResult<AssetState>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<AssetState> {
            val ncrRepository = serviceHub.cordaService(NcrRepository::class.java)

            // Retrieving the input from the vault.
            val inputProposalStateCriteria = QueryCriteria.LinearStateQueryCriteria(linearId = listOf(UniqueIdentifier.fromString(proposalId)))
            val inputProposalStateAndRef = serviceHub.vaultService.queryBy<AssetProposalState>(inputProposalStateCriteria).states.single()
            val inputProposalState = inputProposalStateAndRef.state.data

            val inputAssetStateAndRef: StateAndRef<AssetState> = ncrRepository.findStateAndRefByAssetId(inputProposalState.assetId)
                ?: return FlowResult.Error(StatusCode.NO_SUCH_ASSET, null, inputProposalState.assetId.toString())
            val inputAssetState = inputAssetStateAndRef.state.data

            // Creating the output.
            val outputProposalState = inputProposalState.copy(status = AssetProposalStatus.Accepted, assetStateRef = inputAssetStateAndRef?.ref)

            //TODO:: Compare the latest AssetState and update the flag accordingly
            val serviceMismatched = false

            // Creating the command.
            val requiredSigners = listOf(inputProposalState.proposer.owningKey, inputProposalState.proposee.owningKey)

            // Building the transaction.
            lateinit var command: CommandData
            lateinit var outputAssetState: AssetState

            when (inputProposalState.action) {
                AssetProposalAction.ISSUE -> {
                    outputAssetState = inputAssetState.copy(
                        status = AssetStatus.Initialized,
                        updatedAt = serviceHub.localDateTime(),
                        actionOwner = inputProposalState.actionOwner,
                        serviceMismatched = serviceMismatched
                    )

                    command = AssetContract.Commands.Issue()
                }

                AssetProposalAction.UPDATE -> {
                    val locationUpdated = inputAssetState.siteId != inputProposalState.siteId || inputAssetState.atDestination != inputProposalState.atDestination
                    val contractUpdated = (inputAssetState.contracts?: emptyList()) equalsIgnoreOrder (outputProposalState.contracts?: emptyList())
                    val serviceUpdated  = (inputAssetState.services?: emptyList()) equalsIgnoreOrder (outputProposalState.services?: emptyList())
                    val ownerUpdated = inputProposalState.customerId != inputAssetState.customerId

                    outputAssetState = inputAssetState.copy(
                        status = AssetStatus.Updated,
                        serviceProviderId = inputProposalState.serviceProviderId,
                        softwareKeyId = inputProposalState.softwareKeyId,
                        customerId = if(ownerUpdated) inputProposalState.customerId else inputAssetState.customerId,
                        siteId = if(locationUpdated) inputProposalState.siteId else inputAssetState.siteId,
                        atDestination = if(locationUpdated && inputProposalState.atDestination != null) inputProposalState.atDestination!! else inputAssetState.atDestination,
                        retired = if(inputProposalState.retired != null) inputProposalState.retired!! else inputAssetState.retired,
                        updatedAt = serviceHub.localDateTime(),
                        services = if(serviceUpdated) inputProposalState.services else inputAssetState.services,
                        contracts = if(contractUpdated) inputProposalState.contracts else inputAssetState.contracts,
                        actionOwner = inputProposalState.actionOwner,
                        locationUpdated = locationUpdated,
                        contractUpdated = contractUpdated,
                        serviceUpdated  = serviceUpdated,
                        ownerUpdated = ownerUpdated,
                        serviceMismatched = serviceMismatched
                    )

                    command = AssetContract.Commands.Update()
                }

                AssetProposalAction.RETIRE -> {
                    outputAssetState = inputAssetState.copy(
                        status = AssetStatus.Retired,
                        updatedAt = serviceHub.localDateTime(),
                        actionOwner = inputProposalState.actionOwner,
                        serviceMismatched = serviceMismatched
                    )

                    command = AssetContract.Commands.Retire()
                }
            }

            val notary = inputProposalStateAndRef.state.notary
            val txBuilder = TransactionBuilder(notary)
            txBuilder.addInputState(inputProposalStateAndRef)
            txBuilder.addInputState(inputAssetStateAndRef)

            txBuilder.addOutputState(outputProposalState, AssetProposalContract.ID)
            txBuilder.addOutputState(outputAssetState, AssetContract.ID)
            txBuilder.addCommand(AssetProposalContract.Commands.Accept(), requiredSigners)
            txBuilder.addCommand(command, requiredSigners)

            // Signing the transaction ourselves.
            val partStx = serviceHub.signInitialTransaction(txBuilder)

            // Gathering the counter-party's signature.
            //val counterparty = if (ourIdentity == inputProposalState.proposer) inputProposalState.proposee else inputProposalState.proposer
            val counterparty = inputProposalState.proposee
            val counterpartySession = initiateFlow(counterparty)
            val fullyStx = subFlow(CollectSignaturesFlow(partStx, listOf(counterpartySession)))

            // Finalising the transaction.
            subFlow(FinalityFlow(fullyStx, listOf(counterpartySession)))

            return FlowResult.Success(outputAssetState)
        }
    }

    @InitiatedBy(Initiator::class)
    class Responder(val counterpartySession: FlowSession) : FlowLogic<SignedTransaction>() {
        @Suspendable
        override fun call(): SignedTransaction {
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

            return subFlow(ReceiveFinalityFlow(counterpartySession, txId))
        }
    }
}