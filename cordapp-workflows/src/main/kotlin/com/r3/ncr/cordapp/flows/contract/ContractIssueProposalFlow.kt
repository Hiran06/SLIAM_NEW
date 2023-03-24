package com.r3.ncr.cordapp.flows.contract

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.ContractContract
import com.r3.ncr.cordapp.contracts.ContractProposalContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.localDateTime
import com.r3.ncr.cordapp.services.NcrRepository
import com.r3.ncr.cordapp.states.asset.AssetState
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

object ContractIssueProposalFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(private val contractData: ContractData) : FlowLogic<FlowResult<UUID>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<UUID> {
            val ncrRepository = serviceHub.cordaService(NcrRepository::class.java)

            val contractStateRef : StateAndRef<ContractState>? = ncrRepository.findContractStateAndRefByContractNbr(contractData.contractNbr)
            if(contractStateRef != null){
                return FlowResult.Error(StatusCode.DUPLICATE_CONTRACT, null, contractStateRef.state.data.linearId.id.toString())
            }

            val owner: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            val proposer = ourIdentity
            val proposee : Party = if(Parties.CLIENT.name == ourIdentity.name.organisation){owner}else{client}

            val contractId = UUID.randomUUID()
            //Building the output Contract state based on ContractData
            val outputContractState = ContractState(
                status = ContractStatus.PendingApproval,
                contractId = contractId,
                contractNbr = contractData.contractNbr,
                customerId = contractData.customerId,
                updatedAt = serviceHub.localDateTime(),
                services = contractData.services,
                assets = contractData.assets,
                owner = owner,
                client = client,
                actionOwner = ourIdentity.name.organisation
            )

            val outputProposalState = ContractProposalState(
                contractStateRef = null,
                status = ContractProposalStatus.PendingApproval,
                contractId = outputContractState.linearId.id,
                customerId = contractData.customerId,
                services = contractData.services,
                assets = contractData.assets,
                owner = owner,
                client = client,
                proposer = proposer,
                proposee = proposee,
                createdAt = serviceHub.localDateTime(),
                updatedAt = serviceHub.localDateTime(),
                actionOwner = ourIdentity.name.organisation,
                action = ContractProposalAction.ADD
            )

            //Compositing the transaction
            lateinit var txBuilder: TransactionBuilder
            try {
                val notary = serviceHub.networkMapCache.notaryIdentities[0]

                val txBuilder = TransactionBuilder(notary)
                    .addOutputState(outputProposalState, ContractProposalContract.ID)
                    .addOutputState(outputContractState, ContractContract.ID)
                    .addCommand(ContractProposalContract.Commands.Issue(), listOf(owner.owningKey, client.owningKey))
                    .addCommand(ContractContract.Commands.Issue(), listOf(owner.owningKey, client.owningKey))

                txBuilder.verify(serviceHub)
            } catch (e: Exception) {
                return FlowResult.Error(StatusCode.CONTRACT_VERIFICATION_FAILURE, e, "ContractProposalContract, ContractContract", "Match")
            }


            // Sign the transaction.
            val partSignedTx = serviceHub.signInitialTransaction(txBuilder)

            // Send the state to the counterparty, and receive it back with their signature.
            val otherPartySession = initiateFlow(client)
            val fullySignedTx = subFlow(CollectSignaturesFlow(partSignedTx, listOf(otherPartySession)))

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

            subFlow(signTransactionFlow)
            return subFlow(ReceiveFinalityFlow(counterpartySession))
        }
    }

}