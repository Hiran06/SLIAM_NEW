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

object UpdateAssetFlow {
    @InitiatingFlow
    @StartableByService
    class Initiator( private val assetInputs: List<Pair<AssetData, StateAndRef<AssetState>>>) :
        FlowLogic<List<SingleAssetFlowResponse>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): List<SingleAssetFlowResponse> {
            logger.info("Start UpdateAssetFlow ...Asset Batch size ${assetInputs.size}")
            val startTimeStamp = LocalDateTime.now()
            val ncr: Party = ourIdentity
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!
            val inputAssetStateRefs = mutableListOf<StateAndRef<AssetState>>()
            val outputAssetStates = mutableListOf<AssetState>()
            val outAssetsResponseMap = mutableMapOf<String, SingleAssetFlowResponse>()

            assetInputs.forEach { (assetData, inputAssetStateAndRef) ->

                val inputAssetState = inputAssetStateAndRef.state.data

                var singleAssetResponse = SingleAssetFlowResponse(
                    assetId = assetData.assetId!!,
                    itemInstanceNbr = assetData.itemInstanceNbr,
                    ledgerId = inputAssetState.linearId.id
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
            logger.debug("inputAssetState services ${inputAssetState.services.distinct()}")
            logger.debug("incoming services ${assetData.services.distinct()}")

            logger.debug("Existing siteId ${inputAssetState.siteId}, New SiteId: ${assetData.siteId}")
            // Creating the output.
            val locationUpdated =
                inputAssetState.siteId != assetData.siteId || inputAssetState.locationVerificationStatus != assetData.locationVerificationStatus
            logger.debug("locationUpdated:$locationUpdated")

            val contractUpdated =
                assetData.isContractUpdate && !(inputAssetState.contracts.distinct() equalsIgnoreOrder assetData.contracts.distinct())
            logger.debug("contractUpdated:$contractUpdated")

            val serviceUpdated =
                assetData.isServiceUpdate && !(inputAssetState.services.distinct() equalsIgnoreOrder assetData.services.distinct()) || (assetData.serviceReversalStateRef != null)
            logger.debug("serviceUpdated:$serviceUpdated")

            val ownerUpdated = assetData.customerId != inputAssetState.customerId
            logger.debug("Existing software Key ${inputAssetState.softwareKeyId}, New Software key: ${assetData.softwareKeyId}")
            val otherUpdated =
                assetData.softwareKeyId != inputAssetState.softwareKeyId || assetData.assetServiceStatus != inputAssetState.assetServiceStatus
                        || assetData.assetClass != inputAssetState.assetClass || assetData.productId != inputAssetState.productId
                        || assetData.serialNbr != inputAssetState.serialNbr || assetData.noAvailableContract != inputAssetState.noAvailableContract
                        || assetData.ibStatus != inputAssetState.ibStatus || assetData.serviceTag != inputAssetState.serviceTag
            logger.debug("otherUpdated:$otherUpdated")

            val suggestedServicesUpdated = assetData.isServiceUpdate &&
                    (!inputAssetState.addedServices.distinct().equalsIgnoreOrder(assetData.suggestedServicesToAdd?.distinct()?:emptyList() ) ||
                            !inputAssetState.removedServices?.distinct()
                            !!.equalsIgnoreOrder(assetData.suggestedServicesToRemove?.distinct()?:emptyList()))

            logger.debug("serviceUpdated flag :$serviceUpdated ,suggestedServicesUpdated flag: $suggestedServicesUpdated")
            if (!(locationUpdated || contractUpdated || serviceUpdated || ownerUpdated || otherUpdated || suggestedServicesUpdated)) {
                logger.info("Exception nothing to update ...")
                throw NoStateUpdateException(
                    message = StatusCode.NOTHING_TO_UPDATE.resolveMessage("InstanceNbr: " + assetData.itemInstanceNbr + " ProductId: " + assetData.productId + " SerialNo: " + assetData.serialNbr)
                )
            }

            var outputAssetState = inputAssetState.copy(
                status = AssetStatus.Updated,
                ibStatus = assetData.ibStatus,
                assetClass = inputAssetState.assetClass ?: assetData.assetClass,
                atDestination = assetData.atDestination,
                retired = assetData.retired,
                updatedAt = serviceHub.localDateTime(),
                actionOwner = ourIdentity,
                locationUpdated = locationUpdated,
                contractUpdated = contractUpdated,
                serviceUpdated = serviceUpdated,
                ownerUpdated = ownerUpdated,
                otherUpdated = otherUpdated,
                autoUpdated = assetData.autoUpdated,
                assetServiceStatus = assetData.assetServiceStatus,
                evolvedBy = assetData.evolvedBy,
                noAvailableContract = assetData.noAvailableContract,
                country = assetData.country,
                suggestedServicesUpdated = suggestedServicesUpdated,
                serviceTag = assetData.serviceTag,
                serviceTagUpdateRequestId = assetData.serviceTagUpdateRequestId?:inputAssetState.serviceTagUpdateRequestId
            )

            if(assetData.nullifyServiceTagUpdateRequestId){
                outputAssetState = outputAssetState.copy(
                    serviceTagUpdateRequestId = null
                )
            }

            if (ownerUpdated) {
                val updatedServices = if (assetData.isServiceUpdate) assetData.services.distinct() else emptyList()
                val contracts = if (assetData.isContractUpdate) assetData.contracts.distinct() else emptyList()

                outputAssetState = outputAssetState.copy(
                    customerId = assetData.customerId,
                    siteId = if (locationUpdated) assetData.siteId else null,
                    previousCustomerNbr = inputAssetState.customerId,
                    previousSiteNbr = inputAssetState.siteId,
                    services = updatedServices,
                    addedServices = emptyList(),
                    removedServices = emptyList(),
                    contracts = contracts,
                    locationVerificationStatus = AssetLocationVerificationStatus.UnVerified,
                    scanLatitude = null,
                    scanLongitude = null,
                    lastScannedTimeStamp = assetData.lastScannedTimeStamp,
                    autoMoved = false
                )
            } else {
                //On manual CFS upload for service/entitlement update
                if(!assetData.autoUpdated && assetData.isServiceUpdate) {
                    outputAssetState = outputAssetState.copy(
                        addedServices = emptyList(),
                        removedServices = emptyList()
                    )
                }

                if (locationUpdated) {
                    outputAssetState = outputAssetState.copy(
                        lastScannedTimeStamp = assetData.lastScannedTimeStamp,
                        scanLatitude = assetData.scanLatitude,
                        scanLongitude = assetData.scanLongitude,
                        locationVerificationStatus = assetData.locationVerificationStatus,
                    )
                    if(assetData.nullifySrRef) outputAssetState = outputAssetState.copy(srRef = null)

                    outputAssetState = if (inputAssetState.siteId != assetData.siteId) {
                        outputAssetState.copy(
                            previousCustomerNbr = inputAssetState.customerId,
                            previousSiteNbr = inputAssetState.siteId,
                            siteId = assetData.siteId,
                            autoMoved = assetData.autoMoved
                        )
                    } else outputAssetState
                }

                if (contractUpdated) {
                    logger.debug("Inside contractUpdated true ..")
                    logger.debug("asset autoUpdated flag => ${assetData.autoUpdated}")
                    logger.debug("asset CFS services => ${assetData.services}")
                    outputAssetState = outputAssetState.copy(
                        contracts = assetData.contracts.distinct(),
                        services = assetData.services.distinct()
                    )
                }

                if (serviceUpdated || suggestedServicesUpdated) {
                    logger.debug("Inside serviceUpdated true .. ")
                    logger.debug("autoUpdated flag  .. ${assetData.autoUpdated}")

                    val updatedOutputState = outputAssetState.copy(
                        services = assetData.services.distinct(),
                        addedServices = if (assetData.autoUpdated) assetData.suggestedServicesToAdd?.distinct()
                            ?: emptyList() else emptyList(),
                        removedServices = if (assetData.autoUpdated) assetData.suggestedServicesToRemove?.distinct()
                            ?: emptyList() else emptyList()
                    )

                    outputAssetState = updatedOutputState
                }
            }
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