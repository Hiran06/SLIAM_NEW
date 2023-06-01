package com.r3.ncr.cordapp.contracts

import com.r3.ncr.cordapp.states.asset.*
import net.corda.core.contracts.CommandData
import net.corda.core.contracts.Contract
import net.corda.core.contracts.requireThat
import net.corda.core.transactions.LedgerTransaction

class AssetProposalContract : Contract {

    companion object {
        const val ID = "com.r3.ncr.cordapp.contracts.AssetProposalContract"
    }

    interface Commands : CommandData {
        class ProposeIssue : Commands
        class ProposeUpdate : Commands
        class ProposeRetire : Commands
        class Accept : Commands
        class Reject : Commands

    }

    override fun verify(tx: LedgerTransaction) {
        for (command in tx.commands){
            when (command.value) {
                is Commands.ProposeIssue -> {
                    requireThat {
                        "This transaction should not have any input state".using(tx.inputs.isEmpty())
                        "This transaction should not have any AssetProposalState".using(
                            tx.inputsOfType<AssetProposalState>().isEmpty()
                        )
                        "This transaction should output two state".using(tx.outputs.size == 2)
                        "This transaction should output one AssetProposalState".using(tx.outputsOfType<AssetProposalState>().size == 1)
                        "This transaction should output one AssetState".using(tx.outputsOfType<AssetState>().size == 1)
                        "This transaction should have status as Proposed".using(tx.outputsOfType<AssetProposalState>()[0].status == AssetProposalStatus.Proposed)
                    }
                }

                is Commands.ProposeUpdate -> {
                    val outputProposalAssetState: AssetProposalState = tx.outputsOfType<AssetProposalState>()[0]

                    requireThat {
                        "This transaction should have one input state".using(tx.inputs.size == 1)
                        "This transaction should have one input AssetState".using(tx.inputsOfType<AssetState>().size == 1)
                        "AssetProposalState should have Update Action".using(outputProposalAssetState.action == AssetProposalAction.UPDATE)
                        "This transaction should only output one state".using(tx.outputs.size == 2)
                        "This transaction should output one AssetProposalState".using(tx.outputsOfType<AssetProposalState>().size == 1)
                    }
                }

                is Commands.ProposeRetire -> {
                    val outputProposalAssetState: AssetProposalState = tx.outputsOfType<AssetProposalState>()[0]
                    requireThat {
                        "AssetProposalState should have Retire Action".using(outputProposalAssetState.action == AssetProposalAction.RETIRE)
                        "This transaction should have one input AssetState".using(tx.inputs.size == 1)
                        "This transaction should have one input AssetState".using(tx.inputsOfType<AssetState>().size == 1)
                        "This transaction should two output state".using(tx.outputs.size == 2)
                        "This transaction should output one AssetProposalState".using(tx.outputsOfType<AssetProposalState>().size == 1)
                        "This transaction should output one AssetState".using(tx.outputsOfType<AssetState>().size == 1)
                    }
                }

                is Commands.Accept -> {
                    requireThat {
                        "This transaction should have two input state".using(tx.inputs.size == 2)
                        "This transaction should have one input AssetProposalState".using(tx.inputsOfType<AssetProposalState>().size == 1)
                        "This transaction should have one input AssetState".using(tx.inputsOfType<AssetState>().size == 1)
                        "This transaction should only output two state".using(tx.outputs.size == 2)
                        "This transaction should output one AssetProposalState".using(tx.outputsOfType<AssetProposalState>().size == 1)
                        "This transaction should output one AssetState".using(tx.outputsOfType<AssetState>().size == 1)
                    }
                }

                is Commands.Reject -> {
                    requireThat {
                        "This transaction should only input one state".using(tx.inputs.isNotEmpty())
                        "This transaction should have one input AssetProposalState".using(tx.inputsOfType<AssetProposalState>().size == 1)
                        "This transaction should only output one state".using(tx.outputs.isNotEmpty())
                        "This transaction should output one AssetProposalState".using(tx.outputsOfType<AssetProposalState>().size == 1)
                    }
                }

            }
        }

    }
}
