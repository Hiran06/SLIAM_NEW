package com.r3.ncr.cordapp.contracts

import com.r3.ncr.cordapp.states.contract.ContractState
import net.corda.core.contracts.CommandData
import net.corda.core.contracts.Contract
import net.corda.core.contracts.requireSingleCommand
import net.corda.core.contracts.requireThat
import net.corda.core.transactions.LedgerTransaction

class ContractContract : Contract {

    companion object {
        const val ID = "com.r3.ncr.cordapp.contracts.ContractContract"
    }

    interface Commands : CommandData {
        class Issue : Commands
        class Update : Commands
        class AutoUpdate : AssetContract.Commands
        class Delete : Commands

    }

    override fun verify(tx: LedgerTransaction) {

        when (tx.commands[0].value) {
            is ContractContract.Commands.Issue -> {
                val inputContractState: ContractState = tx.inputsOfType<ContractState>()[0]
                val outputContractState: ContractState = tx.outputsOfType<ContractState>()[0]

                requireThat {
                    "This transaction should have no input states".using(tx.inputs.isEmpty())
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one ContractState".using(tx.outputsOfType<ContractState>().size == 1)
                }
            }

            is ContractContract.Commands.Update -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input ContractState".using(tx.inputsOfType<ContractState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one ContractState".using(tx.outputsOfType<ContractState>().size == 1)
                }
            }

            is ContractContract.Commands.AutoUpdate -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input ContractState".using(tx.inputsOfType<ContractState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one ContractState".using(tx.outputsOfType<ContractState>().size == 1)
                }
            }

            is ContractContract.Commands.Delete -> {
                requireThat {
                    "This transaction should only input one state".using(tx.inputs.size == 1)
                    "This transaction should have one input ContractState".using(tx.inputsOfType<ContractState>().size == 1)
                    "This transaction should only output one state".using(tx.outputs.size == 1)
                    "This transaction should output one ContractState".using(tx.outputsOfType<ContractState>().size == 1)
                }
            }

        }

    }
}