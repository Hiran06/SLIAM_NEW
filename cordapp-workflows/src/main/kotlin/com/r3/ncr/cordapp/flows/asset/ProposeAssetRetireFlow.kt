package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.localDateTime
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.asset.AssetProposalAction
import com.r3.ncr.cordapp.states.asset.AssetProposalState
import com.r3.ncr.cordapp.states.asset.AssetProposalStatus
import com.r3.ncr.cordapp.states.asset.AssetState
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.requireThat
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.util.*

/**
 * Flow to propose the retirement of an Asset which require approval from the counterparty
 * On Acceptance of the Proposal by counterparty, Asset status would be marked as retired on the ledger
 * */
object ProposeAssetRetireFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(val assetId: String) : FlowLogic<FlowResult<UUID>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<UUID> {
            val repository = serviceHub.cordaService(LedgerRepository::class.java)

            val inputAssetStateAndRef = repository.findStateAndRefByAssetId(UUID.fromString(assetId))
                ?: return FlowResult.Error(StatusCode.NO_SUCH_ASSET, null, assetId)
            val inputAssetState = inputAssetStateAndRef.state.data
            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            val owner: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            val proposer = ourIdentity
            val proposee : Party = if(Parties.CLIENT.name == ourIdentity.name.organisation){ owner } else { client }

            // Creating the output.
            val outputProposalState = AssetProposalState(
                assetStateRef = inputAssetStateAndRef.ref,
                status = AssetProposalStatus.Proposed,
                assetId = inputAssetState.linearId.id,
                serviceProviderId = null,
                softwareKeyId = null,
                customerId = inputAssetState.customerId,
                siteId = null,
                atDestination = null,
                retired = null,
                services = emptyList(),
                contracts = emptyList(),
                owner = owner,
                client = client,
                proposer = proposer,
                proposee = proposee,
                actionOwner = ourIdentity.name.organisation,
                createdAt = serviceHub.localDateTime(),
                updatedAt = serviceHub.localDateTime(),
                action = AssetProposalAction.RETIRE
            )

            //Compositing the transaction
            val txBuilder = TransactionBuilder(notary)
                .addOutputState(outputProposalState)
                .addCommand(AssetContract.Commands.ProposeRetire(), listOf(owner.owningKey, client.owningKey))

            // Verify that the transaction is valid.
            txBuilder.verify(serviceHub)

            // Sign the transaction.
            val partSignedTx = serviceHub.signInitialTransaction(txBuilder)

            // Send the state to the counterparty, and receive it back with their signature.
            val counterparty = if (ourIdentity == owner) client else owner
            val otherPartySession = initiateFlow(counterparty)
            val fullySignedTx = subFlow(CollectSignaturesFlow(partSignedTx, listOf(otherPartySession)))

            // Notarise and record the transaction in both parties' vaults.
            val finalisedTx = subFlow(FinalityFlow(fullySignedTx, listOf(otherPartySession)))

            return FlowResult.Success(finalisedTx.tx.outputsOfType<AssetState>().single().linearId.id)
        }
    }

    @InitiatedBy(Initiator::class)
    class Responder(val counterpartySession: FlowSession) : FlowLogic<SignedTransaction>() {
        @Suspendable
        override fun call(): SignedTransaction {
            val signTransactionFlow = object : SignTransactionFlow(counterpartySession) {
                override fun checkTransaction(stx: SignedTransaction) = requireThat {
                    //Addition checks
                }
            }
            val txId = subFlow(signTransactionFlow).id

            return subFlow(ReceiveFinalityFlow(counterpartySession, txId))
        }
    }

}