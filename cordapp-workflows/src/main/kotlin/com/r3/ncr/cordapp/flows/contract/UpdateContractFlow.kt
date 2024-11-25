package com.r3.ncr.cordapp.flows.contract

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.flows.*
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.contract.ContractData
import com.r3.ncr.cordapp.states.contract.ContractIdentifier
import com.r3.ncr.cordapp.states.contract.ContractState
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.Command
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.time.Duration
import java.time.LocalDateTime
import java.util.*

object UpdateContractFlow {
    @InitiatingFlow
    class Initiator(private val contractDataList: List<ContractData>) :
        FlowLogic<List<FlowResult<ContractIdentifier>>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): List<FlowResult<ContractIdentifier>> {
            logger.info("Initiated UpdateContract Flow")

            val startTimeStamp = LocalDateTime.now()
            val repository = serviceHub.cordaService(LedgerRepository::class.java)
            val ncr: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!
            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            val response = mutableListOf<FlowResult<ContractIdentifier>>()
            val inputAssetStateRefs = mutableListOf<StateAndRef<ContractState>>()
            val outputAssetStates = mutableListOf<ContractState>()

            contractDataList.forEach { contractData ->
                val contractId = contractData.contractId!!

                val inputContractStateAndRef =
                    repository.findStateAndRefByContractId(UUID.fromString(contractId))

                if(inputContractStateAndRef == null){
                    response.add(
                        FlowResult.Error(
                            statusCode = StatusCode.NO_SUCH_CONTRACT,
                            msg = StatusCode.NO_SUCH_CONTRACT.resolveMessage(contractId)
                        )
                    )
                }else{
                    val inputContractState = inputContractStateAndRef.state.data

                    // Creating the output.
                    val assetUpdated = !(inputContractState.assets.map { it.assetId + it.status }
                        .distinct() equalsIgnoreOrder contractData.assets.map { it.assetId + it.status }.distinct())
                    val serviceUpdated =
                        !(inputContractState.services.distinct() equalsIgnoreOrder contractData.services.distinct())

                    val statusUpdated = contractData.status != inputContractState.status


                    if (!(assetUpdated || serviceUpdated || statusUpdated)) {
                        response.add(FlowResult.Error(
                            statusCode = StatusCode.NOTHING_TO_UPDATE,
                            msg = StatusCode.NOTHING_TO_UPDATE.resolveMessage("ContractNbr-Modifier: " + inputContractState.contractNbr + '-' + inputContractState.contractModifier),
                            result = ContractIdentifier(
                                UUID.fromString(contractId), inputContractState.linearId.id, inputContractState.status, contractData.contractNbr, contractData.contractModifier
                            )
                        ))


                    }
                    else if (inputContractState.customerId != contractData.customerId) {
                        response.add(FlowResult.Error(
                            statusCode = StatusCode.CUSTOMER_MOVE_NOT_ALLOWED,
                            msg = StatusCode.CUSTOMER_MOVE_NOT_ALLOWED.resolveMessage("ContractNbr-Modifier: " + inputContractState.contractNbr + '-' + inputContractState.contractModifier),
                            result = ContractIdentifier(
                                UUID.fromString(contractId), inputContractState.linearId.id, inputContractState.status, contractData.contractNbr, contractData.contractModifier
                            )
                        ))
                    }
                    else {
                        inputAssetStateRefs.add(inputContractStateAndRef)
                        var outputContractState = inputContractState.copy(
                            status = contractData.status,
                            actionOwner = ourIdentity,
                            updatedAt = serviceHub.localDateTime(),
                            evolvedBy = contractData.evolvedBy,
                            autoUpdated = contractData.autoUpdated,
                            statusUpdated = statusUpdated
                        )
                        if (assetUpdated) {
                            outputContractState = outputContractState.copy(
                                assetUpdated = true,
                                assets = contractData.assets.distinct()
                            )
                        }

                        if (serviceUpdated) {
                            outputContractState = outputContractState.copy(
                                serviceUpdated = true,
                                services = contractData.services.distinct(),
                                addedServices = contractData.services.distinct() - inputContractState.services.toSet(),
                                removedServices = inputContractState.services.distinct() - contractData.services.toSet()
                            )
                        }

                        outputAssetStates.add(outputContractState)
                    }
                }
            }

            lateinit var txBuilder: TransactionBuilder

            if(inputAssetStateRefs.isNotEmpty()){
                var isValidContract = true
                try {
                    txBuilder = TransactionBuilder(notary).addInputStates(inputAssetStateRefs)
                        .addOutputStates(outputAssetStates)
                        .addCommand(Command(AssetContract.Commands.Update(), listOf(ncr.owningKey)))
                    txBuilder.verify(serviceHub)
                } catch (e: Exception) {
                    isValidContract = false
                    response.add(FlowResult.Error(
                        statusCode = StatusCode.CONTRACT_VERIFICATION_FAILURE,
                        e = e,
                        args = *arrayOf("ContractContract", "Update")
                    ))
                }

                if(isValidContract){
                    // Signing the transaction ourselves.
                    val signedTx = serviceHub.signInitialTransaction(txBuilder)


                    val counterpartySession = initiateFlow(ourIdentity.counterParty(ncr, client))
                    //val fullyStx = subFlow(CollectSignaturesFlow(signedTx, listOf(counterpartySession)))

                    // Finalising the transaction.
                    val finalisedTx = subFlow(FinalityFlow(signedTx, listOf(counterpartySession)))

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
            logger.debug("UpdateContractFlow completed, took $executionTime ms")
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
