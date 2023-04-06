package com.r3.ncr.cordapp.flows.contract.subflow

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
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.util.*

object AutomatedContractUpdateFlow {
    @InitiatingFlow
    class Initiator(val contractId: String, private val contractData: ContractData) : FlowLogic<FlowResult<UUID>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<UUID> {
            val repository = serviceHub.cordaService(LedgerRepository::class.java)

            val inputContractStateAndRef = repository.findStateAndRefByContractId(UUID.fromString(contractId))
                ?: return FlowResult.Error(StatusCode.NO_SUCH_CONTRACT, null, contractId)
            val inputContractState = inputContractStateAndRef.state.data

            val owner: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            val proposer = ourIdentity
            val proposee : Party = if(Parties.CLIENT.name == ourIdentity.name.organisation){ owner } else { client }

            // Creating the output.
            //TODO:: Check for available Proposal and accordingly update the status to Updated or Pending Approval

            val assetUpdated = false
            val serviceUpdated  = false

            val outputContractState = inputContractState.copy(status = ContractStatus.Updated,
                assets = if(assetUpdated) contractData.assets else inputContractState.assets,
                services = if(serviceUpdated) contractData.services else inputContractState.services,
                actionOwner = ourIdentity.name.organisation,
                updatedAt = serviceHub.localDateTime(),
                serviceUpdated  = serviceUpdated,
                assetUpdated = assetUpdated
            )

            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            val txBuilder = TransactionBuilder(notary)
            //txBuilder.addOutputState(outputProposalState, ContractContract.ID)
            txBuilder.addOutputState(outputContractState, ContractContract.ID)
            //txBuilder.addCommand(Command(ContractContract.Commands.ProposeUpdate(), listOf(proposer.owningKey, proposee.owningKey)))
            txBuilder.addCommand(Command(ContractContract.Commands.AutoAccept(), listOf(owner.owningKey, client.owningKey)))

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
