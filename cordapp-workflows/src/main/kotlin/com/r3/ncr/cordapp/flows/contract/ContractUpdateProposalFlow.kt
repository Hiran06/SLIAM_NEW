package com.r3.ncr.cordapp.flows.contract

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.ContractContract
import com.r3.ncr.cordapp.contracts.ContractProposalContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.localDateTime
import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.states.contract.ContractProposalState
import com.r3.ncr.cordapp.states.contract.ContractProposalStatus
import com.r3.ncr.cordapp.states.contract.ContractState
import com.r3.ncr.cordapp.states.contract.ContractUpdateData
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.Command
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.util.*

object ContractUpdateProposalFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(val contractUpdateData: ContractUpdateData) : FlowLogic<FlowResult<UUID>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<UUID> {
            val inputContractCriteria = QueryCriteria.LinearStateQueryCriteria(linearId = listOf(UniqueIdentifier(null, contractUpdateData.contractId)))
            val inputContractStateAndRef = serviceHub.vaultService.queryBy<ContractState>(inputContractCriteria).states.single()

            //Flow Constraints
            if(inputContractStateAndRef != null){
                //TODO:: Flow Constraints: exist the flow if no such On-ledger Contract Exist or No Customer assigned to contract to complete Update proposal lifecycle

            }

            //TODO:: Find existing Pending Proposal by same proposer for same Contract and same carried forward with new update
            /*
            val inputExistProposalCriteria = QueryCriteria.LinearStateQueryCriteria(externalId = listOf(updateContractData.id))
            val inputStateAndRef = serviceHub.vaultService.queryBy<ContractUpdateProposalState>(inputExistProposalCriteria).states.single()
            val input = inputStateAndRef.state.data*/

            val owner: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            val proposer = ourIdentity
            val proposee : Party = if(Parties.CLIENT.name == ourIdentity.name.organisation){owner}else{client}

            // Creating the output.
            val output = ContractProposalState(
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
                actionOwner = ourIdentity.name.organisation
            )

            // Creating the command.
            //TODO:: Add multiple Commands based on
            // Building the transaction.

            // Obtain a reference from a notary we wish to use.
            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            val txBuilder = TransactionBuilder(notary)
            txBuilder.addOutputState(output, ContractContract.ID)
            txBuilder.addCommand(Command(ContractProposalContract.Commands.ProposeUpdate(), listOf(proposer.owningKey, proposee.owningKey)))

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
    class Responder(val counterpartySession: FlowSession) : FlowLogic<Unit>() {
        @Suspendable
        override fun call() {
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

            subFlow(ReceiveFinalityFlow(counterpartySession, txId))
        }
    }
}
