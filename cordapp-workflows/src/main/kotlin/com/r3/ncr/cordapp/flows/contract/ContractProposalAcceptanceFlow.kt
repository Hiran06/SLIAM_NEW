package com.r3.ncr.cordapp.flows.contract

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.ContractContract
import com.r3.ncr.cordapp.contracts.ContractProposalContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.localDateTime
import com.r3.ncr.cordapp.states.ActionOwner
import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.states.contract.*
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.flows.*
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker

object ContractProposalAcceptanceFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(val proposalId: UniqueIdentifier) : FlowLogic<FlowResult<UpdateContractData>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<UpdateContractData> {
            // Retrieving the input from the vault.
            val inputProposalStateCriteria = QueryCriteria.LinearStateQueryCriteria(linearId = listOf(proposalId))
            val inputProposalStateAndRef = serviceHub.vaultService.queryBy<ContractProposalState>(inputProposalStateCriteria).states.single()
            val inputProposalState = inputProposalStateAndRef.state.data

            val inputContractCriteria = QueryCriteria.LinearStateQueryCriteria(linearId = listOf(UniqueIdentifier.fromString(inputProposalState.contractId)))
            val inputContractStateAndRef = serviceHub.vaultService.queryBy<ContractState>(inputContractCriteria).states.single()
            val inputContractState = inputContractStateAndRef.state.data

            // Creating the output.
            val outputProposalState = inputProposalState.copy(status = ContractProposalStatus.ACCEPTED, contractStateRef = inputContractStateAndRef.ref)

            //TODO:: Compare the latest ContractState and update the flag accordingly
            val assetUpdated = false
            val serviceUpdated  = false

            val outputContractState = inputContractState.copy(status = ContractStatus.UPDATED,
                assets = if(assetUpdated) outputProposalState.assets else outputProposalState.assets,
                services = if(serviceUpdated) outputProposalState.services else outputProposalState.services,
                actionOwner = ActionOwner.valueOf(ourIdentity.name.organisation),
                lastUpdate = serviceHub.localDateTime(),
                serviceUpdated  = serviceUpdated,
                assetUpdated = assetUpdated
            )

            // Creating the command.
            val requiredSigners = listOf(inputProposalState.proposer.owningKey, inputProposalState.proposee.owningKey)

            // Building the transaction.
            val notary = inputProposalStateAndRef.state.notary
            val txBuilder = TransactionBuilder(notary)
            txBuilder.addInputState(inputProposalStateAndRef)
            txBuilder.addInputState(inputContractStateAndRef)

            txBuilder.addOutputState(outputProposalState, ContractProposalContract.ID)
            txBuilder.addOutputState(outputContractState, ContractContract.ID)
            txBuilder.addCommand(ContractProposalContract.Commands.Accept(), requiredSigners)

            // Signing the transaction ourselves.
            val partStx = serviceHub.signInitialTransaction(txBuilder)

            // Gathering the counterparty's signature.
            //val counterparty = if (ourIdentity == inputProposalState.proposer) inputProposalState.proposee else inputProposalState.proposer
            val counterparty = inputProposalState.proposee
            val counterpartySession = initiateFlow(counterparty)
            val fullyStx = subFlow(CollectSignaturesFlow(partStx, listOf(counterpartySession)))

            // Finalising the transaction.
            subFlow(FinalityFlow(fullyStx, listOf(counterpartySession)))

            return FlowResult.Success(UpdateContractData(outputContractState.linearId.id.toString(),
                outputContractState.assets,
                outputProposalState.services,
                serviceHub.localDateTime()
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
                    val proposee = ledgerTx.inputsOfType<ContractProposalState>().single().proposee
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