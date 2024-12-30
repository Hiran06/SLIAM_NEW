package com.r3.ncr.cordapp.contracts

import com.r3.ncr.cordapp.states.asset.AssetState
import com.r3.ncr.cordapp.states.asset.AssetStatus
import net.corda.core.contracts.CommandData
import net.corda.core.contracts.Contract
import net.corda.core.contracts.requireThat
import net.corda.core.transactions.LedgerTransaction

class AssetContract : Contract {

    companion object {
        const val ID = "com.r3.ncr.cordapp.contracts.AssetContract"
    }

    interface Commands : CommandData {
        class Initialized : Commands
        class Update : Commands

    }

    override fun verify(tx: LedgerTransaction) {
        for (command in tx.commands) {
            when (command.value) {

                is Commands.Initialized -> {
                    requireThat {
                        "This transaction should output at-least one state".using(tx.outputs.isNotEmpty())
                    }

                    tx.outputsOfType<AssetState>().forEach { assetOutputState ->
                        requireThat {
                            "Asset State status should be Initialized".using(assetOutputState.status == AssetStatus.Initialized)
                        }
                    }
                }

                is Commands.Update -> {
                    requireThat {
                        "This transaction should output at-least one AssetState".using(tx.outputs.isNotEmpty())
                        "This transaction should have same input & output AssetState size ".using(tx.inputsOfType<AssetState>().size == tx.outputsOfType<AssetState>().size)
                    }

                    tx.outputsOfType<AssetState>().forEach { assetOutputState ->
                        requireThat {
                            "This transaction should have at-least one update".using(
                                assetOutputState.locationUpdated || assetOutputState.serviceUpdated || assetOutputState.contractUpdated || assetOutputState.ownerUpdated || assetOutputState.otherUpdated || assetOutputState.suggestedServicesUpdated || assetOutputState.suggestedNACServicesUpdated
                            )
                            "Asset State status should be Updated".using(assetOutputState.status == AssetStatus.Updated)
                        }
                    }
                }
            }
        }

    }
}
