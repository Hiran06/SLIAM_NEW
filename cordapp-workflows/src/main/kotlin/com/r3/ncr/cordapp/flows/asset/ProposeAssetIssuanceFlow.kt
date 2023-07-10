package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetProposalContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.counterParty
import com.r3.ncr.cordapp.flows.localDateTime
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.StateAndRef
import net.corda.core.contracts.requireThat
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.util.*

/**
 * Flow to propose the issuance of an Asset which require approval from the counterparty.
 * On Acceptance of the Proposal by counterparty, Asset would be initialized on the ledger
 * */
object ProposeAssetIssuanceFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(private val assetData: AssetData) : FlowLogic<FlowResult<AssetIdentifier>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<AssetIdentifier> {
            logger.info("Running Flow: IssueAssetFlow on $ourIdentity")
            val ledgerRepository = serviceHub.cordaService(LedgerRepository::class.java)

            val assetStateRef: StateAndRef<AssetState>? =
                ledgerRepository.findAssetStateAndRefByItemInstanceNbr(assetData.itemInstanceNbr)
            if (assetStateRef != null) {
                return FlowResult.Error(
                    statusCode = StatusCode.DUPLICATE_ASSET,
                    args = *arrayOf("ASSET ID: " + assetStateRef.state.data.assetId.toString())
                )
            }

            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            val ncr: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!
            val assetId = UUID.randomUUID()
            //Building the output Asset state based on AssetData
            val outputAsset = AssetState(
                status = AssetStatus.PendingApproval,
                assetId = assetId,
                itemInstanceNbr = assetData.itemInstanceNbr,
                productId = assetData.productId,
                serialNbr = assetData.serialNbr,
                customerId = assetData.customerId,
                serviceProviderId = assetData.serviceProviderId,
                softwareKeyId = assetData.softwareKeyId,
                siteId = assetData.siteId,
                previousCustomerNbr = assetData.previousCustomerNbr,
                previousSiteNbr = assetData.previousSiteNbr,
                locationUpdated = false,
                atDestination = false,
                retired = assetData.retired,
                contractUpdated = false,
                serviceUpdated = false,
                ownerUpdated = false,
                actionOwner = ourIdentity,
                updatedAt = serviceHub.localDateTime(),
                evolvedBy = assetData.evolvedBy,
                services = assetData.services,
                contracts = assetData.contracts,
                ncr = ncr,
                client = client
            )

            val outputProposalState = AssetProposalState(
                assetStateRef = null,
                status = AssetProposalStatus.Proposed,
                assetId = assetId,
                serviceProviderId = assetData.serviceProviderId,
                softwareKeyId = assetData.softwareKeyId,
                customerId = assetData.customerId,
                siteId = assetData.siteId,
                atDestination = assetData.atDestination,
                retired = assetData.retired,
                services = assetData.services,
                contracts = assetData.contracts,
                proposer = ourIdentity,
                proposee = ourIdentity.counterParty(ncr, client),
                actionOwner = ourIdentity,
                createdAt = serviceHub.localDateTime(),
                updatedAt = serviceHub.localDateTime(),
                evolvedBy = assetData.evolvedBy,
                action = AssetProposalAction.ISSUE
            )

            lateinit var txBuilder: TransactionBuilder
            try {
                txBuilder = TransactionBuilder(notary)
                    .addCommand(AssetProposalContract.Commands.ProposeIssue(), listOf(ncr.owningKey, client.owningKey))
                    .addOutputState(outputProposalState)
                    .addOutputState(outputAsset)
                txBuilder.verify(serviceHub)
            } catch (e: Exception) {
                return FlowResult.Error(
                    statusCode = StatusCode.CONTRACT_VERIFICATION_FAILURE, e = e,
                    args = *arrayOf("AssetContract")
                )
            }

            // Sign the transaction.
            val partSignedTx = serviceHub.signInitialTransaction(txBuilder)

            // Send the state to the counterparty, and receive it back with their signature.
            val counterparty = ourIdentity.counterParty(ncr, client)
            val otherPartySession: FlowSession = initiateFlow(counterparty)

            val fullySignedTx = subFlow(CollectSignaturesFlow(partSignedTx, listOf(otherPartySession)))

            // Notarise and record the transaction in both parties' vaults.
            val finalisedTx = subFlow(FinalityFlow(fullySignedTx, listOf(otherPartySession)))
            val proposalId = finalisedTx.tx.outputsOfType<AssetProposalState>().single().linearId.id
            val outputAssetState = finalisedTx.tx.outputsOfType<AssetState>().single()
            return FlowResult.Success(
                AssetIdentifier(
                    assetId = outputAssetState.assetId,
                    ledgerId = outputAssetState.linearId.id,
                    status = outputAssetState.status,
                    contracts = outputAssetState.contracts,
                    proposalId = proposalId
                )
            )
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