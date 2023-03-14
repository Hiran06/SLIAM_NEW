import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.states.asset.AssetData
import com.r3.ncr.cordapp.states.asset.AssetState
import com.r3.ncr.cordapp.states.asset.AssetStatus
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.contracts.requireThat
import net.corda.core.flows.*
import net.corda.core.identity.AbstractParty
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.util.*

object IssueAssetFlow {
    @InitiatingFlow
    @StartableByRPC
    class IssueAssetInitiator(private val assetData: AssetData) : FlowLogic<UniqueIdentifier>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): UniqueIdentifier {
            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            val owner: AbstractParty = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: AbstractParty = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            //Building the output Asset state based on AssetData
            val newAsset = AssetState(
                status = AssetStatus.INITIALIZED,
                productId = assetData.productId,
                serialNbr = assetData.serialNbr,
                assetOwner = assetData.owner,
                customerId = assetData.customerId,
                serviceProviderId = assetData.serviceProviderId,
                softwareKeyId = assetData.softwareKeyId,
                locationId = assetData.locationId,
                isLocationUpdate = assetData.isLocationUpdate,
                atDestination = assetData.atDestination,
                isRetired = assetData.isRetired,
                lastService = assetData.lastService,
                lastUpdate = assetData.lastUpdate,
                serviceIds = assetData.services,
                contractIds = assetData.contracts,
                owner = owner,
                client = client
            )

            //Compositing the transaction
            val txBuilder = TransactionBuilder(notary)
                .addOutputState(newAsset)
                .addCommand(
                    AssetContract.Commands.Issue(),
                    listOf(ourIdentity.owningKey, client.owningKey)
                )

            // Verify that the transaction is valid.
            txBuilder.verify(serviceHub)

            // Sign the transaction.
            val partSignedTx = serviceHub.signInitialTransaction(txBuilder)

            // Send the state to the counterparty, and receive it back with their signature.

            // Send the state to the counterparty, and receive it back with their signature.
            val otherPartySession = initiateFlow(client)
            val fullySignedTx = subFlow(
                CollectSignaturesFlow(partSignedTx, listOf(otherPartySession))
            )

            // Notarise and record the transaction in both parties' vaults.
            val finalisedTx = subFlow(FinalityFlow(fullySignedTx, listOf(otherPartySession)))

            return finalisedTx.tx.outputsOfType<AssetState>().single().linearId
        }
    }

    @InitiatedBy(IssueAssetInitiator::class)
    class IssueAssetResponder(val counterpartySession: FlowSession) : FlowLogic<SignedTransaction>() {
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