import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.flows.localDate
import com.r3.ncr.cordapp.states.contract.ContractData
import com.r3.ncr.cordapp.states.contract.ContractState
import com.r3.ncr.cordapp.states.contract.ContractStatus
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.contracts.requireThat
import net.corda.core.flows.*
import net.corda.core.identity.AbstractParty
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.time.LocalDate
import java.util.*

object IssueContractFlow {
    @InitiatingFlow
    @StartableByRPC
    class IssueAssetInitiator(private val contractData: ContractData) : FlowLogic<UniqueIdentifier>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): UniqueIdentifier {
            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            val owner: AbstractParty = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: AbstractParty = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            //Building the output Contract state based on ContractData
            val newAsset = ContractState(
                status = ContractStatus.INITIALIZED,
                contractNbr = contractData.contractNbr,
                startDate = contractData.startDate,
                endDate = contractData.endDate,
                //contractAttachmentHash = contractData.contractAttachmentHash,
                lastUpdate = serviceHub.localDate(),
                isAssetUpdated = contractData.isAssetUpdated,
                isServiceUpdated = contractData.isServiceUpdated,
                isContractPeriodUpdated = contractData.isContractPeriodUpdated,
                services = contractData.services,
                assets = contractData.assets,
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

            return finalisedTx.tx.outputsOfType<ContractState>().single().linearId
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