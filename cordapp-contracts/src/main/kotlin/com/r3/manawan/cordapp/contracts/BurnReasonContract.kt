package com.r3.manawan.cordapp.contracts

import com.r3.manawan.cordapp.states.BasisToken
import com.r3.manawan.cordapp.states.BurnReason
import net.corda.core.contracts.CommandData
import net.corda.core.contracts.Contract
import net.corda.core.contracts.requireSingleCommand
import net.corda.core.contracts.requireThat
import net.corda.core.transactions.LedgerTransaction

class BurnReasonContract : Contract {

    companion object {
        const val ID = "com.r3.manawan.cordapp.contracts.BurnReasonContract"
    }

    interface Commands : CommandData {
        class Issue : Commands
    }

    override fun verify(tx: LedgerTransaction) {
        val command = tx.commands.requireSingleCommand<Commands>()
        when (command.value) {
            is Commands.Issue -> {
                requireThat {
                    tx.requireZeroInputsOfType<BurnReason>()
                    tx.requireSingleOutputOfType<BurnReason>()
                    tx.requireSingleInputOfType<BasisToken>()
                }
            }
        }
    }
}