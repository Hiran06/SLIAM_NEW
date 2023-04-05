package com.r3.ncr.cordapp.flows.contract

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.ContractContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.localDateTime
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.contract.*
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.StateAndRef
import net.corda.core.contracts.requireThat
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.util.*

/**
 * Flow to propose the Delete of an Contract which require approval from the counterparty
 * On Acceptance of the Proposal by counterparty, Contract status would be marked as deleted on the ledger
 * */
object ProposeContractDeleteFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(val contractId: String) : FlowLogic<FlowResult<UUID>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<UUID> {
            val repository = serviceHub.cordaService(LedgerRepository::class.java)

            val inputContractStateAndRef: StateAndRef<ContractState>? = repository.findStateAndRefByContractId(UUID.fromString(contractId))
                ?: return FlowResult.Error(StatusCode.NO_SUCH_CONTRACT, null, contractId.toString())
            val inputContractState = inputContractStateAndRef?.state?.data

            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            val owner: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            //Building the output Contract state based on ContractData
            val outputContractState = inputContractState?.copy(
                status = ContractStatus.Deleted,
                actionOwner = ourIdentity.name.organisation
            )

            val proposer = ourIdentity
            val proposee : Party = if(Parties.CLIENT.name == ourIdentity.name.organisation){ owner } else { client }

            val outputProposalState = ContractProposalState(
                contractStateRef = inputContractStateAndRef?.ref,
                status = ContractProposalStatus.Proposed,
                contractId = outputContractState?.linearId?.id!!,
                customerId = outputContractState.customerId,
                services = outputContractState.services,
                assets = outputContractState.assets,
                owner = owner,
                client = client,
                proposer = proposer,
                proposee = proposee,
                createdAt = serviceHub.localDateTime(),
                updatedAt = serviceHub.localDateTime(),
                actionOwner = ourIdentity.name.organisation,
                action = ContractProposalAction.DELETE
            )

            //Compositing the transaction
            val txBuilder = TransactionBuilder(notary)
                .addOutputState(outputProposalState)
                .addOutputState(outputContractState)
                .addCommand(ContractContract.Commands.ProposeDelete(), listOf(owner.owningKey, client.owningKey))

            // Verify that the transaction is valid.
            txBuilder.verify(serviceHub)

            // Sign the transaction.
            val partSignedTx = serviceHub.signInitialTransaction(txBuilder)

            // Send the state to the counterparty, and receive it back with their signature.
            val otherPartySession = initiateFlow(client)
            val fullySignedTx = subFlow(
                CollectSignaturesFlow(partSignedTx, listOf(otherPartySession))
            )

            // Notarise and record the transaction in both parties' vaults.
            val finalisedTx = subFlow(FinalityFlow(fullySignedTx, listOf(otherPartySession)))

            return FlowResult.Success(finalisedTx.tx.outputsOfType<ContractState>().single().linearId.id)
        }
    }

    @InitiatedBy(Initiator::class)
    class Responder(val counterpartySession: FlowSession) : FlowLogic<SignedTransaction>() {
        @Suspendable
        override fun call(): SignedTransaction {
            val signTransactionFlow = object : SignTransactionFlow(counterpartySession) {
                override fun checkTransaction(stx: SignedTransaction) = requireThat {
                    //Addition checks
                }
            }
            val txId = subFlow(signTransactionFlow).id

            return subFlow(ReceiveFinalityFlow(counterpartySession, txId))
        }
    }

}