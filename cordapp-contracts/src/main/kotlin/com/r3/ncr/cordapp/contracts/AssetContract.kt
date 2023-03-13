/*
package com.r3.ncr.cordapp.contracts

import com.r3.ncr.cordapp.states.AssetState
import net.corda.core.contracts.CommandData
import net.corda.core.contracts.Contract
import net.corda.core.contracts.requireSingleCommand
import net.corda.core.contracts.requireThat
import net.corda.core.transactions.LedgerTransaction

class AssetContract : Contract {

    companion object {
        const val ID = "com.r3.ncr.cordapp.contracts.AssetContract"
    }

    interface Commands : CommandData {
        class Issue : Commands
        class Delete : Commands
        class Accept : Commands
        class Reject : Commands
        class UpdateLocation : Commands
        class UpdateContractDetails : Commands
        class UpdateClient : Commands
        class UpdateNcr : Commands
        class Retire: Commands
        class UpdateSoftware: Commands

    }

    override fun verify(tx: LedgerTransaction) {
        val command: CommandData = tx.commands.get(0).value
        val inputAssetState: AssetState = tx.inputsOfType<AssetState>().get(0)
        val outputAssetState: AssetState = tx.outputsOfType<AssetState>().get(0)

        when (command) {
            is Commands.Issue -> {
                requireThat {
                    "This transaction should have no input states".using(tx.inputs.isEmpty())
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetState>().size == 1)
                }
            }

            is Commands.Delete -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input AssetState".using(tx.inputsOfType<AssetState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetState>().size == 1)
                }
            }

            is Commands.Accept -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input AssetState".using(tx.inputsOfType<AssetState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetState>().size == 1)
                }
            }

            is Commands.Reject -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input AssetState".using(tx.inputsOfType<AssetState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetState>().size == 1)
                }
            }

            is Commands.UpdateLocation -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input AssetState".using(tx.inputsOfType<AssetState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetState>().size == 1)
                }
            }

            is Commands.UpdateContractDetails -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input AssetState".using(tx.inputsOfType<AssetState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetState>().size == 1)
                }
            }

            is Commands.UpdateClient -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input AssetState".using(tx.inputsOfType<AssetState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetState>().size == 1)
                }
            }

            is Commands.UpdateNcr -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input AssetState".using(tx.inputsOfType<AssetState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetState>().size == 1)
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

            is Commands.UpdateSoftware -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input AssetState".using(tx.inputsOfType<AssetState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one AssetState".using(tx.outputsOfType<AssetState>().size == 1)
                }
            }
        }

    }
}*/
