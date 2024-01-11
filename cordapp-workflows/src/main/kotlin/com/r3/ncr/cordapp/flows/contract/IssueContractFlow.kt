package com.r3.ncr.cordapp.flows.contract

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.ContractContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.counterParty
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

object IssueContractFlow {
    @InitiatingFlow
    class Initiator(private val contractData: ContractData) : FlowLogic<FlowResult<ContractIdentifier>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<ContractIdentifier> {
            logger.info("Initiated IssueContract Flow")
            val ledgerRepository = serviceHub.cordaService(LedgerRepository::class.java)

            val contractStateRef: StateAndRef<ContractState>? =
                ledgerRepository.findContractStateAndRefByContractNbrAndModifier(contractData.contractNbr, contractData.contractModifier)
            if (contractStateRef != null) {
                return FlowResult.Error(
                    statusCode = StatusCode.DUPLICATE_CONTRACT,
                    args = *arrayOf(contractStateRef.state.data.linearId.id.toString())
                )
            }

            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            val ncr: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            val contractId = UUID.randomUUID()
            //Building the output Contract state based on ContractData
            val outputContractState = ContractState(
                status = contractData.status,
                contractId = contractId,
                contractNbr = contractData.contractNbr,
                contractModifier = contractData.contractModifier,
                category = contractData.category,
                customerId = contractData.customerId,
                updatedAt = serviceHub.localDateTime(),
                evolvedBy = contractData.evolvedBy,
                services = contractData.services,
                assets = contractData.assets,
                ncr = ncr,
                client = client,
                actionOwner = ourIdentity
            )

            //Compositing the transaction
            lateinit var txBuilder: TransactionBuilder
            try {
                txBuilder = TransactionBuilder(notary)
                    .addOutputState(outputContractState)
                    .addCommand(ContractContract.Commands.Initialized(), listOf(ncr.owningKey, client.owningKey))

                txBuilder.verify(serviceHub)
            } catch (e: Exception) {
                return FlowResult.Error(
                    statusCode = StatusCode.CONTRACT_VERIFICATION_FAILURE,
                    e = e,
                    args = *arrayOf("ContractContract", "Initialized")
                )
            }

            // Sign the transaction.
            val partSignedTx = serviceHub.signInitialTransaction(txBuilder)

            // Send the state to the counterparty, and receive it back with their signature.
            val otherPartySession = initiateFlow(ourIdentity.counterParty(ncr, client))
            val fullySignedTx = subFlow(CollectSignaturesFlow(partSignedTx, listOf(otherPartySession)))

            // Notarise and record the transaction in both parties' vaults.
            val finalisedTx = subFlow(FinalityFlow(fullySignedTx, listOf(otherPartySession)))
            val ledgerId = finalisedTx.tx.outputsOfType<ContractState>().single().linearId.id
            return FlowResult.Success(
                ContractIdentifier(
                    outputContractState.contractId,
                    ledgerId,
                    outputContractState.status
                )
            )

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