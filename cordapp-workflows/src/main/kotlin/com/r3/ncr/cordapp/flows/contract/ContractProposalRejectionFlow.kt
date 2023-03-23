package com.r3.ncr.cordapp.flows.contract

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.ContractContract
import com.r3.ncr.cordapp.contracts.ContractProposalContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.states.asset.AssetProposalState
import com.r3.ncr.cordapp.states.contract.ContractProposalState
import com.r3.ncr.cordapp.states.contract.ContractProposalStatus
import net.corda.core.contracts.Command
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.flows.*
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.util.UUID

object ContractProposalRejectionFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(val proposalId: String, val rejectionReason: String?) : FlowLogic<FlowResult<UUID>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<UUID> {
            val inputCriteria = QueryCriteria.LinearStateQueryCriteria(linearId = listOf(UniqueIdentifier.fromString(proposalId)))
            val inputContractProposalStateAndRef = serviceHub.vaultService.queryBy<ContractProposalState>(inputCriteria).states.single()
            val input = inputContractProposalStateAndRef.state.data

            // Creating the output.
            val output = input.copy(
                contractStateRef = inputContractProposalStateAndRef.ref,
                status = ContractProposalStatus.Rejected,
                rejectionReason = rejectionReason
            )

            // Creating the command.
            val requiredSigners = listOf(input.proposer.owningKey, input.proposee.owningKey)
            val command = Command(ContractProposalContract.Commands.Reject(), requiredSigners)

            // Building the transaction.
            val notary = inputContractProposalStateAndRef.state.notary
            val txBuilder = TransactionBuilder(notary)
            txBuilder.addInputState(inputContractProposalStateAndRef)
            txBuilder.addOutputState(output, ContractContract.ID)
            txBuilder.addCommand(command)

            // Signing the transaction ourselves.
            val partStx = serviceHub.signInitialTransaction(txBuilder)

            // Gathering the counterparty's signature.
            val counterparty = if (ourIdentity == input.proposer) input.proposee else input.proposer
            val counterpartySession = initiateFlow(counterparty)
            val fullyStx = subFlow(CollectSignaturesFlow(partStx, listOf(counterpartySession)))

            // Finalising the transaction.
            val finalisedTx = subFlow(FinalityFlow(fullyStx, listOf(counterpartySession)))
            return FlowResult.Success(finalisedTx.tx.outputsOfType<ContractProposalState>().single().linearId.id)
        }
    }

    @InitiatedBy(Initiator::class)
    class Responder(val counterpartySession: FlowSession) : FlowLogic<SignedTransaction>() {
        @Suspendable
        override fun call(): SignedTransaction{
            val signTransactionFlow = object : SignTransactionFlow(counterpartySession) {
                override fun checkTransaction(stx: SignedTransaction) {
                    val ledgerTx = stx.toLedgerTransaction(serviceHub, false)
                    val proposee = ledgerTx.inputsOfType<ContractProposalState>().single().proposee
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