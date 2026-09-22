package com.r3.ncr.cordapp.flows.service

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.ServiceContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.counterParty
import com.r3.ncr.cordapp.states.service.ServiceData
import com.r3.ncr.cordapp.states.service.ServiceIdentifier
import com.r3.ncr.cordapp.states.service.ServiceState
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.Command
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.time.Duration
import java.time.LocalDateTime

object UpdateServiceFlow {
    @InitiatingFlow
    @StartableByService
    class Initiator(private val serviceInputs: List<Pair<ServiceData?, StateAndRef<ServiceState>>>) :
        FlowLogic<List<FlowResult<ServiceIdentifier>>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): List<FlowResult<ServiceIdentifier>> {
            logger.info("Start UpdateServiceFlow ... batch size ${serviceInputs.size}")
            val startTimeStamp = LocalDateTime.now()
            val ncr: Party = ourIdentity
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            val inputStateRefs = mutableListOf<StateAndRef<ServiceState>>()
            val outputStates = mutableListOf<ServiceState>()
            val responseMap = mutableMapOf<String, FlowResult<ServiceIdentifier>>()

            serviceInputs.forEach { (serviceData, inputStateAndRef) ->
                val inputState = inputStateAndRef.state.data

                if(serviceData != null) {
                    val outputState = inputState.copy(
                        contractIdentifier = serviceData.contractIdentifier ?: "",
                        serialNbr = serviceData.serialNbr,
                        serviceNbr = serviceData.serviceNbr,
                        coverage = serviceData.coverage,
                        serviceStartDate = serviceData.serviceStartDate,
                        serviceEndDate = serviceData.serviceEndDate,
                        terminationDate = serviceData.terminationDate,
                        siteId = serviceData.siteId,
                        unitPrice = serviceData.unitPrice ?: 0f,
                        serviceStatus = serviceData.serviceStatus,
                        isSuggested = serviceData.isSuggested,
                        suggestedAction = serviceData.suggestedAction
                    )
                    outputStates.add(outputState)
                    responseMap[serviceData.subLineNbr?:""] = FlowResult.Success(
                        ServiceIdentifier(serviceData.serviceNbr, serviceData.subLineNbr?:"", inputState.linearId.id)
                    )
                }
                inputStateRefs.add(inputStateAndRef)
            }

            if (outputStates.isEmpty()) {
                logger.info("No output services found for update")
                return responseMap.values.toList()
            }

            val notary: Party = serviceHub.networkMapCache.notaryIdentities[0]

            lateinit var txBuilder: TransactionBuilder
            try {
                txBuilder = TransactionBuilder(notary)
                inputStateRefs.forEach { txBuilder.addInputState(it) }
                outputStates.forEach { txBuilder.addOutputState(it) }
                txBuilder.addCommand(Command(ServiceContract.Commands.Update(), listOf(ncr.owningKey)))
                txBuilder.verify(serviceHub)
            } catch (e: Exception) {
                outputStates.forEach { state ->
                    responseMap[state.subLineNbr] = FlowResult.Error(
                        StatusCode.CONTRACT_VERIFICATION_FAILURE,
                        e,
                        ServiceIdentifier(state.serviceNbr, state.subLineNbr, state.linearId.id),
                        "ServiceContract verification failed"
                    )
                }
                return responseMap.values.toList()
            }

            val signedTx = serviceHub.signInitialTransaction(txBuilder)
            val counterpartySession: FlowSession = initiateFlow(ourIdentity.counterParty(ncr, client))
            val finalisedTx = subFlow(FinalityFlow(signedTx, listOf(counterpartySession)))

            finalisedTx.tx.outputsOfType<ServiceState>().forEach { state ->
                responseMap[state.subLineNbr] = FlowResult.Success(
                    ServiceIdentifier(state.serviceNbr, state.subLineNbr, state.linearId.id)
                )
            }

            val executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
            logger.info("UpdateServiceFlow completed, took $executionTime ms")
            return responseMap.values.toList()
        }
    }

    @InitiatedBy(Initiator::class)
    class Responder(val counterpartySession: FlowSession) : FlowLogic<Unit>() {
        @Suspendable
        override fun call() {
            subFlow(ReceiveFinalityFlow(counterpartySession))
        }
    }
}



