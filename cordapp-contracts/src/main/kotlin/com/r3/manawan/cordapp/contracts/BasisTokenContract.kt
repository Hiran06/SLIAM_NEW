package com.r3.manawan.cordapp.contracts

import com.r3.manawan.cordapp.states.BasisToken
import net.corda.core.contracts.CommandData
import net.corda.core.contracts.Contract
import net.corda.core.contracts.requireThat
import net.corda.core.transactions.LedgerTransaction
import com.r3.manawan.cordapp.states.BasisTokenStatus

class BasisTokenContract : Contract {

    companion object {
        const val ID = "com.r3.manawan.cordapp.contracts.BasisTokenContract"
    }

    interface Commands : CommandData {
        class Issue : Commands
        class FillIntoManawanToken : Commands
        class PostUpdate : Commands
        class BurnToken : Commands
    }

    override fun verify(tx: LedgerTransaction) {
        val command: CommandData = tx.commands.get(0).value

        when {
            command is Commands.Issue -> {
                requireThat {
                    "This transaction should have no input states".using(tx.inputs.isEmpty())
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one BasisToken".using(tx.outputsOfType<BasisToken>().size == 1)
                }
            }
            command is Commands.FillIntoManawanToken -> {
                val inputBasisToken: BasisToken = tx.inputsOfType<BasisToken>().get(0)
                val outputBasisToken: BasisToken = tx.outputsOfType<BasisToken>().get(0)
                requireThat {
                    "This transaction should have one input states".using(tx.inputs.size == 1)
                    "This transaction should have one input BasisToken".using(tx.inputsOfType<BasisToken>().size == 1)
                    "This transaction should output one state".using(tx.outputs.size == 1)
                    "This transaction should output one BasisToken".using(tx.outputsOfType<BasisToken>().size == 1)
                    "The input and output BasisTokens should have the same id".using(inputBasisToken.id == outputBasisToken.id)
                    "The input BasisToken should have status CREATED".using(inputBasisToken.status == BasisTokenStatus.CREATED)
                    "The input BasisToken should have null manawanTokenId".using(inputBasisToken.manawanTokenId == null)
                    "The output BasisToken should have status MATCHED".using(outputBasisToken.status == BasisTokenStatus.FILLED_INTO_manawan_TOKEN)
                    "The output BasisToken should have non-null manawanTokenId".using(outputBasisToken.manawanTokenId != null)
                }
            }
            command is Commands.PostUpdate -> {
                val inputBasisToken: BasisToken = tx.inputsOfType<BasisToken>().get(0)
                val outputBasisToken: BasisToken = tx.outputsOfType<BasisToken>().get(0)
                requireThat {
                    "This transaction should have one input states".using(tx.inputs.size == 1)
                    "This transaction should have one input BasisToken".using(tx.inputsOfType<BasisToken>().size == 1)
                    "This transaction should output one state".using(tx.outputs.size == 1)
                    "This transaction should output one BasisToken".using(tx.outputsOfType<BasisToken>().size == 1)
                    "The input and output BasisTokens should have the same id".using(inputBasisToken.id == outputBasisToken.id)
                    "The input BasisToken should have status MATCHED".using(inputBasisToken.status == BasisTokenStatus.FILLED_INTO_manawan_TOKEN)
                    "The input BasisToken should have non-null manawanTokenId".using(outputBasisToken.manawanTokenId != null)
                    "The output BasisToken should have status MATCHED".using(outputBasisToken.status == BasisTokenStatus.FILLED_INTO_manawan_TOKEN)
                    "The output BasisToken should have non-null manawanTokenId".using(outputBasisToken.manawanTokenId != null)
                }
            }
            command is Commands.BurnToken  -> {
                requireThat {
                    tx.requireSingleInputOfType<BasisToken>()
                }
            }
        }
    }
}