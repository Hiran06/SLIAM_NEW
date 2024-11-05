package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.addInputStates
import com.r3.ncr.cordapp.flows.addOutputStates
import com.r3.ncr.cordapp.flows.counterParty
import com.r3.ncr.cordapp.flows.equalsIgnoreOrder
import com.r3.ncr.cordapp.flows.localDateTime
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.asset.AssetData
import com.r3.ncr.cordapp.states.asset.AssetLocationVerificationStatus
import com.r3.ncr.cordapp.states.asset.AssetProcessingStatus
import com.r3.ncr.cordapp.states.asset.AssetState
import com.r3.ncr.cordapp.states.asset.AssetStatus
import com.r3.ncr.cordapp.states.asset.SingleAssetFlowResponse
import com.r3.ncr.cordapp.util.NoStateUpdateException
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.Command
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.CollectSignaturesFlow
import net.corda.core.flows.FinalityFlow
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.FlowSession
import net.corda.core.flows.InitiatedBy
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.ReceiveFinalityFlow
import net.corda.core.flows.SignTransactionFlow
import net.corda.core.flows.StartableByService
import net.corda.core.identity.Party
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker

object UpdateAssetFlow {
    @InitiatingFlow
    @StartableByService
    class Initiator(private val assetDataList: List<AssetData>) : FlowLogic<List<SingleAssetFlowResponse>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): List<SingleAssetFlowResponse> {
            logger.info("Initiating UpdateAssetFlow")
            val ncr: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!
            val repository = serviceHub.cordaService(LedgerRepository::class.java)
            val inputAssetStateRefs = mutableListOf<StateAndRef<AssetState>>()
            val outputAssetStates = mutableListOf<AssetState>()

            val outAssetsResponseMap = mutableMapOf<String, SingleAssetFlowResponse>()
            assetDataList.forEach { assetData ->
                val inputAssetStateAndRef = repository.findAssetStateAndRefByItemInstanceNbr(assetData.itemInstanceNbr)
                if (inputAssetStateAndRef != null) {
                    val inputAssetState = inputAssetStateAndRef.state.data
                    val isOpenProposal = repository.isPendingAssetProposalExist(assetData.assetId!!)

                    var singleAssetResponse = SingleAssetFlowResponse(
                        assetId = assetData.assetId!!,
                        itemInstanceNbr = assetData.itemInstanceNbr,
                        ledgerId = inputAssetState.linearId.id
                    )

                    if (isOpenProposal && assetData.retired) {
                        singleAssetResponse = singleAssetResponse.copy(
                            status = AssetProcessingStatus(
                                code = StatusCode.OPEN_PROPOSAL_EXIST.code,
                                msg = "Can not Retire. Open Proposal Exist for Asset ID: ${assetData.assetId}"
                            )
                        )
                    } else {
                        try {
                            val outputAsset = prepareOutputAssetState(inputAssetState, assetData)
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
            val counterpartySession: FlowSession = initiateFlow(counterparty)
            lateinit var txBuilder: TransactionBuilder
            try {
                txBuilder =
                    TransactionBuilder(notary).addInputStates(inputAssetStateRefs).addOutputStates(outputAssetStates)
                        .addCommand(Command(AssetContract.Commands.Update(), listOf(ncr.owningKey, client.owningKey)))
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
            val partStx = serviceHub.signInitialTransaction(txBuilder)

            val fullyStx = subFlow(CollectSignaturesFlow(partStx, listOf(counterpartySession)))

            // Finalising the transaction.
            val finalisedTx = subFlow(FinalityFlow(fullyStx, listOf(counterpartySession)))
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
            return outAssetsResponseMap.values.toList()
        }

        private fun prepareOutputAssetState(inputAssetState: AssetState, assetData: AssetData): AssetState {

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

            if (!(locationUpdated || contractUpdated || serviceUpdated || ownerUpdated || otherUpdated)) {
                throw NoStateUpdateException(
                    message = StatusCode.NOTHING_TO_UPDATE.resolveMessage("InstanceNbr: " + assetData.itemInstanceNbr + " ProductId: " + assetData.productId + " SerialNo: " + assetData.serialNbr)
                )
            }

            var outputAssetState = inputAssetState.copy(
                status = AssetStatus.Updated,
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
                country = assetData.country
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
                    outputAssetState = outputAssetState.copy(
                        contracts = assetData.contracts.distinct(),
                        services = assetData.services.distinct(),
                        addedServices = if(assetData.autoUpdated) assetData.services.distinct() else emptyList(),
                        removedServices = emptyList()
                    )
                }

                if (serviceUpdated) {
                    outputAssetState = outputAssetState.copy(
                        services = assetData.services.distinct()
                    )

                    outputAssetState = if (assetData.autoUpdated) {
                        outputAssetState.copy(
                            addedServices = assetData.services.distinct() - inputAssetState.services.toSet(),
                            removedServices = inputAssetState.services.distinct() - assetData.services.toSet()
                        )
                    } else {
                        outputAssetState.copy(
                            addedServices = emptyList(), removedServices = emptyList()
                        )
                    }

                }
            }
            return outputAssetState
        }
    }

    @InitiatedBy(Initiator::class)
    class Responder(val counterpartySession: FlowSession) : FlowLogic<Unit>() {
        @Suspendable
        override fun call() {
            val signTransactionFlow = object : SignTransactionFlow(counterpartySession) {
                override fun checkTransaction(stx: SignedTransaction) {

                }
            }

            val txId = subFlow(signTransactionFlow).id
            subFlow(ReceiveFinalityFlow(counterpartySession, txId))
        }
    }

}
