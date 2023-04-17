package com.r3.ncr.cordapp.flows.contract

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.contracts.ContractContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.equalsIgnoreOrder
import com.r3.ncr.cordapp.flows.localDateTime
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.states.contract.*
import net.corda.core.contracts.CommandData
import net.corda.core.contracts.StateAndRef
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.flows.*
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker

/**
 * Flow to accept the proposals requested for issuance, update or delete from counterparty
 * */
object AcceptContractProposalFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(val proposalId: String) : FlowLogic<FlowResult<ContractUpdateData>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<ContractUpdateData> {
            val ledgerRepository = serviceHub.cordaService(LedgerRepository::class.java)

            // Retrieving the input from the vault.
            val inputProposalStateCriteria = QueryCriteria.LinearStateQueryCriteria(linearId = listOf(UniqueIdentifier.fromString(proposalId)))
            val inputProposalStateAndRef = serviceHub.vaultService.queryBy<ContractProposalState>(inputProposalStateCriteria).states.single()
            val inputProposalState = inputProposalStateAndRef.state.data

            val inputContractStateAndRef : StateAndRef<ContractState> = ledgerRepository.findStateAndRefByContractId(inputProposalState.contractId)
                ?: return FlowResult.Error(StatusCode.NO_SUCH_CONTRACT, null, inputProposalState.contractId.toString())
            val inputContractState = inputContractStateAndRef.state.data

            // Creating the output.
            val outputProposalState = inputProposalState.copy(
                status = ContractProposalStatus.Accepted,
                contractStateRef = inputContractStateAndRef.ref
            )

            // Creating the command.
            val requiredSigners = listOf(inputProposalState.proposer.owningKey, inputProposalState.proposee.owningKey)

            lateinit var command: CommandData

            //TODO:: Check for available Proposal and accordingly update the status to Updated or Pending Approval
            lateinit var outputContractState: ContractState

            when (inputProposalState.action) {
                ContractProposalAction.ISSUE -> {
                    outputContractState = inputContractState.copy(
                        status = ContractStatus.Initialized,
                        updatedAt = serviceHub.localDateTime(),
                        actionOwner = inputProposalState.actionOwner
                    )

                    command = AssetContract.Commands.Initialized()
                }

                ContractProposalAction.UPDATE -> {
                    val assetUpdated = !(inputContractState.assets equalsIgnoreOrder outputProposalState.assets)
                    val serviceUpdated  = !(inputContractState.services equalsIgnoreOrder outputProposalState.services)

                    outputContractState = inputContractState.copy(
                        status = ContractStatus.Updated,
                        updatedAt = serviceHub.localDateTime(),
                        assets = if(assetUpdated) outputProposalState.assets else inputContractState.assets,
                        services = if(serviceUpdated) outputProposalState.services else inputContractState.services,
                        actionOwner = inputProposalState.actionOwner,
                        serviceUpdated  = serviceUpdated,
                        assetUpdated = assetUpdated
                    )

                    command = ContractContract.Commands.Update()
                }

                ContractProposalAction.EXPIRE -> {
                    outputContractState = inputContractState.copy(
                        status = ContractStatus.Expired,
                        updatedAt = serviceHub.localDateTime(),
                        actionOwner = inputProposalState.actionOwner
                    )

                    command = ContractContract.Commands.Expire()
                }
            }

            // Building the transaction.
            val notary = inputProposalStateAndRef.state.notary
            val txBuilder = TransactionBuilder(notary)
            txBuilder.addInputState(inputProposalStateAndRef)
            txBuilder.addInputState(inputContractStateAndRef)

            txBuilder.addOutputState(outputProposalState, ContractContract.ID)
            txBuilder.addOutputState(outputContractState, ContractContract.ID)
            txBuilder.addCommand(ContractContract.Commands.Accept(), requiredSigners)
            txBuilder.addCommand(command, requiredSigners)

            // Signing the transaction ourselves.
            val partStx = serviceHub.signInitialTransaction(txBuilder)

            // Gathering the counterparty's signature.
            //val counterparty = if (ourIdentity == inputProposalState.proposer) inputProposalState.proposee else inputProposalState.proposer
            val counterparty = inputProposalState.proposee
            val counterpartySession = initiateFlow(counterparty)
            val fullyStx = subFlow(CollectSignaturesFlow(partStx, listOf(counterpartySession)))

            // Finalising the transaction.
            subFlow(FinalityFlow(fullyStx, listOf(counterpartySession)))

            return FlowResult.Success(ContractUpdateData(
                outputContractState.linearId.id,
                outputContractState.customerId,
                outputContractState.assets,
                outputProposalState.services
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
                        throw FlowException("Only the proposee/CounterParty can accept a proposal."+proposee.name.organisation)
                    }
                }
            }

            val txId = subFlow(signTransactionFlow).id

            subFlow(ReceiveFinalityFlow(counterpartySession, txId))
        }
    }
}