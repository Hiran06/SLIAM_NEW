package com.r3.ncr.cordapp.contracts

import com.r3.ncr.cordapp.states.asset.*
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
        class Accept : Commands
        class Reject : Commands
        class Update : Commands
        class AutoAccept : Commands
        class Retire : Commands

    }

    override fun verify(tx: LedgerTransaction) {

        when (tx.commands[0].value) {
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
                    "AssetProposalState should have Update Action".using(outputProposalAssetState.action == AssetProposalAction.UPDATE)
                    "This transaction should have no input states".using(tx.inputs.isEmpty())
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetProposalState".using(tx.outputsOfType<AssetProposalState>().size == 1)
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
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input AssetProposalState".using(tx.inputsOfType<AssetProposalState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetProposalState".using(tx.outputsOfType<AssetProposalState>().size == 1)
                }
            }

            is Commands.ProposeRetire -> {
                val assetProposalState = tx.outputsOfType<AssetProposalState>()[0]
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input AssetProposalState".using(tx.inputsOfType<AssetProposalState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetProposalState".using(tx.outputsOfType<AssetProposalState>().size == 1)
                    "AssetProposalState should have Retire Action".using(assetProposalState.action == AssetProposalAction.RETIRE)
                }
            }

            is Commands.Update -> {
                val assetState = tx.outputsOfType<AssetState>()[0]
                requireThat {
                    "This transaction should have at-least oen update".using(assetState.locationUpdated
                            || assetState.serviceUpdated || assetState.contractUpdated || assetState.ownerUpdated)
                    "Asset State status should be Updated".using(assetState.status == AssetStatus.Updated)
                }
            }

            is Commands.AutoAccept -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input AssetState".using(tx.inputsOfType<AssetProposalState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetProposalState>().size == 1)
                }
            }

            is Commands.Retire -> {
                val assetState = tx.outputsOfType<AssetState>()[0]

                requireThat {
                    "Asset State status should be retired".using(assetState.status == AssetStatus.Retired)
                }
            }
        }

    }
}
