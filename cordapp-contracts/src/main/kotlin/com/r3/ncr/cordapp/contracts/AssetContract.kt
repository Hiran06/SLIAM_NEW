package com.r3.ncr.cordapp.contracts

import com.r3.ncr.cordapp.states.asset.AssetProposalState
import com.r3.ncr.cordapp.states.asset.AssetState
import net.corda.core.contracts.CommandData
import net.corda.core.contracts.Contract
import net.corda.core.contracts.requireThat
import net.corda.core.transactions.LedgerTransaction

class AssetContract : Contract {

    companion object {
        const val ID = "com.r3.ncr.cordapp.contracts.AssetContract"
    }

    interface Commands : CommandData {
        class ProposeIssue : Commands
        class Initialized : Commands
        class ProposeUpdate : Commands
        class ProposeRetire : Commands
        class Repropose : Commands
        class Accept : Commands
        class Reject : Commands
        class Update : Commands
        class AutoUpdate : Commands
        class Retire : Commands

    }

    override fun verify(tx: LedgerTransaction) {

        when (tx.commands[0].value) {
            is Commands.ProposeIssue -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.isEmpty())
                    "This transaction should have one input AssetProposalState".using(
                        tx.inputsOfType<AssetProposalState>().isEmpty()
                    )
                    "This transaction should only output one state".using(tx.outputs.size == 2)
                    "This transaction should output one AssetProposalState".using(tx.outputsOfType<AssetProposalState>().size == 1)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetState>().size == 1)
                    "This transaction should have Customer for AssetProposalState".using(tx.outputsOfType<AssetProposalState>()[0].customerId != null)
                }
            }

            is Commands.ProposeUpdate -> {
                val outputProposalAssetState: AssetProposalState = tx.outputsOfType<AssetProposalState>()[0]

                requireThat {
                    "This transaction should have no input states".using(tx.inputs.isEmpty())
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetProposalState".using(tx.outputsOfType<AssetProposalState>().size == 1)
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

            is Commands.Repropose -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input AssetState".using(tx.inputsOfType<AssetProposalState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetProposalState".using(tx.outputsOfType<AssetProposalState>().size == 1)
                }
            }



            is Commands.ProposeRetire -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input AssetState".using(tx.inputsOfType<AssetProposalState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetProposalState>().size == 1)
                }
            }

            is Commands.Update -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input AssetState".using(tx.inputsOfType<AssetProposalState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetProposalState>().size == 1)
                }
            }

            is Commands.AutoUpdate -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input AssetState".using(tx.inputsOfType<AssetProposalState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetProposalState>().size == 1)
                }
            }

            is Commands.Retire -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input AssetState".using(tx.inputsOfType<AssetState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetState>().size == 1)
                }
            }

        }

    }
}
