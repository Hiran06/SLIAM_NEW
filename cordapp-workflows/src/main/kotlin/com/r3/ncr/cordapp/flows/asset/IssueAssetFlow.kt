package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.addOutputStates
import com.r3.ncr.cordapp.flows.counterParty
import com.r3.ncr.cordapp.flows.localDateTime
import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import java.time.Duration
import java.time.LocalDateTime
import java.util.*

object IssueAssetFlow {
    @InitiatingFlow
    @StartableByService
    class Initiator(private val assetDataList: List<AssetData>) : FlowLogic<List<SingleAssetFlowResponse>>() {

        @Suspendable
        override fun call(): List<SingleAssetFlowResponse> {
            logger.info("Start IssueAssetFlow ..Assets batch size ${assetDataList.size}")
            val startTimeStamp = LocalDateTime.now()
            val notary = serviceHub.networkMapCache.notaryIdentities[0]
            val ncr: Party = ourIdentity
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            val outAssetsResponseMap = mutableMapOf<String, SingleAssetFlowResponse>()
            val outputAssets = mutableListOf<AssetState>()

            assetDataList.forEach { assetData ->
                var singleAssetResponse = SingleAssetFlowResponse(itemInstanceNbr = assetData.itemInstanceNbr)
                val assetId = UUID.randomUUID()
                //Building the output Asset state based on AssetData
                outputAssets.add(AssetState(
                    status = AssetStatus.Initialized,
                    ibStatus = assetData.ibStatus,
                    assetId = assetId,
                    itemInstanceNbr = assetData.itemInstanceNbr,
                    serviceTag = assetData.serviceTag,
                    productId = assetData.productId,
                    assetClass = assetData.assetClass,
                    serialNbr = assetData.serialNbr,
                    customerId = assetData.customerId,
                    country = assetData.country,
                    previousCustomerNbr = assetData.previousCustomerNbr,
                    previousSiteNbr = assetData.previousSiteNbr,
                    softwareKeyId = assetData.softwareKeyId,
                    siteId = assetData.siteId,
                    locationUpdated = true,
                    locationVerificationStatus = AssetLocationVerificationStatus.UnVerified,
                    atDestination = false,
                    retired = assetData.retired,
                    contractUpdated = false,
                    serviceUpdated = false,
                    ownerUpdated = false,
                    noAvailableContract = assetData.noAvailableContract,
                    actionOwner = ourIdentity,
                    updatedAt = serviceHub.localDateTime(),
                    services = assetData.services,
                    ncr = ncr,
                    client = client,
                    sourceField = assetData.sourceField)
                )
                outAssetsResponseMap[assetData.itemInstanceNbr] = singleAssetResponse
            }

            lateinit var txBuilder: TransactionBuilder
            try {
                txBuilder = TransactionBuilder(notary).addCommand(
                    AssetContract.Commands.Initialized(), listOf(ncr.owningKey)
                ).addOutputStates(outputAssets)
                txBuilder.verify(serviceHub)
            } catch (e: Exception) {
                outputAssets.forEach { assetState ->
                    val singleAssetResponse = outAssetsResponseMap[assetState.itemInstanceNbr]
                    if (singleAssetResponse != null) {
                        outAssetsResponseMap[assetState.itemInstanceNbr] =
                            singleAssetResponse.copy(status = AssetProcessingStatus(code = StatusCode.CONTRACT_VERIFICATION_FAILURE.code,
                                msg = "AssetContract verification failed",
                                e = e))
                    }
                }
                return outAssetsResponseMap.values.toList()
            }

            // Sign the transaction.
            val signedTx = serviceHub.signInitialTransaction(txBuilder)

            // Send the state to the counterparty, and receive it back with their signature.
            //val fullySignedTx = subFlow(CollectSignaturesFlow(partSignedTx, listOf(otherPartySession)))

            val otherPartySession: FlowSession = initiateFlow(ourIdentity.counterParty(ncr, client))
            // Notarise and record the transaction in both parties' vaults.
            val finalisedTx = subFlow(FinalityFlow(signedTx, listOf(otherPartySession)))
            finalisedTx.tx.outputsOfType<AssetState>().forEach { assetState ->
                val singleAssetResponse = outAssetsResponseMap[assetState.itemInstanceNbr]
                if (singleAssetResponse != null) {
                    outAssetsResponseMap[assetState.itemInstanceNbr] =
                        singleAssetResponse.copy(assetId = assetState.assetId,
                            ledgerId = assetState.linearId.id,
                            assetStatus = assetState.status,
                            status = AssetProcessingStatus(code = StatusCode.SUCCESS.code,
                                msg = "Successfully finalized transaction"))
                }
            }
            val executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
            logger.info("IssueAssetFlow completed, took $executionTime ms")
            return outAssetsResponseMap.values.toList()
        }
    }

    @InitiatedBy(Initiator::class)
    class Responder(val counterpartySession: FlowSession) : FlowLogic<SignedTransaction>() {
        @Suspendable
        override fun call(): SignedTransaction {
            logger.info("Running Flow: IssueAsset Responder Flow on $ourIdentity")
            return subFlow(ReceiveFinalityFlow(counterpartySession))
        }
    }

}