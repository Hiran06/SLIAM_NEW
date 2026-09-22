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
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import java.time.Duration
import java.time.LocalDateTime

object IssueServiceFlow {
    @InitiatingFlow
    @StartableByService
    class Initiator(private val serviceDataList: List<ServiceData>) :
        FlowLogic<List<FlowResult<ServiceIdentifier>>>() {

        @Suspendable
        override fun call(): List<FlowResult<ServiceIdentifier>> {
            logger.info("Start IssueServiceFlow ... batch size ${serviceDataList.size}")
            val startTimeStamp = LocalDateTime.now()
            val notary = serviceHub.networkMapCache.notaryIdentities[0]
            val ncr: Party = ourIdentity
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            val outputStates = mutableListOf<ServiceState>()
            val responseMap = mutableMapOf<String, FlowResult<ServiceIdentifier>>()

            serviceDataList.forEach { serviceData ->
                val serviceState = ServiceState(
                    contractIdentifier = serviceData.contractIdentifier?:"",
                    serialNbr = serviceData.serialNbr,
                    serviceNbr = serviceData.serviceNbr,
                    subLineNbr = serviceData.subLineNbr?:"",
                    coverage = serviceData.coverage,
                    serviceStartDate = serviceData.serviceStartDate,
                    serviceEndDate = serviceData.serviceEndDate,
                    terminationDate = serviceData.terminationDate,
                    siteId = serviceData.siteId,
                    unitPrice = serviceData.unitPrice?:0f,
                    serviceStatus = serviceData.serviceStatus,
                    isSuggested = serviceData.isSuggested,
                    suggestedAction = serviceData.suggestedAction,
                    ncr = ncr,
                    client = client
                )
                outputStates.add(serviceState)
            }

            lateinit var txBuilder: TransactionBuilder
            try {
                txBuilder = TransactionBuilder(notary)
                    .addCommand(ServiceContract.Commands.Issue(), listOf(ncr.owningKey))
                outputStates.forEach { txBuilder.addOutputState(it) }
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
            val otherPartySession: FlowSession = initiateFlow(ourIdentity.counterParty(ncr, client))
            val finalisedTx = subFlow(FinalityFlow(signedTx, listOf(otherPartySession)))

            finalisedTx.tx.outputsOfType<ServiceState>().forEach { state ->
                responseMap[state.subLineNbr] = FlowResult.Success(
                    ServiceIdentifier(state.serviceNbr, state.subLineNbr, state.linearId.id)
                )
            }

            val executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
            logger.info("IssueServiceFlow completed, took $executionTime ms")
            return responseMap.values.toList()
        }
    }

    @InitiatedBy(Initiator::class)
    class Responder(val counterpartySession: FlowSession) : FlowLogic<SignedTransaction>() {
        @Suspendable
        override fun call(): SignedTransaction {
            logger.info("Running Flow: IssueService Responder Flow on $ourIdentity")
            return subFlow(ReceiveFinalityFlow(counterpartySession))
        }
    }
}



