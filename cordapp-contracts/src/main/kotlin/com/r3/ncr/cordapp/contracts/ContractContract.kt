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
                    "This transaction should not have any input ContractState".using(
                        tx.inputsOfType<ContractState>().isEmpty()
                    )
                    "This transaction should output at least one ContractState".using(
                        tx.outputsOfType<ContractState>().isNotEmpty()
                    )
                }
            }

            is Commands.Update -> {
                requireThat {
                    "This transaction should output atleast one ContractState".using(
                        tx.outputsOfType<ContractState>().isNotEmpty()
                    )
                    "This transaction should have atleast one input ContractState".using(
                        tx.inputsOfType<ContractState>().isNotEmpty()
                    )
                }
            }

        }
    }
}