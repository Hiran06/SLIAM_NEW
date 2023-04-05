package com.r3.ncr.cordapp.flows.contract

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.ContractContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.localDateTime
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.states.contract.*
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.Command
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.util.*

object ProposeContractUpdateFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(private val contractUpdateData: ContractUpdateData) : FlowLogic<FlowResult<UUID>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<UUID> {
            val repository = serviceHub.cordaService(LedgerRepository::class.java)

            val inputContractStateAndRef: StateAndRef<ContractState> = repository.findStateAndRefByContractId(contractUpdateData.contractId)
                ?: return FlowResult.Error(StatusCode.NO_SUCH_CONTRACT, null, contractUpdateData.contractId.toString())

            val owner: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            val proposer = ourIdentity
            val proposee : Party = if(Parties.CLIENT.name == ourIdentity.name.organisation){owner}else{client}

            // Creating the output.
            val outputContractState = inputContractStateAndRef.state.data.copy(
                status = ContractStatus.PendingApproval,
                updatedAt = serviceHub.localDateTime(),
                actionOwner = ourIdentity.name.organisation
            )

            val updateProposalState = ContractProposalState(
                contractStateRef = inputContractStateAndRef.ref,
                status = ContractProposalStatus.Proposed,
                contractId = contractUpdateData.contractId,
                customerId = contractUpdateData.customerId,
                services = contractUpdateData.services,
                assets = contractUpdateData.assets,
                owner = owner,
                client = client,
                proposer = proposer,
                proposee = proposee,
                createdAt = serviceHub.localDateTime(),
                updatedAt = serviceHub.localDateTime(),
                actionOwner = ourIdentity.name.organisation,
                action = ContractProposalAction.UPDATE
            )

            val notary = serviceHub.networkMapCache.notaryIdentities[0]
            val txBuilder = TransactionBuilder(notary)
            txBuilder.addOutputState(outputContractState, ContractContract.ID)
            txBuilder.addOutputState(updateProposalState, ContractContract.ID)

            txBuilder.addCommand(Command(ContractContract.Commands.ProposeUpdate(), listOf(proposer.owningKey, proposee.owningKey)))

            // Signing the transaction ourselves.
            val partStx = serviceHub.signInitialTransaction(txBuilder)

            // Gathering the counterparty's signature.
            val counterpartySession = initiateFlow(owner)
            val fullyStx = subFlow(CollectSignaturesFlow(partStx, listOf(counterpartySession)))

            // Finalising the transaction.
            val finalisedTx = subFlow(FinalityFlow(fullyStx, listOf(counterpartySession)))
            return FlowResult.Success(finalisedTx.tx.outputsOfType<ContractState>().single().linearId.id)
        }
    }

    @InitiatedBy(Initiator::class)
    class Responder(val counterpartySession: FlowSession) : FlowLogic<SignedTransaction>() {
        @Suspendable
        override fun call(): SignedTransaction {
            val signTransactionFlow = object : SignTransactionFlow(counterpartySession) {
                override fun checkTransaction(stx: SignedTransaction) {
                    val ledgerTx = stx.toLedgerTransaction(serviceHub, false)
                    val proposee = ledgerTx.inputsOfType<ContractProposalState>().single().proposee
                    if (proposee != counterpartySession.counterparty) {
                        throw FlowException("Only the proposee can modify a proposal.")
                    }
                }
            }

            val txId = subFlow(signTransactionFlow).id

            return subFlow(ReceiveFinalityFlow(counterpartySession, txId))
        }
    }
}
