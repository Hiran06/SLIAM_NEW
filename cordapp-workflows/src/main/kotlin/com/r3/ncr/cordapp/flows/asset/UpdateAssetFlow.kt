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
            val locationUpdated = inputAssetState.siteId != assetData.siteId

            val contractUpdated = assetData.isContractUpdate
                    && !(inputAssetState.contracts.distinct() equalsIgnoreOrder assetData.contracts.distinct())

            val serviceUpdated = assetData.isServiceUpdate
                    && !(inputAssetState.services.distinct() equalsIgnoreOrder assetData.services.distinct())
                    || (assetData.serviceReversalStateRef != null)

            val ownerUpdated = assetData.customerId != inputAssetState.customerId

            val otherUpdated = assetData.softwareKeyId != inputAssetState.softwareKeyId
                    || assetData.assetServiceStatus != inputAssetState.assetServiceStatus
                    || assetData.assetClass != inputAssetState.assetClass
                    || assetData.productId != inputAssetState.productId
                    || assetData.serialNbr != inputAssetState.serialNbr

            if (!(locationUpdated || contractUpdated || serviceUpdated || ownerUpdated || otherUpdated)) {
                return FlowResult.Error(
                    statusCode = StatusCode.NOTHING_TO_UPDATE,
                    result = inputAssetState,
                    msg = StatusCode.NOTHING_TO_UPDATE.resolveMessage("InstanceNbr: " + assetData.itemInstanceNbr + " ProductId: " + assetData.productId + " SerialNo: " + assetData.serialNbr)
                )
            }

            var outputAssetState = inputAssetState.copy(
                status = AssetStatus.Updated,
                serviceProviderId = assetData.serviceProviderId,
                assetClass = inputAssetState.assetClass ?: assetData.assetClass
                ?: inputAssetState.productId.split("-")[0],
                atDestination = assetData.atDestination,
                retired = assetData.retired,
                updatedAt = serviceHub.localDateTime(),
                actionOwner = ourIdentity,
                locationUpdated = locationUpdated,
                contractUpdated = contractUpdated,
                serviceUpdated = serviceUpdated,
                otherUpdated = otherUpdated,
                ownerUpdated = ownerUpdated,
                autoUpdated = assetData.autoUpdated,
                assetServiceStatus = assetData.assetServiceStatus,
                evolvedBy = assetData.evolvedBy
            )

            if(locationUpdated){
                outputAssetState = outputAssetState.copy(
                    autoMoved = assetData.autoMoved,
                    previousSiteNbr = inputAssetState.siteId,
                    siteId = assetData.siteId
                )
            }

            if (ownerUpdated) {
                val updatedServices = if (serviceUpdated) assetData.services.distinct() else emptyList()
                val contracts = if (contractUpdated) assetData.contracts.distinct() else emptyList()

                outputAssetState = outputAssetState.copy(
                    customerId = assetData.customerId,
                    previousCustomerNbr = inputAssetState.customerId,
                    previousSiteNbr = inputAssetState.siteId,
                    services = updatedServices,
                    addedServices = emptyList(),
                    removedServices = emptyList(),
                    contracts = contracts
                )
            } else {
                val updatedServices =
                    if (serviceUpdated) assetData.services.distinct() else inputAssetState.services.distinct()

                val addedServices = if (serviceUpdated) {
                    assetData.services.distinct() - inputAssetState.services.toSet()
                } else inputAssetState.addedServices

                val removedServices =
                    if (serviceUpdated) inputAssetState.services.distinct() - assetData.services.toSet() else inputAssetState.removedServices

                val contracts =
                    if (contractUpdated) assetData.contracts.distinct() else inputAssetState.contracts.distinct()

                outputAssetState = outputAssetState.copy(
                    siteId = if (locationUpdated) assetData.siteId else assetData.siteId,
                    previousSiteNbr = if (locationUpdated) inputAssetState.siteId else inputAssetState.previousSiteNbr,
                    services = updatedServices,
                    addedServices = addedServices,
                    removedServices = removedServices,
                    contracts = contracts
                )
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
