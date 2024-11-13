package com.r3.ncr.cordapp.flows.contract

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.ContractContract
import com.r3.ncr.cordapp.flows.*
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.asset.AssetProcessingStatus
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

object IssueContractFlow {
    @InitiatingFlow
    class Initiator(private val contractDataList: List<ContractData>) : FlowLogic<List<FlowResult<ContractIdentifier>>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): List<FlowResult<ContractIdentifier>> {
            logger.info("Initiated IssueContracts Flow")
            val ledgerRepository = serviceHub.cordaService(LedgerRepository::class.java)
            val notary = serviceHub.networkMapCache.notaryIdentities[0]
            val ncr: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            lateinit var txBuilder: TransactionBuilder
            val outputContractStates = mutableListOf<ContractState>()
            val response = mutableListOf<FlowResult<ContractIdentifier>>()

            contractDataList.forEach {

                val contractStateRef: StateAndRef<ContractState>? =
                    ledgerRepository.findContractStateAndRefByContractNbrAndModifier(it.contractNbr, it.contractModifier)
                if (contractStateRef != null) {
                    response.add(
                        FlowResult.Error(
                            statusCode = StatusCode.DUPLICATE_CONTRACT,
                            args = *arrayOf(contractStateRef.state.data.linearId.id.toString())
                        )
                    )
                }else{
                    //Building the output Contract state based on ContractData
                    outputContractStates.add(
                        ContractState(
                            status = it.status,
                            contractId = UUID.randomUUID(),
                            contractNbr = it.contractNbr,
                            contractModifier = it.contractModifier,
                            category = it.category,
                            customerId = it.customerId,
                            updatedAt = serviceHub.localDateTime(),
                            evolvedBy = it.evolvedBy,
                            services = it.services,
                            assets = it.assets,
                            ncr = ncr,
                            client = client,
                            actionOwner = ourIdentity
                        )
                    )
                }
            }

            if(outputContractStates.isNotEmpty()) {
                var isContractVerified = true
                try {
                    txBuilder = TransactionBuilder(notary)
                        .addOutputStates(outputContractStates)
                        .addCommand(ContractContract.Commands.Initialized(), listOf(ncr.owningKey))

                    txBuilder.verify(serviceHub)
                } catch (e: Exception) {
                    isContractVerified = false
                    response.add(
                        FlowResult.Error(
                            statusCode = StatusCode.CONTRACT_VERIFICATION_FAILURE,
                            e = e,
                            args = *arrayOf("ContractContract", "Initialized")
                        )
                    )
                }

                if (isContractVerified) {
                    // Sign the transaction.
                    val signedTx = serviceHub.signInitialTransaction(txBuilder)

                    // Send the state to the counterparty, and receive it back with their signature.
                    val otherPartySession = initiateFlow(ourIdentity.counterParty(ncr, client))
                    //val fullySignedTx = subFlow(CollectSignaturesFlow(partSignedTx, listOf(otherPartySession)))

                    // Notarise and record the transaction in both parties' vaults.
                    val finalisedTx = subFlow(FinalityFlow(signedTx, listOf(otherPartySession)))

                    finalisedTx.tx.outputsOfType<ContractState>().forEach {
                        response.add(
                            FlowResult.Success(
                                ContractIdentifier(
                                    it.contractId,
                                    it.linearId.id,
                                    it.status,
                                    it.contractNbr,
                                    it.contractModifier
                                )
                            )
                        )
                    }
                }
            }
            return response
        }
    }

    @InitiatedBy(Initiator::class)
    class Responder(val counterpartySession: FlowSession) : FlowLogic<SignedTransaction>() {
        @Suspendable
        override fun call(): SignedTransaction {
            return subFlow(ReceiveFinalityFlow(counterpartySession))
        }
    }

}