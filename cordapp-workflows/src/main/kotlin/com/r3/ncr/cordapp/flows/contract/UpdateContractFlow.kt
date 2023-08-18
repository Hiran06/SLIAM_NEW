package com.r3.ncr.cordapp.flows.contract

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.contracts.ContractContract
import com.r3.ncr.cordapp.flows.*
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.states.contract.*
import com.r3.ncr.cordapp.util.Parties
import net.corda.core.contracts.Command
import net.corda.core.flows.*
import net.corda.core.identity.Party
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import java.util.*

object UpdateContractFlow {
    @InitiatingFlow
    class Initiator(val contractId: String, private val contractData: ContractData) :
        FlowLogic<FlowResult<ContractIdentifier>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<ContractIdentifier> {
            logger.info("Initiated UpdateContract Flow")
            val repository = serviceHub.cordaService(LedgerRepository::class.java)

            val inputContractStateAndRef = repository.findStateAndRefByContractId(UUID.fromString(contractId))
                ?: return FlowResult.Error(
                    statusCode = StatusCode.NO_SUCH_CONTRACT,
                    msg = StatusCode.NO_SUCH_CONTRACT.resolveMessage(contractId)
                )
            val inputContractState = inputContractStateAndRef.state.data

            val ncr: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.NCR.getX500Name())!!
            val client: Party = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CLIENT.getX500Name())!!

            // Creating the output.
            val assetUpdated =
                !(inputContractState.assets.map { it.assetId + it.status }
                    .distinct() equalsIgnoreOrder contractData.assets.map { it.assetId + it.status }.distinct())
            val serviceUpdated =
                !(inputContractState.services.distinct() equalsIgnoreOrder contractData.services.distinct())

            val statusUpdated = contractData.status != inputContractState.status

            if (!(assetUpdated || serviceUpdated || statusUpdated)) {
                return FlowResult.Error(
                    statusCode = StatusCode.NOTHING_TO_UPDATE,
                    msg = StatusCode.NOTHING_TO_UPDATE.resolveMessage("ContractNbr-Modifier: " + inputContractState.contractNbr + '-' + inputContractState.contractModifier),
                    result = ContractIdentifier(
                        UUID.fromString(contractId),
                        inputContractState.linearId.id,
                        inputContractState.status
                    )
                )
            }

            val outputContractState = inputContractState.copy(
                status = contractData.status,
                assets = if (assetUpdated) contractData.assets.distinct() else inputContractState.assets.distinct(),
                services = if (serviceUpdated) contractData.services.distinct() else inputContractState.services.distinct(),
                addedServices = contractData.services.distinct() - inputContractState.services.toSet(),
                removedServices = inputContractState.services.distinct() - contractData.services.toSet(),
                actionOwner = ourIdentity,
                updatedAt = serviceHub.localDateTime(),
                evolvedBy = contractData.evolvedBy,
                serviceUpdated = serviceUpdated,
                assetUpdated = assetUpdated,
                autoUpdated = contractData.autoUpdated,
                statusUpdated = statusUpdated
            )

            val notary = serviceHub.networkMapCache.notaryIdentities[0]

            lateinit var txBuilder: TransactionBuilder
            try {
                txBuilder = TransactionBuilder(notary)
                    .addInputState(inputContractStateAndRef)
                    .addOutputState(outputContractState, ContractContract.ID)
                    .addCommand(Command(AssetContract.Commands.Update(), listOf(ncr.owningKey, client.owningKey)))
                txBuilder.verify(serviceHub)
            } catch (e: Exception) {
                return FlowResult.Error(
                    statusCode = StatusCode.CONTRACT_VERIFICATION_FAILURE,
                    e = e,
                    args = *arrayOf("ContractContract", "Update"),
                    result = ContractIdentifier(
                        UUID.fromString(contractId),
                        inputContractState.linearId.id,
                        outputContractState.status
                    )
                )
            }

            // Signing the transaction ourselves.
            val partStx = serviceHub.signInitialTransaction(txBuilder)

            // Gathering the counterparty's signature.
            val counterpartySession = initiateFlow(ourIdentity.counterParty(ncr, client))
            val fullyStx = subFlow(CollectSignaturesFlow(partStx, listOf(counterpartySession)))

            // Finalising the transaction.
            val finalisedTx = subFlow(FinalityFlow(fullyStx, listOf(counterpartySession)))
            val ledgerId = finalisedTx.tx.outputsOfType<ContractState>().single().linearId.id
            return FlowResult.Success(
                ContractIdentifier(
                    UUID.fromString(contractId),
                    ledgerId,
                    outputContractState.status
                )
            )
        }
    }

    @InitiatedBy(Initiator::class)
    class Responder(val counterpartySession: FlowSession) : FlowLogic<SignedTransaction>() {
        @Suspendable
        override fun call(): SignedTransaction {
            val signTransactionFlow = object : SignTransactionFlow(counterpartySession) {
                override fun checkTransaction(stx: SignedTransaction) {

                }
            }

            val txId = subFlow(signTransactionFlow).id

            return subFlow(ReceiveFinalityFlow(counterpartySession, txId))
        }
    }
}
