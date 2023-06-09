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
                    val assetState = tx.outputsOfType<AssetState>()[0]
                    requireThat {
                        "Asset State status should be Initialized".using(assetState.status == AssetStatus.Initialized)
                        "This transaction should output at-least one state".using(tx.outputs.isNotEmpty())
                        "This transaction should output one AssetState".using(tx.outputsOfType<AssetState>().size == 1)
                    }
                }

                is Commands.Update -> {
                    val assetInputState = tx.inputsOfType<AssetState>()[0]
                    val assetOutputState = tx.outputsOfType<AssetState>()[0]
                    requireThat {
                        "This transaction should have at-least one update".using(
                            assetOutputState.locationUpdated
                                    || assetOutputState.serviceUpdated || assetOutputState.contractUpdated || assetOutputState.ownerUpdated
                                    || assetInputState.softwareKeyId != assetOutputState.softwareKeyId
                                    || assetInputState.assetClass != assetOutputState.assetClass
                                    || assetInputState.assetServiceStatus != assetOutputState.assetServiceStatus
                        )
                        "Asset State status should be Updated".using(assetOutputState.status == AssetStatus.Updated)
                        "This transaction should have one input AssetState".using(tx.inputsOfType<AssetState>().size == 1)
                        "This transaction should output at-least one AssetState".using(tx.outputs.isNotEmpty())
                        "This transaction should output one AssetState".using(tx.outputsOfType<AssetState>().size == 1)
                    }
                }

            }
        }

    }
}
