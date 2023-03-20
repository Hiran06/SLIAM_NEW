package com.r3.ncr.cordapp.flows.contract

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.ContractProposalContract
import com.r3.ncr.cordapp.flows.localDateTime
import com.r3.ncr.cordapp.states.contract.*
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

object ContractUpdateReproposalFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(val proposalId: String, val contractUpdateData: ContractUpdateData) : FlowLogic<Unit>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): Unit {
            val inputProposalStateCriteria = QueryCriteria.LinearStateQueryCriteria(linearId = listOf(UniqueIdentifier.fromString(proposalId)))
            val inputProposalStateAndRef = serviceHub.vaultService.queryBy<ContractProposalState>(inputProposalStateCriteria).states.single()
            val inputProposalState = inputProposalStateAndRef.state.data

            val inputContractCriteria = QueryCriteria.LinearStateQueryCriteria(linearId = listOf(UniqueIdentifier(null, contractUpdateData.contractId)))
            val inputContractStateAndRef = serviceHub.vaultService.queryBy<ContractState>(inputContractCriteria).states.single()

            //Flow Constraints
            if(inputContractStateAndRef != null){
                //TODO:: Flow Constraints: exist the flow if no such On-ledger Contract Exist or No Customer assigned to contract to complete Update proposal lifecycle

            }

            //TODO:: TBD:Find existing Pending Proposal by same proposer for same Contract and same carried forward with new update
            /*
            val inputExistProposalCriteria = QueryCriteria.LinearStateQueryCriteria(externalId = listOf(updateContractData.id))
            val inputStateAndRef = serviceHub.vaultService.queryBy<ContractUpdateProposalState>(inputExistProposalCriteria).states.single()
            val input = inputStateAndRef.state.data*/

            val owner: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            val proposer = ourIdentity
            val proposee : Party = if(Parties.CLIENT.name == ourIdentity.name.organisation){ owner } else { client }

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
                actionOwner = ourIdentity.name.organisation,
                createdAt = serviceHub.localDateTime(),
                updatedAt = serviceHub.localDateTime()
            )

            // Obtain a reference from a notary we wish to use.
            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            // Building the transaction.
            val txBuilder = TransactionBuilder(notary)
            txBuilder.addOutputState(output, ContractProposalContract.ID)
            txBuilder.addCommand(Command(ContractProposalContract.Commands.Repropose(), listOf(proposer.owningKey, proposee.owningKey)))

            // Signing the transaction ourselves.
            val partStx = serviceHub.signInitialTransaction(txBuilder)

            // Gathering the counterparty's signature.
            val counterpartySession = initiateFlow(owner)
            val fullyStx = subFlow(CollectSignaturesFlow(partStx, listOf(counterpartySession)))

            // Finalising the transaction.
            val finalisedTx = subFlow(FinalityFlow(fullyStx, listOf(counterpartySession)))
            //return finalisedTx.tx.outputsOfType<ContractUpdateProposalState>().single().linearId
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
