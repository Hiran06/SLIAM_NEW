package com.r3.ncr.cordapp.contracts

import com.r3.ncr.cordapp.states.asset.AssetProposalState
import com.r3.ncr.cordapp.states.asset.AssetState
import net.corda.core.contracts.CommandData
import net.corda.core.contracts.Contract
import net.corda.core.contracts.requireThat
import net.corda.core.transactions.LedgerTransaction

class AssetProposalContract : Contract {

    companion object {
        const val ID = "com.r3.ncr.cordapp.contracts.AssetProposalContract"
    }

    interface Commands : CommandData {
        class ProposeUpdate : Commands
        class Accept : Commands
        class AutoAccept : Commands

        class Reject : Commands
        class Repropose : Commands

    }

    override fun verify(tx: LedgerTransaction) {

        when (tx.commands[0].value) {
            is Commands.ProposeUpdate -> {
                val inputAssetState: AssetState = tx.inputsOfType<AssetState>()[0]
                val outputAssetState: AssetState = tx.outputsOfType<AssetState>()[0]

                requireThat {
                    "This transaction should have no input states".using(tx.inputs.isEmpty())
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetState>().size == 1)
                }
            }

            is Commands.Repropose -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input AssetState".using(tx.inputsOfType<AssetProposalState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetProposalState>().size == 1)
                }
            }

            is Commands.Accept -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 2)
                    "This transaction should have one input AssetState".using(tx.inputsOfType<AssetProposalState>().size == 1)
                    "This transaction should have one input AssetState".using(tx.inputsOfType<AssetState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 2)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetProposalState>().size == 1)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetState>().size == 1)
                }
            }

            is Commands.Reject -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input AssetState".using(tx.inputsOfType<AssetProposalState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetProposalState>().size == 1)
                }
            }

        }

    }
}
