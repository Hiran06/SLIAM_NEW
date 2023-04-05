package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.equalsIgnoreOrder
import com.r3.ncr.cordapp.flows.localDateTime
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.asset.*
import net.corda.core.contracts.CommandData
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.*
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.util.UUID

/**
 * Flow to accept the proposals requested for issuance, update or retirement from counterparty
* */
object AcceptAssetProposalFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(val proposalId: String) : FlowLogic<FlowResult<AssetState>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<AssetState> {
            val ledgerRepository = serviceHub.cordaService(LedgerRepository::class.java)

            // Retrieving the input from the vault.
            val inputProposalStateAndRef: StateAndRef<AssetProposalState> = ledgerRepository.findStateAndRefByAssetProposalId(UUID.fromString(proposalId))
                ?: return FlowResult.Error(StatusCode.NO_SUCH_PROPOSAL, null, proposalId)
            val inputProposalState = inputProposalStateAndRef.state.data

            val inputAssetStateAndRef: StateAndRef<AssetState> = ledgerRepository.findStateAndRefByAssetId(inputProposalState.assetId)
                ?: return FlowResult.Error(StatusCode.NO_SUCH_ASSET, null, inputProposalState.assetId.toString())
            val inputAssetState = inputAssetStateAndRef.state.data
            //serviceHub.toStateAndRef<AssetState>(inputAssetStateAndRef.ref)
            // Creating the output.
            val outputProposalState = inputProposalState.copy(status = AssetProposalStatus.Accepted, assetStateRef = inputAssetStateAndRef.ref)

            // Creating the command.
            val requiredSigners = listOf(inputProposalState.proposer.owningKey, inputProposalState.proposee.owningKey)

            // Building the transaction.
            lateinit var command: CommandData

            //TODO:: Check for available Proposal and accordingly update the status to Updated or Pending Approval
            lateinit var outputAssetState: AssetState

            when (inputProposalState.action) {
                AssetProposalAction.ISSUE -> {
                    outputAssetState = inputAssetState.copy(
                        status = AssetStatus.Initialized,
                        updatedAt = serviceHub.localDateTime(),
                        actionOwner = inputProposalState.actionOwner
                    )

                    command = AssetContract.Commands.Initialized()
                }

                AssetProposalAction.UPDATE -> {
                    val locationUpdated = inputAssetState.siteId != inputProposalState.siteId || inputAssetState.atDestination != inputProposalState.atDestination
                    val contractUpdated = !(inputAssetState.contracts equalsIgnoreOrder outputProposalState.contracts)
                    val serviceUpdated  = !(inputAssetState.services equalsIgnoreOrder outputProposalState.services)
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
                        ownerUpdated = ownerUpdated
                    )

                    command = AssetContract.Commands.Update()
                }

                AssetProposalAction.RETIRE -> {
                    outputAssetState = inputAssetState.copy(
                        status = AssetStatus.Retired,
                        updatedAt = serviceHub.localDateTime(),
                        actionOwner = inputProposalState.actionOwner
                    )

                    command = AssetContract.Commands.Retire()
                }
            }

            val notary = inputProposalStateAndRef.state.notary
            val txBuilder = TransactionBuilder(notary)
            txBuilder.addInputState(inputProposalStateAndRef)
            txBuilder.addInputState(inputAssetStateAndRef)

            txBuilder.addOutputState(outputProposalState, AssetContract.ID)
            txBuilder.addOutputState(outputAssetState, AssetContract.ID)
            txBuilder.addCommand(AssetContract.Commands.Accept(), requiredSigners)
            txBuilder.addCommand(command, requiredSigners)

            // Signing the transaction ourselves.
            val partStx = serviceHub.signInitialTransaction(txBuilder)

            // Gathering the counter-party's signature.
            val counterparty = if (ourIdentity == inputProposalState.proposer) inputProposalState.proposee else inputProposalState.proposer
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