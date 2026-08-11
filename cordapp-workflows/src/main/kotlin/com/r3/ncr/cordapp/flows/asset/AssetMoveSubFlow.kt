package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.flows.*
import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.util.NoStateUpdateException
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.Command
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.time.Duration
import java.time.LocalDateTime

object AssetMoveSubFlow {
    @InitiatingFlow
    @StartableByService
    class Initiator( private val assetInputs: List<Pair<AssetData, StateAndRef<AssetState>>>) :
        FlowLogic<List<SingleAssetMoveFlowResponse>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): List<SingleAssetMoveFlowResponse> {
            logger.info("Start AssetMoveSubFlow: Asset Batch size ${assetInputs.size}")
            val startTimeStamp = LocalDateTime.now()
            val ncr: Party = ourIdentity
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!
            val inputAssetStateRefs = mutableListOf<StateAndRef<AssetState>>()
            val outputAssetStates = mutableListOf<AssetState>()
            val outAssetsResponseMap = mutableMapOf<String, SingleAssetMoveFlowResponse>()

            assetInputs.forEach { (assetData, inputAssetStateAndRef) ->

                val inputAssetState = inputAssetStateAndRef.state.data

                var singleAssetResponse = SingleAssetMoveFlowResponse(
                    assetId = assetData.assetId!!,
                    itemInstanceNbr = assetData.itemInstanceNbr,
                    ledgerId = inputAssetState.linearId.id,
                    scanLatitude = assetData.scanLatitude,
                    scanLongitude = assetData.scanLongitude,
                    lastScannedTimeStamp = assetData.lastScannedTimeStamp
                )

                try {
                    val outputAssetState = prepareOutputAssetState(inputAssetState, assetData)
                    outputAssetStates.add(outputAssetState)
                    inputAssetStateRefs.add(inputAssetStateAndRef)

                } catch (e: Exception) {
                    singleAssetResponse = when (e) {
                        is NoStateUpdateException -> singleAssetResponse.copy(
                            status = AssetProcessingStatus(
                                code = StatusCode.NOTHING_TO_UPDATE.code,
                                msg = StatusCode.NOTHING_TO_UPDATE.resolveMessage(assetData.assetId.toString())
                            )
                        )
                        else -> singleAssetResponse.copy(
                            status = AssetProcessingStatus(
                                code = StatusCode.SOMETHING_WENT_WRONG.code,
                                msg = StatusCode.SOMETHING_WENT_WRONG.msg
                            )
                        )
                    }
                }

                outAssetsResponseMap[inputAssetState.itemInstanceNbr] = singleAssetResponse
            }

            if (outputAssetStates.isEmpty()) {
                logger.info("No output assets found for an update")
                return outAssetsResponseMap.values.toList()
            }

            logger.debug("(inputStates, outputStates): (${inputAssetStateRefs.size}, ${outputAssetStates.size})")
            // Obtain a reference from a notary we wish to use.
            val notary: Party = serviceHub.networkMapCache.notaryIdentities[0]
            val counterparty = ourIdentity.counterParty(ncr, client)

            lateinit var txBuilder: TransactionBuilder
            try {
                txBuilder =
                    TransactionBuilder(notary).addInputStates(inputAssetStateRefs).addOutputStates(outputAssetStates)
                        .addCommand(Command(AssetContract.Commands.Update(), listOf(ncr.owningKey)))
                txBuilder.verify(serviceHub)
            }
            catch (e: Exception) {
                outputAssetStates.forEach { assetState ->
                    val singleAssetResponse = outAssetsResponseMap[assetState.itemInstanceNbr]
                    if(singleAssetResponse != null){
                        outAssetsResponseMap[assetState.itemInstanceNbr] = singleAssetResponse.copy(
                            status = AssetProcessingStatus(
                                code = StatusCode.CONTRACT_VERIFICATION_FAILURE.code,
                                msg = "AssetContract verification failed",
                                e = e
                            )
                        )
                    }
                    logger.debug("AssetContract verification failed" + outputAssetStates.size)
                }
                return outAssetsResponseMap.values.toList()
            }

            // Signing the transaction ourselves.
            val signedTx = serviceHub.signInitialTransaction(txBuilder)
            val counterpartySession: FlowSession = initiateFlow(counterparty)
            // Finalising the transaction.
            val finalisedTx = subFlow(FinalityFlow(signedTx, listOf(counterpartySession)))
            finalisedTx.tx.outputsOfType<AssetState>().forEach { assetState ->
                val singleAssetResponse = outAssetsResponseMap[assetState.itemInstanceNbr]
                if(singleAssetResponse != null){
                    outAssetsResponseMap[assetState.itemInstanceNbr] = singleAssetResponse.copy(
                        assetStatus = AssetStatus.Updated,
                        status = AssetProcessingStatus(
                            code = StatusCode.SUCCESS.code,
                            msg = "Successfully finalized transaction"
                        )
                    )
                }
            }
            val executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
            logger.info("UpdateAssetFlow completed, took $executionTime ms")
            return outAssetsResponseMap.values.toList()
        }

        private fun prepareOutputAssetState(inputAssetState: AssetState, assetData: AssetData): AssetState {
            logger.debug("Existing siteId ${inputAssetState.siteId}, New SiteId: ${assetData.siteId}")

            val locationUpdated =
                inputAssetState.siteId != assetData.siteId || inputAssetState.locationVerificationStatus != assetData.locationVerificationStatus ||
                        inputAssetState.suggestedSite != assetData.suggestedSite
            logger.debug("locationUpdated:$locationUpdated")

            if (!locationUpdated && !assetData.nullifySrRef) {
                logger.info("Exception nothing to update ...")
                throw NoStateUpdateException(
                    message = StatusCode.NOTHING_TO_UPDATE.resolveMessage("InstanceNbr: " + assetData.itemInstanceNbr + " ProductId: " + assetData.productId + " SerialNo: " + assetData.serialNbr)
                )
            }

            val srRef = if (assetData.appendSrRef) "${inputAssetState.srRef}, ${assetData.srRef}" else assetData.srRef
            var outputAssetState = inputAssetState.copy(
                status = AssetStatus.Updated,
                updatedAt = serviceHub.localDateTime(),
                actionOwner = ourIdentity,
                locationUpdated = locationUpdated,
                evolvedBy = assetData.evolvedBy,
                lastScannedTimeStamp = assetData.lastScannedTimeStamp,
                scanLatitude = assetData.scanLatitude,
                scanLongitude = assetData.scanLongitude,
                locationVerificationStatus = assetData.locationVerificationStatus,
                srRef = if(assetData.nullifySrRef) null else srRef,
                suggestedSite = assetData.suggestedSite
            )

            outputAssetState = if (inputAssetState.siteId != assetData.siteId) {
                outputAssetState.copy(
                    previousCustomerNbr = inputAssetState.customerId,
                    previousSiteNbr = inputAssetState.siteId,
                    siteId = assetData.siteId,
                    autoMoved = assetData.autoMoved
                )
            } else outputAssetState
            return outputAssetState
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