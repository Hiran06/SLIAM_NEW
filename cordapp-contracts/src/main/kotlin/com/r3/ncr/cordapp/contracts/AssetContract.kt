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
        class Propose : Commands
        class UpdateLocation : Commands
        class UpdateContractDetails : Commands
        class UpdateClient : Commands
        class UpdateNcr : Commands
        class Retire: Commands
        class UpdateSoftware: Commands

    }

    override fun verify(tx: LedgerTransaction) {
        val command = tx.commands.requireSingleCommand<Commands>()
        when (command.value) {
            is Commands.UpdateContractDetails -> {
                requireThat {
                    tx.requireZeroInputsOfType<AssetState>()
                    tx.requireSingleOutputOfType<AssetState>()
                }
            }
        }
    }
}