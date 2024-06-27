package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.flows.*
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.StateAndRef
import net.corda.core.contracts.requireThat
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import java.util.*

object IssueAssetFlow {
    @InitiatingFlow
    @StartableByService
    class Initiator(private val assetDataList: List<AssetData>) : FlowLogic<List<SingleAssetFlowResponse>>() {

        @Suspendable
        override fun call(): List<SingleAssetFlowResponse> {
            logger.info("Running Flow: IssueAssetFlow on $ourIdentity")
            val ledgerRepository = serviceHub.cordaService(LedgerRepository::class.java)
            val notary = serviceHub.networkMapCache.notaryIdentities[0]
            val ncr: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            val outAssetsResponseMap = mutableMapOf<String, SingleAssetFlowResponse>()
            val outputAssets = mutableListOf<AssetState>()
            val otherPartySession: FlowSession = initiateFlow(ourIdentity.counterParty(ncr, client))

            assetDataList.forEach { assetData ->
                val assetStateRef: StateAndRef<AssetState>? =
                    ledgerRepository.findAssetStateAndRefByItemInstanceNbr(assetData.itemInstanceNbr)

                var singleAssetResponse = SingleAssetFlowResponse(
                    itemInstanceNbr = assetData.itemInstanceNbr
                )

                if (assetStateRef != null) {
                    singleAssetResponse = singleAssetResponse.copy(
                        status = AssetProcessingStatus(
                            code = StatusCode.DUPLICATE_ASSET.code,
                            msg = "Duplicate Asset for Asset ID: ${assetData.assetId} & ItemInstanceNbr: ${assetData.itemInstanceNbr}"
                        )
                    )
                } else {
                    val assetId = UUID.randomUUID()
                    //Building the output Asset state based on AssetData
                    outputAssets.add(
                        AssetState(
                            status = AssetStatus.Initialized,
                            assetId = assetId,
                            itemInstanceNbr = assetData.itemInstanceNbr,
                            productId = assetData.productId,
                            assetClass = assetData.assetClass,
                            serialNbr = assetData.serialNbr,
                            customerId = assetData.customerId,
                            country = assetData.country,
                            previousCustomerNbr = assetData.previousCustomerNbr,
                            previousSiteNbr = assetData.previousSiteNbr,
                            softwareKeyId = assetData.softwareKeyId,
                            siteId = assetData.siteId,
                            locationUpdated = false,
                            atDestination = false,
                            retired = assetData.retired,
                            contractUpdated = false,
                            serviceUpdated = false,
                            ownerUpdated = false,
                            noAvailableContract = assetData.noAvailableContract,
                            actionOwner = ourIdentity,
                            updatedAt = serviceHub.localDateTime(),
                            services = assetData.services,
                            contracts = assetData.contracts,
                            ncr = ncr,
                            client = client,
                            evolvedBy = assetData.evolvedBy
                        )
                    )
                }
                outAssetsResponseMap[assetData.itemInstanceNbr] = singleAssetResponse
            }

            lateinit var txBuilder: TransactionBuilder
            try {
                txBuilder = TransactionBuilder(notary).addCommand(
                    AssetContract.Commands.Initialized(), listOf(ncr.owningKey, client.owningKey)
                ).addOutputStates(outputAssets)
                txBuilder.verify(serviceHub)
            } catch (e: Exception) {
                outputAssets.forEach { assetState ->
                    val singleAssetResponse = outAssetsResponseMap[assetState.itemInstanceNbr]
                    if (singleAssetResponse != null) {
                        outAssetsResponseMap[assetState.itemInstanceNbr] = singleAssetResponse.copy(
                            status = AssetProcessingStatus(
                                code = StatusCode.CONTRACT_VERIFICATION_FAILURE.code,
                                msg = "AssetContract verification failed",
                                e = e
                            )
                        )
                    }
                }
                return outAssetsResponseMap.values.toList()
            }

            // Sign the transaction.
            val partSignedTx = serviceHub.signInitialTransaction(txBuilder)

            // Send the state to the counterparty, and receive it back with their signature.

            val fullySignedTx = subFlow(CollectSignaturesFlow(partSignedTx, listOf(otherPartySession)))

            // Notarise and record the transaction in both parties' vaults.
            val finalisedTx = subFlow(FinalityFlow(fullySignedTx, listOf(otherPartySession)))
            finalisedTx.tx.outputsOfType<AssetState>().forEach { assetState ->
                val singleAssetResponse = outAssetsResponseMap[assetState.itemInstanceNbr]
                if (singleAssetResponse != null) {
                    outAssetsResponseMap[assetState.itemInstanceNbr] = singleAssetResponse.copy(
                        assetId = assetState.assetId,
                        ledgerId = assetState.linearId.id,
                        assetStatus = assetState.status,
                        status = AssetProcessingStatus(
                            code = StatusCode.SUCCESS.code,
                            msg = "Successfully finalized transaction"
                        )
                    )
                }
            }
            return outAssetsResponseMap.values.toList()
        }
    }

    @InitiatedBy(Initiator::class)
    class Responder(val counterpartySession: FlowSession) : FlowLogic<SignedTransaction>() {
        @Suspendable
        override fun call(): SignedTransaction {
            logger.info("Running Flow: IssueAsset Responder Flow on $ourIdentity")
            val signTransactionFlow = object : SignTransactionFlow(counterpartySession) {
                override fun checkTransaction(stx: SignedTransaction) = requireThat {
                    //Addition checks
                }
            }
            subFlow(signTransactionFlow)
            return subFlow(ReceiveFinalityFlow(counterpartySession))
        }
    }

}