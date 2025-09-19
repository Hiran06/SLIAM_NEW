package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.flows.*
import com.r3.ncr.cordapp.services.LedgerRepository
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
    class Initiator(private val assetDataList: List<AssetData>) : FlowLogic<List<SingleAssetFlowResponse>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): List<SingleAssetFlowResponse> {
            logger.info("Running UpdateAssetFlow")
            val startTimeStamp = LocalDateTime.now()
            val ncr: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!
            val repository = serviceHub.cordaService(LedgerRepository::class.java)
            val inputAssetStateRefs = mutableListOf<StateAndRef<AssetState>>()
            val outputAssetStates = mutableListOf<AssetState>()

            val outAssetsResponseMap = mutableMapOf<String, SingleAssetFlowResponse>()
            assetDataList.forEach { assetData ->
                //Changed from assetId to  itemInstanceNbr column having index
                val inputAssetStateAndRef = repository.findAssetStateAndRefByItemInstanceNbr(assetData.itemInstanceNbr)
                if (inputAssetStateAndRef != null) {
                    val inputAssetState = inputAssetStateAndRef.state.data
                    //val isOpenProposal = repository.isPendingAssetProposalExist(assetData.assetId!!)

                    var singleAssetResponse = SingleAssetFlowResponse(
                        assetId = assetData.assetId!!,
                        itemInstanceNbr = assetData.itemInstanceNbr,
                        ledgerId = inputAssetState.linearId.id
                    )


                    try {
                        logger.info("before prepareOutputAssetState call .. ")
                        val outputAsset = prepareOutputAssetState(inputAssetState, assetData)
                        logger.info("Final outputAsset ADDED SERVICES :${outputAsset.addedServices}, REMOVED SERVICES: ${outputAsset.removedServices} ")
                        outputAssetStates.add(outputAsset)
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
                } else {
                    outAssetsResponseMap[assetData.itemInstanceNbr] = SingleAssetFlowResponse(
                        assetId = assetData.assetId!!,
                        itemInstanceNbr = assetData.itemInstanceNbr,
                        status = AssetProcessingStatus(
                            code = StatusCode.NO_SUCH_ASSET.code,
                            msg = StatusCode.NO_SUCH_ASSET.resolveMessage(assetData.assetId.toString())
                        )
                    )
                }
            }

            if (outputAssetStates.isEmpty()) {
                logger.info("No output assets found for an update")
                return outAssetsResponseMap.values.toList()
            }

            logger.info("On the way to add execute Transaction. (inputStates, outputStates): (${inputAssetStateRefs.size}, ${outputAssetStates.size})")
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
                    logger.info("Added response in CATCH of size | AssetContract verification failed" + outputAssetStates.size)
                }
                return outAssetsResponseMap.values.toList()
            }

            // Signing the transaction ourselves.
            val signedTx = serviceHub.signInitialTransaction(txBuilder)

            //val fullyStx = subFlow(CollectSignaturesFlow(partStx, listOf(counterpartySession)))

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
            logger.debug("UpdateAssetFlow completed, took $executionTime ms")
            return outAssetsResponseMap.values.toList()
        }

        private fun prepareOutputAssetState(inputAssetState: AssetState, assetData: AssetData): AssetState {
            logger.info("inputAssetState services ${inputAssetState.services.distinct()}")
            logger.info("incoming services ${assetData.services.distinct()}")

            // Creating the output.
            val locationUpdated =
                inputAssetState.siteId != assetData.siteId || inputAssetState.locationVerificationStatus != assetData.locationVerificationStatus

            val contractUpdated =
                assetData.isContractUpdate && !(inputAssetState.contracts.distinct() equalsIgnoreOrder assetData.contracts.distinct())

            val serviceUpdated =
                assetData.isServiceUpdate && !(inputAssetState.services.distinct() equalsIgnoreOrder assetData.services.distinct()) || (assetData.serviceReversalStateRef != null)

            val ownerUpdated = assetData.customerId != inputAssetState.customerId

            val otherUpdated =
                assetData.softwareKeyId != inputAssetState.softwareKeyId || assetData.assetServiceStatus != inputAssetState.assetServiceStatus
                        || assetData.assetClass != inputAssetState.assetClass || assetData.productId != inputAssetState.productId
                        || assetData.serialNbr != inputAssetState.serialNbr || assetData.noAvailableContract != inputAssetState.noAvailableContract

            val suggestedServicesUpdated = assetData.isServiceUpdate &&
                    (!inputAssetState.addedServices.distinct().equalsIgnoreOrder(assetData.suggestedServicesToAdd?.distinct()?:emptyList() ) ||
                            !inputAssetState.removedServices?.distinct()
                                !!.equalsIgnoreOrder(assetData.suggestedServicesToRemove?.distinct()?:emptyList()))

           // val suggestedNACServicesUpdated = assetData.isServiceUpdate && (!inputAssetState.suggestedNACServicesToAdd.distinct().equalsIgnoreOrder(assetData.suggestedNACServicesToAdd?.distinct()))

            logger.info("serviceUpdated flag :$serviceUpdated ,suggestedServicesUpdated flag: $suggestedServicesUpdated")
            if (!(locationUpdated || contractUpdated || serviceUpdated || ownerUpdated || otherUpdated || suggestedServicesUpdated)) {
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
                suggestedServicesUpdated = suggestedServicesUpdated
            )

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
                        locationVerificationStatus = assetData.locationVerificationStatus
                    )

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
                    logger.info("Inside contractUpdated true ..")
                    logger.info("asset autoUpdated flag => ${assetData.autoUpdated}")
                    logger.info("asset CFS services => ${assetData.services}")
                    outputAssetState = outputAssetState.copy(
                        contracts = assetData.contracts.distinct(),
                        services = assetData.services.distinct(),
                        //addedServices = if(assetData.autoUpdated) assetData.services.distinct() else emptyList(),
                        removedServices = emptyList()
                    )
                }

              /*  if (serviceUpdated) {
                    logger.info("Inside serviceUpdated true .. ")
                    logger.info("autoUpdated flag  .. ${assetData.autoUpdated}")
                    outputAssetState = outputAssetState.copy(
                        services = assetData.services.distinct()
                    )

                    outputAssetState = if (assetData.autoUpdated) {
                       *//* outputAssetState.copy(
                            addedServices = assetData.services.distinct() - inputAssetState.services.toSet(),
                            removedServices = inputAssetState.services.distinct() - assetData.services.toSet()
                        )*//*
                        outputAssetState.copy(
                            addedServices = assetData.suggestedServicesToAdd.distinct(),
                            removedServices = assetData.suggestedServicesToRemove.distinct()
                        )
                    } else {
                        outputAssetState.copy(
                            addedServices = emptyList(), removedServices = emptyList()
                        )
                    }

                }*/

                if (serviceUpdated || suggestedServicesUpdated) {
                    logger.info("Inside serviceUpdated true .. ")
                    logger.info("autoUpdated flag  .. ${assetData.autoUpdated}")

                    val updatedOutputState = outputAssetState.copy(
                        services = assetData.services.distinct(),
                        addedServices = if (assetData.autoUpdated) assetData.suggestedServicesToAdd?.distinct()?: emptyList() else emptyList(),
                        removedServices = if (assetData.autoUpdated) assetData.suggestedServicesToRemove?.distinct()?: emptyList() else emptyList()
                    )

                    outputAssetState = updatedOutputState
                }
                //Add suggested NAC services
            /*    if(suggestedNACServicesUpdated){
                    logger.info("Inside suggestedNACServicesUpdated true .. ")
                    val updatedOutputState = outputAssetState.copy(
                        suggestedNACServicesToAdd = assetData.suggestedNACServicesToAdd?.distinct()
                    )
                    outputAssetState = updatedOutputState
                }*/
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
