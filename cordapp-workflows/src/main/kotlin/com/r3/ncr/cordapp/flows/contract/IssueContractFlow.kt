package com.r3.ncr.cordapp.flows.contract

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.ContractContract
import com.r3.ncr.cordapp.flows.*
import com.r3.ncr.cordapp.states.contract.ContractData
import com.r3.ncr.cordapp.states.contract.ContractIdentifier
import com.r3.ncr.cordapp.states.contract.ContractState
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.time.Duration
import java.time.LocalDateTime
import java.util.*

object IssueContractFlow {
    @InitiatingFlow
    class Initiator(private val contractDataList: List<ContractData>) : FlowLogic<List<FlowResult<ContractIdentifier>>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): List<FlowResult<ContractIdentifier>> {
            logger.info("Start IssueContracts Flow..contracts batch size ${contractDataList.size}")
            val startTimeStamp = LocalDateTime.now()
            val notary = serviceHub.networkMapCache.notaryIdentities[0]
            val ncr: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            lateinit var txBuilder: TransactionBuilder
            val outputContractStates = mutableListOf<ContractState>()
            val response = mutableListOf<FlowResult<ContractIdentifier>>()

            contractDataList.forEach {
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
                            args = arrayOf("ContractContract", "Initialized")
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
            val executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
            logger.info("IssueContracts completed, took $executionTime ms")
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