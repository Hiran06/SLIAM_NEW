package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.contracts.AssetProposalContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.asset.*
import net.corda.core.contracts.Command
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.*
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.util.UUID

/**
 * Flow to reject the proposals if any discrepancy identified by counterparty and
 * revert the Asset status to Updated/Initialized Status back if no pending Proposal exist
 * */
object RejectAssetProposalFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(private val proposalId: String, private val rejectionReason: String?, private val evolvedBy: String) :
        FlowLogic<FlowResult<AssetProposalResponse>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<AssetProposalResponse> {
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

            // Creating the output.
            val assetProposalState = inputProposalState.copy(
                assetStateRef = inputAssetStateAndRef.ref,
                status = AssetProposalStatus.Rejected,
                rejectionReason = rejectionReason,
                evolvedBy = evolvedBy
            )


            // Building the transaction.
            val notary = inputProposalStateAndRef.state.notary
            val txBuilder = TransactionBuilder(notary)
            txBuilder.addInputState(inputProposalStateAndRef)
            txBuilder.addOutputState(assetProposalState, AssetContract.ID)

            //If No Open Proposal exist, then update the Status of Asset to either Updated or Initialized
            val isPendingAssetProposalExist =
                ledgerRepository.isPendingAssetProposalExist(inputProposalState.assetId, inputProposalState.customerId!!, UUID.fromString(proposalId))

            //if Issuance Proposal got rejected, then Asset should no more on ledger
            if (inputProposalState.action == AssetProposalAction.ISSUE) {
                txBuilder.addInputState(inputAssetStateAndRef)
            } else if (!isPendingAssetProposalExist) {
                txBuilder.addInputState(inputAssetStateAndRef)
                val outputAssetState = inputAssetStateAndRef.state.data.copy(status = AssetStatus.Updated)
                txBuilder.addOutputState(outputAssetState, AssetContract.ID)
            }

            // Creating the command.
            val requiredSigners = listOf(inputProposalState.proposer.owningKey, inputProposalState.proposee.owningKey)
            txBuilder.addCommand(Command(AssetProposalContract.Commands.Reject(), requiredSigners))

            // Signing the transaction ourselves.
            val partStx = serviceHub.signInitialTransaction(txBuilder)

            // Gathering the counter-party's signature.
            val counterparty = inputProposalState.proposer
            val counterpartySession = initiateFlow(counterparty)
            val fullyStx = subFlow(CollectSignaturesFlow(partStx, listOf(counterpartySession)))

            // Finalising the transaction.
            val finalisedTx = subFlow(FinalityFlow(fullyStx, listOf(counterpartySession)))
            finalisedTx.tx.outputsOfType<AssetProposalState>().single().linearId.id
            return FlowResult.Success(
                AssetProposalResponse(
                    inputProposalState.action,
                    finalisedTx.tx.outputsOfType<AssetState>().single()
                )
            )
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
}