package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.contracts.AssetProposalContract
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
import java.time.LocalDateTime
import java.util.UUID

/**
 * Flow to accept the proposals requested for issuance, update or retirement from counterparty
 * and update the status of an Asset to "Updated/Initialized/Retired" if no more Pending Task/Proposal exist
 * */
object AcceptAssetProposalFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(val proposalId: String) : FlowLogic<FlowResult<AssetProposalResponse>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<AssetProposalResponse> {
            logger.info("initiated Flow: AcceptAssetProposalFlow $ourIdentity")
            val ledgerRepository = serviceHub.cordaService(LedgerRepository::class.java)

            // Retrieving the input from the vault.
            val inputProposalStateAndRef: StateAndRef<AssetProposalState> =
                ledgerRepository.findStateAndRefByAssetProposalId(UUID.fromString(proposalId))
                    ?: return FlowResult.Error(statusCode = StatusCode.NO_SUCH_PROPOSAL, args = *arrayOf(proposalId))
            val inputProposalState = inputProposalStateAndRef.state.data

            if (ourIdentity != inputProposalState.proposee) {
                throw FlowException("Only the proposee/CounterParty ${inputProposalState.proposee} can accept this proposal.")
            }

            val inputAssetStateAndRef: StateAndRef<AssetState> =
                ledgerRepository.findStateAndRefByAssetId(inputProposalState.assetId)
                    ?: return FlowResult.Error(
                        statusCode = StatusCode.NO_SUCH_ASSET,
                        args = *arrayOf(inputProposalState.assetId.toString())
                    )
            val inputAssetState = inputAssetStateAndRef.state.data

            // Creating the output
            val outputProposalState = inputProposalState.copy(
                status = AssetProposalStatus.Accepted,
                assetStateRef = inputAssetStateAndRef.ref
            )

            // Creating the command.
            val requiredSigners = listOf(inputProposalState.proposer.owningKey, inputProposalState.proposee.owningKey)

            val isPendingAssetProposalExist =
                ledgerRepository.isPendingAssetProposalExist(inputProposalState.assetId, inputProposalState.customerId!!, UUID.fromString(proposalId))
            logger.info("Asset ID: ${inputProposalState.assetId}. IsOpenProposal: $isPendingAssetProposalExist")

            if (isPendingAssetProposalExist && inputProposalState.action == AssetProposalAction.RETIRE) {
                return FlowResult.Error(
                    StatusCode.OPEN_PROPOSAL_EXIST,
                    null,
                    null,
                    "Can not Retire. Open Proposal Exist with Asset ID: ${inputProposalState.assetId}"
                )
            }

            // Building the transaction.
            lateinit var command: CommandData

            //ledgerRepository.isPendingAssetProposalExist()
            lateinit var outputAssetState: AssetState

            when (inputProposalState.action) {
                AssetProposalAction.ISSUE -> {
                    outputAssetState = inputAssetState.copy(
                        status = if (isPendingAssetProposalExist) AssetStatus.PendingApproval else AssetStatus.Initialized,
                        updatedAt = serviceHub.localDateTime(),
                        actionOwner = inputProposalState.actionOwner
                    )

                    command = AssetContract.Commands.Initialized()
                }

                AssetProposalAction.UPDATE -> {
                    outputAssetState = prepareUpdatedOutputAssetState(
                        serviceHub.localDateTime(), isPendingAssetProposalExist,
                        inputAssetState, inputProposalState, outputProposalState
                    )
                    command = AssetContract.Commands.Update()
                }

                AssetProposalAction.RETIRE -> {
                    outputAssetState = inputAssetState.copy(
                        status = AssetStatus.Updated,
                        retired = true,
                        updatedAt = serviceHub.localDateTime(),
                        actionOwner = inputProposalState.actionOwner
                    )

                    command = AssetContract.Commands.Update()
                }
            }

            val notary = inputProposalStateAndRef.state.notary
            val txBuilder = TransactionBuilder(notary)
            txBuilder.addInputState(inputProposalStateAndRef)
            txBuilder.addInputState(inputAssetStateAndRef)

            txBuilder.addOutputState(outputProposalState, AssetContract.ID)
            txBuilder.addOutputState(outputAssetState, AssetContract.ID)
            txBuilder.addCommand(AssetProposalContract.Commands.Accept(), requiredSigners)
            txBuilder.addCommand(command, requiredSigners)

            // Signing the transaction ourselves.
            val partStx = serviceHub.signInitialTransaction(txBuilder)

            // Gathering the counter-party's signature.
            val counterparty = inputProposalState.proposer
            val counterpartySession = initiateFlow(counterparty)
            val fullyStx = subFlow(CollectSignaturesFlow(partStx, listOf(counterpartySession)))

            // Finalising the transaction.
            subFlow(FinalityFlow(fullyStx, listOf(counterpartySession)))

            return FlowResult.Success(AssetProposalResponse(inputProposalState.action, outputAssetState))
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
                        throw FlowException("Only the proposee/CounterParty can accept a proposal." + proposee.name.organisation)
                    }
                }
            }

            val txId = subFlow(signTransactionFlow).id

            return subFlow(ReceiveFinalityFlow(counterpartySession, txId))
        }
    }

    private fun prepareUpdatedOutputAssetState(
        updatedAt: LocalDateTime,
        isPendingAssetProposalExist: Boolean, inputAssetState: AssetState,
        inputProposalState: AssetProposalState, outputProposalState: AssetProposalState
    ): AssetState {
        val locationUpdated =
            inputAssetState.siteId != inputProposalState.siteId || inputAssetState.atDestination != inputProposalState.atDestination
        val contractUpdated = !(inputAssetState.contracts equalsIgnoreOrder outputProposalState.contracts)
        val serviceUpdated = !(inputAssetState.services equalsIgnoreOrder outputProposalState.services)
        val ownerUpdated = inputProposalState.customerId != inputAssetState.customerId

        return inputAssetState.copy(
            status = if (isPendingAssetProposalExist) AssetStatus.PendingApproval else AssetStatus.Updated,
            serviceProviderId = inputProposalState.serviceProviderId,
            softwareKeyId = inputProposalState.softwareKeyId,
            customerId = if (ownerUpdated) inputProposalState.customerId else inputAssetState.customerId,
            siteId = if (locationUpdated) inputProposalState.siteId else inputAssetState.siteId,
            atDestination = inputProposalState.atDestination,
            retired = inputProposalState.retired,
            updatedAt = updatedAt,
            services = if (serviceUpdated) inputProposalState.services else inputAssetState.services,
            //contracts = if (contractUpdated) inputProposalState.contracts else inputAssetState.contracts,
            actionOwner = inputProposalState.actionOwner,
            locationUpdated = locationUpdated,
            contractUpdated = contractUpdated,
            serviceUpdated = serviceUpdated,
            ownerUpdated = ownerUpdated
        )

    }

}