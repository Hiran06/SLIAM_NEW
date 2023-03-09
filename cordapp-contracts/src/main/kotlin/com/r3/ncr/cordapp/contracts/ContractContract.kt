package com.r3.ncr.cordapp.contracts

import com.r3.ncr.cordapp.states.ContractState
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
        class Delete : Commands
        class Accept : Commands
        class Reject : Commands
        class UpdateService : Commands
        class UpdateAsset : Commands
        class UpdateContractPeriod : Commands
        class UpdateAttachment : Commands

    }

    override fun verify(tx: LedgerTransaction) {
        val command = tx.commands.requireSingleCommand<Commands>()
        when (command.value) {
            is Commands.UpdateContractPeriod -> {
                requireThat {
                    tx.requireZeroInputsOfType<ContractState>()
                    tx.requireSingleOutputOfType<ContractState>()
                }
            }
        }
    }
}