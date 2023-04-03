package com.r3.ncr.cordapp.contracts

import com.r3.ncr.cordapp.states.asset.AssetProposalState
import com.r3.ncr.cordapp.states.contract.ContractProposalState
import com.r3.ncr.cordapp.states.contract.ContractState
import net.corda.core.contracts.CommandData
import net.corda.core.contracts.Contract
import net.corda.core.contracts.requireThat
import net.corda.core.transactions.LedgerTransaction

class ContractContract : Contract {

    companion object {
        const val ID = "com.r3.ncr.cordapp.contracts.ContractContract"
    }

    interface Commands : CommandData {
        class ProposeIssue : Commands
        class ProposeDelete : Commands
        class ProposeUpdate : Commands
        class AutoUpdate : Commands
        class Delete : Commands
        class Accept : Commands
        class Update : Commands
        class Reject : Commands
        class Repropose : Commands

    }

    override fun verify(tx: LedgerTransaction) {

        when (tx.commands[0].value) {
            is Commands.ProposeIssue -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.isEmpty())
                    "This transaction should have one input ContractProposalState".using(tx.inputsOfType<ContractProposalState>().isEmpty())
                    "This transaction should output two state".using(tx.outputs.size == 2)
                    "This transaction should output one ContractProposalState".using(tx.outputsOfType<ContractProposalState>().size == 1)
                    "This transaction should output one ContractState".using(tx.outputsOfType<ContractState>().size == 1)
                    "This transaction should have Customer for ContractProposalState".using(tx.outputsOfType<ContractProposalState>()[0].customerId != null)
                }
            }

            is Commands.ProposeUpdate -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input ContractState".using(tx.inputsOfType<ContractState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one ContractState".using(tx.outputsOfType<ContractState>().size == 1)
                }
            }

            is Commands.Accept -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input ContractProposalState".using(tx.inputsOfType<ContractProposalState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one ContractProposalState".using(tx.outputsOfType<ContractProposalState>().size == 1)
                }
            }

            is Commands.Reject -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input ContractProposalState".using(tx.inputsOfType<ContractProposalState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one ContractProposalState".using(tx.outputsOfType<ContractProposalState>().size == 1)
                }
            }

            is Commands.AutoUpdate -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input ContractState".using(tx.inputsOfType<ContractState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one ContractState".using(tx.outputsOfType<ContractState>().size == 1)
                }
            }

            is Commands.Delete -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input ContractState".using(tx.inputsOfType<ContractState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one ContractState".using(tx.outputsOfType<ContractState>().size == 1)
                }
            }

            is Commands.ProposeDelete -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input ContractState".using(tx.inputsOfType<ContractState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one ContractState".using(tx.outputsOfType<ContractState>().size == 1)
                }
            }

            is Commands.Repropose -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input ContractProposalState".using(tx.inputsOfType<ContractProposalState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one ContractProposalState".using(tx.outputsOfType<ContractProposalState>().size == 1)
                }
            }

        }

    }
}