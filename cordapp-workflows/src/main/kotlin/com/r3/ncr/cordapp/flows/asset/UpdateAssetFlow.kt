package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.flows.*
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.Command
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.util.*

object UpdateAssetFlow {
    @InitiatingFlow
    class Initiator(val assetId: String, private val assetData: AssetData) : FlowLogic<FlowResult<AssetState>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<AssetState> {
            logger.info("Initiating UpdateAssetFlow")
            val repository = serviceHub.cordaService(LedgerRepository::class.java)

            val inputAssetStateAndRef =
                repository.findStateAndRefByAssetId(UUID.fromString(assetId)) ?: return FlowResult.Error(
                    statusCode = StatusCode.NO_SUCH_ASSET, msg = StatusCode.NO_SUCH_ASSET.resolveMessage(assetId)
                )
            val inputAssetState = inputAssetStateAndRef.state.data
            val isOpenProposal = repository.isPendingAssetProposalExist(UUID.fromString(assetId))

            if (isOpenProposal && assetData.retired) {
                return FlowResult.Error(
                    statusCode = StatusCode.OPEN_PROPOSAL_EXIST,
                    msg = "Can not Retire. Open Proposal Exist for Asset ID: $assetId"
                )
            }

            val ncr: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            // Creating the output.
            val locationUpdated =
                inputAssetState.siteId != assetData.siteId || inputAssetState.locationVerificationStatus != assetData.locationVerificationStatus

            val contractUpdated =
                assetData.isContractUpdate && !(inputAssetState.contracts.distinct() equalsIgnoreOrder assetData.contracts.distinct())

            val serviceUpdated =
                assetData.isServiceUpdate && !(inputAssetState.services.distinct() equalsIgnoreOrder assetData.services.distinct()) || (assetData.serviceReversalStateRef != null)

            val ownerUpdated = assetData.customerId != inputAssetState.customerId

            val otherUpdated =
                assetData.softwareKeyId != inputAssetState.softwareKeyId || assetData.assetServiceStatus != inputAssetState.assetServiceStatus || assetData.assetClass != inputAssetState.assetClass || assetData.productId != inputAssetState.productId || assetData.serialNbr != inputAssetState.serialNbr

            if (!(locationUpdated || contractUpdated || serviceUpdated || ownerUpdated || otherUpdated)) {
                return FlowResult.Error(
                    statusCode = StatusCode.NOTHING_TO_UPDATE,
                    result = inputAssetState,
                    msg = StatusCode.NOTHING_TO_UPDATE.resolveMessage("InstanceNbr: " + assetData.itemInstanceNbr + " ProductId: " + assetData.productId + " SerialNo: " + assetData.serialNbr)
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
                evolvedBy = assetData.evolvedBy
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

                if (contractUpdated) {
                    outputAssetState = outputAssetState.copy(
                        contracts = assetData.contracts.distinct(),
                        services = assetData.services.distinct(),
                        addedServices = emptyList(),
                        removedServices = emptyList()
                    )
                }
            }

            // Obtain a reference from a notary we wish to use.
            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            lateinit var txBuilder: TransactionBuilder
            try {
                txBuilder = TransactionBuilder(notary).addInputState(inputAssetStateAndRef)
                    .addOutputState(outputAssetState, AssetContract.ID)
                    .addCommand(Command(AssetContract.Commands.Update(), listOf(ncr.owningKey, client.owningKey)))
                txBuilder.verify(serviceHub)
            } catch (e: Exception) {
                return FlowResult.Error(
                    statusCode = StatusCode.CONTRACT_VERIFICATION_FAILURE,
                    e = e,
                    result = inputAssetState,
                    args = *arrayOf("AssetContract")
                )
            }

            // Signing the transaction ourselves.
            val partStx = serviceHub.signInitialTransaction(txBuilder)

            // Gathering the counter-party's signature.
            val counterparty = ourIdentity.counterParty(ncr, client)
            val counterpartySession = initiateFlow(counterparty)
            val fullyStx = subFlow(CollectSignaturesFlow(partStx, listOf(counterpartySession)))

            // Finalising the transaction.
            val finalisedTx = subFlow(FinalityFlow(fullyStx, listOf(counterpartySession)))
            return FlowResult.Success(finalisedTx.tx.outputsOfType<AssetState>().single())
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
