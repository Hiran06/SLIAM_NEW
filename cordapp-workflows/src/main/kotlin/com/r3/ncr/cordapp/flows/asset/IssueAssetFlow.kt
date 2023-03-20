/*

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.states.AssetData
import com.r3.ncr.cordapp.states.AssetState
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.contracts.requireThat
import net.corda.core.flows.*
import net.corda.core.identity.CordaX500Name
import net.corda.core.identity.Party
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import java.util.*

@InitiatingFlow
@StartableByRPC
class IssueAssetInitiator(val assetData: AssetData) :
    FlowLogic<SignedTransaction>() {

    @Suspendable
    override fun call(): SignedTransaction {

        val notary = serviceHub.networkMapCache.notaryIdentities[0] // METHOD 1
        //final Party notary = getServiceHub().getNetworkMapCache().getNotary(CordaX500Name.parse("O=Notary,L=London,C=GB")); // METHOD 2

        //Building the output Asset state based on AssetData
        val uniqueID = UniqueIdentifier()
        val newAsset = AssetState("", "")

        val customerParty: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CUSTOMER.getX500Name())!!

        //Compositing the transaction
        val txBuilder = TransactionBuilder(notary)
            .addOutputState(newAsset)
            .addCommand(
                AssetContract.Commands.Issue(),
                listOf(ourIdentity.owningKey, customerParty.owningKey)
            )

        // Verify that the transaction is valid.
        txBuilder.verify(serviceHub)

        // Sign the transaction.
        val partSignedTx = serviceHub.signInitialTransaction(txBuilder)

        // Send the state to the counterparty, and receive it back with their signature.

        // Send the state to the counterparty, and receive it back with their signature.
        val otherPartySession = initiateFlow(customerParty)
        val fullySignedTx = subFlow(
            CollectSignaturesFlow(partSignedTx, listOf(otherPartySession))
        )

        // Notarise and record the transaction in both parties' vaults.
        return subFlow(FinalityFlow(fullySignedTx, listOf(otherPartySession)))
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
        return subFlow(ReceiveFinalityFlow(counterpartySession, expectedTxId = txId))
    }
}

*/
