package com.r3.ncr.cordapp.contracts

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
        class Initialized : Commands
        class Update : Commands

    }

    override fun verify(tx: LedgerTransaction) {

        when (tx.commands[0].value) {

            is Commands.Initialized -> {
                requireThat {
                    "This transaction should not have any input ContractState".using(tx.inputsOfType<ContractState>().isEmpty())
                    "This transaction should output one ContractState".using(tx.outputsOfType<ContractState>().size == 1)
                }
            }

            is Commands.Update -> {
                val outputState = tx.outputsOfType<ContractState>()[0]
                val inputState = tx.inputsOfType<ContractState>()[0]
                requireThat {
                    "This transaction should output one ContractState".using(tx.outputsOfType<ContractState>().size == 1)
                    "This transaction should have one input ContractState".using(tx.inputsOfType<ContractState>().size == 1)
                    "No Customer move allowed for the Contract".using(inputState.customerId == outputState.customerId)
                    "This transaction should have at-least one update".using(outputState.assetUpdated || outputState.statusUpdated || outputState.serviceUpdated)
                }
            }

        }

    }
}