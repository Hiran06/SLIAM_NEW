package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.contracts.AssetProposalContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.counterParty
import com.r3.ncr.cordapp.flows.localDateTime
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.Command
import net.corda.core.contracts.StateAndRef
import net.corda.core.contracts.requireThat
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import net.corda.core.utilities.contextLogger
import java.util.*

/**
 * Flow to propose the update of an Asset such as allocation to New Customer, modify services, modify contracts, modify software keyId which require approval from the counterparty
 * On Acceptance of the update Proposal by counterparty, Asset would be marked as Updated on the ledger
 * */
object ProposeAssetUpdateFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(private val assetUpdateData: AssetUpdateData) : FlowLogic<FlowResult<UUID>>() {

        @Suspendable
        override fun call(): FlowResult<UUID> {
            logger.info("Initiating ProposeAssetUpdateFlow")
            val ledgerRepository = serviceHub.cordaService(LedgerRepository::class.java)

            val inputAssetStateAndRef: StateAndRef<AssetState> =
                ledgerRepository.findStateAndRefByAssetId(assetUpdateData.assetId)
                    ?: return FlowResult.Error(
                        statusCode = StatusCode.NO_SUCH_ASSET,
                        args = *arrayOf(assetUpdateData.assetId.toString())
                    )

            val inputAssetState = inputAssetStateAndRef.state.data
            if (inputAssetState.customerId == null) {
                return FlowResult.Error(
                    statusCode = StatusCode.ASSET_WITHOUT_CUSTOMER,
                    args = *arrayOf(assetUpdateData.customerId.toString())
                )
            }

            val ncr: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            val outputAssetState = inputAssetState.copy(
                status = AssetStatus.PendingApproval,
                updatedAt = serviceHub.localDateTime(),
                actionOwner = ourIdentity
            )

            // Creating the output.
            val updateProposalState = AssetProposalState(
                assetStateRef = inputAssetStateAndRef.ref,
                status = AssetProposalStatus.Proposed,
                assetId = assetUpdateData.assetId,
                serviceProviderId = assetUpdateData.serviceProviderId,
                softwareKeyId = assetUpdateData.softwareKeyId,
                customerId = assetUpdateData.customerId,
                siteId = assetUpdateData.siteId,
                atDestination = assetUpdateData.atDestination,
                retired = assetUpdateData.retired,
                services = assetUpdateData.services,
                contracts = assetUpdateData.contracts,
                proposer = ourIdentity,
                proposee = ourIdentity.counterParty(ncr, client),
                actionOwner = ourIdentity,
                createdAt = serviceHub.localDateTime(),
                updatedAt = serviceHub.localDateTime(),
                evolvedBy = assetUpdateData.evolvedBy,
                action = AssetProposalAction.UPDATE
            )

            // Obtain a reference from a notary we wish to use.
            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            // Building the transaction.
            val txBuilder = TransactionBuilder(notary)
            txBuilder.addInputState(inputAssetStateAndRef)
            txBuilder.addOutputState(outputAssetState, AssetContract.ID)
            txBuilder.addOutputState(updateProposalState, AssetProposalContract.ID)
            txBuilder.addCommand(
                Command(
                    AssetProposalContract.Commands.ProposeUpdate(),
                    listOf(ncr.owningKey, client.owningKey)
                )
            )

            // Signing the transaction ourselves.
            val partStx = serviceHub.signInitialTransaction(txBuilder)

            // Gathering the counterparty's signature.
            val counterparty = ourIdentity.counterParty(ncr, client)
            val counterpartySession = initiateFlow(counterparty)
            val fullyStx = subFlow(CollectSignaturesFlow(partStx, listOf(counterpartySession)))

            // Finalising the transaction.
            val finalisedTx = subFlow(FinalityFlow(fullyStx, listOf(counterpartySession)))
            return FlowResult.Success(finalisedTx.tx.outputsOfType<AssetProposalState>().single().linearId.id)
        }
    }

    @InitiatedBy(Initiator::class)
    class Responder(val counterpartySession: FlowSession) : FlowLogic<SignedTransaction>() {
        @Suspendable
        override fun call(): SignedTransaction {
            logger.info("Running Flow: Asset Update Propose Responder Flow on $ourIdentity")
            val signTransactionFlow = object : SignTransactionFlow(counterpartySession) {
                override fun checkTransaction(stx: SignedTransaction) = requireThat {

                }
            }
            subFlow(signTransactionFlow)
            return subFlow(ReceiveFinalityFlow(counterpartySession))
        }
    }

}
