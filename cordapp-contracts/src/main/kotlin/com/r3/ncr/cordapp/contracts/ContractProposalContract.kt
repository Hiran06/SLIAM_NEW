package com.r3.ncr.cordapp.contracts

import com.r3.ncr.cordapp.states.asset.AssetState
import com.r3.ncr.cordapp.states.contract.ContractProposalState
import com.r3.ncr.cordapp.states.contract.ContractState
import net.corda.core.contracts.CommandData
import net.corda.core.contracts.Contract
import net.corda.core.contracts.requireThat
import net.corda.core.transactions.LedgerTransaction

class ContractProposalContract : Contract {

    companion object {
        const val ID = "com.r3.ncr.cordapp.contracts.ContractProposalContract"
    }

    interface Commands : CommandData {
        class Issue : ContractProposalContract.Commands
        class ProposeUpdate : ContractProposalContract.Commands
        class Accept : ContractProposalContract.Commands
        class AutoAccept : ContractProposalContract.Commands
        class Reject : ContractProposalContract.Commands
        class Repropose : ContractProposalContract.Commands
        class Delete : ContractProposalContract.Commands

    }

    override fun verify(tx: LedgerTransaction) {

        when (tx.commands[0].value) {
            is ContractProposalContract.Commands.Issue -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.isEmpty())
                    "This transaction should have one input ContractProposalState".using(tx.inputsOfType<ContractProposalState>().isEmpty())
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one ContractProposalState".using(tx.outputsOfType<ContractProposalState>().size == 1)
                    "This transaction should output one ContractState".using(tx.outputsOfType<ContractState>().size == 1)
                    "This transaction should have Customer for ContractProposalState".using(tx.outputsOfType<ContractProposalState>()[0].customerId != null)
                }
            }

            is ContractProposalContract.Commands.ProposeUpdate -> {
                val outputContractState: ContractProposalState = tx.outputsOfType<ContractProposalState>()[0]

                requireThat {
                    "This transaction should have no input states".using(tx.inputs.isEmpty())
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one ContractProposalState".using(tx.outputsOfType<ContractProposalState>().size == 1)
                }
            }

            is ContractProposalContract.Commands.Accept -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input ContractProposalState".using(tx.inputsOfType<ContractProposalState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one ContractProposalState".using(tx.outputsOfType<ContractProposalState>().size == 1)
                }
            }

            is ContractProposalContract.Commands.AutoAccept -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input ContractProposalState".using(tx.inputsOfType<ContractProposalState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one ContractProposalState".using(tx.outputsOfType<ContractProposalState>().size == 1)
                }
            }

            is ContractProposalContract.Commands.Reject -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input ContractProposalState".using(tx.inputsOfType<ContractProposalState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one ContractProposalState".using(tx.outputsOfType<ContractProposalState>().size == 1)
                }
            }

            is ContractProposalContract.Commands.Repropose -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input ContractProposalState".using(tx.inputsOfType<ContractProposalState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one ContractProposalState".using(tx.outputsOfType<ContractProposalState>().size == 1)
                }
            }

            is ContractProposalContract.Commands.Delete -> {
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