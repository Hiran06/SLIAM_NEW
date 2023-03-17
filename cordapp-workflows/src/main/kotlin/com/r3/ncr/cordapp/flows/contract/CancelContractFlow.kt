package com.r3.ncr.cordapp.flows.contract

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.ContractContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.states.contract.ContractState
import com.r3.ncr.cordapp.states.contract.ContractStatus
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.contracts.requireThat
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.util.*

object CancelContractFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(val contractId: UniqueIdentifier) : FlowLogic<FlowResult<UniqueIdentifier>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<UniqueIdentifier> {
            val inputContractCriteria = QueryCriteria.LinearStateQueryCriteria(linearId = listOf(contractId))
            val inputContractStateAndRef = serviceHub.vaultService.queryBy<ContractState>(inputContractCriteria).states.single()
            val inputContractState = inputContractStateAndRef.state.data

            //Flow Constraints
            if(inputContractStateAndRef != null){
                //TODO:: Flow Constraints: exist the flow if no such On-ledger Contract Exist

            }

            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            val owner: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            //Building the output Contract state based on ContractData
            val outputContractState = inputContractState.copy(
                status = ContractStatus.DELETED,
                actionOwner = ourIdentity.name.organisation
            )

            //Compositing the transaction
            val txBuilder = TransactionBuilder(notary)
                .addOutputState(outputContractState)
                .addCommand(
                    ContractContract.Commands.Issue(),
                    listOf(owner.owningKey, client.owningKey)
                )

            // Verify that the transaction is valid.
            txBuilder.verify(serviceHub)

            // Sign the transaction.
            val partSignedTx = serviceHub.signInitialTransaction(txBuilder)

            // Send the state to the counterparty, and receive it back with their signature.

            // Send the state to the counterparty, and receive it back with their signature.
            val otherPartySession = initiateFlow(client)
            val fullySignedTx = subFlow(
                CollectSignaturesFlow(partSignedTx, listOf(otherPartySession))
            )

            // Notarise and record the transaction in both parties' vaults.
            val finalisedTx = subFlow(FinalityFlow(fullySignedTx, listOf(otherPartySession)))

            return FlowResult.Success(finalisedTx.tx.outputsOfType<ContractState>().single().linearId)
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