package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.localDateTime
import com.r3.ncr.cordapp.services.NcrRepository
import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.Command
import net.corda.core.contracts.StateAndRef
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.util.*

/**
 * Flow to re-propose the rejected Asset proposal after modification
 *
 * */
object ReProposeRejectedAssetProposalFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(val proposalId: String, val assetUpdateData: AssetUpdateData) : FlowLogic<FlowResult<UUID>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<UUID> {

            val ncrRepository = serviceHub.cordaService(NcrRepository::class.java)

            val inputAssetStateAndRef: StateAndRef<AssetState>? = ncrRepository.findStateAndRefByAssetId(assetUpdateData.assetId)
                ?: return FlowResult.Error(StatusCode.NO_SUCH_ASSET, null, assetUpdateData.assetId.toString())
            val inputAssetState = inputAssetStateAndRef?.state?.data
            if (inputAssetState?.customerId == null) {
                return FlowResult.Error(StatusCode.ASSET_WITHOUT_CUSTOMER, null, assetUpdateData.customerId.toString())
            }

            val inputProposalStateCriteria =
                QueryCriteria.LinearStateQueryCriteria(linearId = listOf(UniqueIdentifier.fromString(proposalId)))
            val inputProposalStateAndRef =
                serviceHub.vaultService.queryBy<AssetProposalState>(inputProposalStateCriteria).states.single()
            val inputProposalState = inputProposalStateAndRef.state.data

            val owner: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            val proposer = ourIdentity
            val proposee: Party = if (Parties.CLIENT.name == ourIdentity.name.organisation) {
                owner
            } else {
                client
            }

            // Creating the output.
            val outputProposalState = inputProposalState.copy(
                assetStateRef = inputAssetStateAndRef?.ref,
                status = AssetProposalStatus.Proposed,
                serviceProviderId = assetUpdateData.serviceProviderId,
                softwareKeyId = assetUpdateData.softwareKeyId,
                customerId = assetUpdateData.customerId,
                siteId = assetUpdateData.siteId,
                atDestination = assetUpdateData.atDestination,
                retired = assetUpdateData.retired,
                updatedAt = serviceHub.localDateTime(),
                services = assetUpdateData.services,
                contracts = assetUpdateData.contracts,
                proposer = proposer,
                proposee = proposee
            )

            // Creating the command.
            val commandType = AssetContract.Commands.Repropose()
            val command = Command(commandType, listOf(proposer.owningKey, proposee.owningKey))

            // Building the transaction.

            // Obtain a reference from a notary we wish to use.
            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            val txBuilder = TransactionBuilder(notary)
            txBuilder.addOutputState(outputProposalState, AssetContract.ID)
            txBuilder.addCommand(command)

            // Signing the transaction ourselves.
            val partStx = serviceHub.signInitialTransaction(txBuilder)

            // Gathering the counterparty's signature.
            val counterpartySession = initiateFlow(owner)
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
            val signTransactionFlow = object : SignTransactionFlow(counterpartySession) {
                override fun checkTransaction(stx: SignedTransaction) {
                    val ledgerTx = stx.toLedgerTransaction(serviceHub, false)
                    val proposee = ledgerTx.inputsOfType<AssetProposalState>().single().proposee
                    if (proposee != counterpartySession.counterparty) {
                        throw FlowException("Only the proposee can modify a proposal.")
                    }
                }
            }

            val txId = subFlow(signTransactionFlow).id
            return subFlow(ReceiveFinalityFlow(counterpartySession, txId))
        }
    }
}
