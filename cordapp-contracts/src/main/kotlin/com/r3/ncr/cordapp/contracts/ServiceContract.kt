package com.r3.ncr.cordapp.contracts

import com.r3.ncr.cordapp.states.service.ServiceState
import net.corda.core.contracts.CommandData
import net.corda.core.contracts.Contract
import net.corda.core.contracts.requireThat
import net.corda.core.transactions.LedgerTransaction

class ServiceContract : Contract {

    companion object {
        const val ID = "com.r3.ncr.cordapp.contracts.ServiceContract"
    }

    interface Commands : CommandData {
        class Issue : Commands
        class Update : Commands
    }

    override fun verify(tx: LedgerTransaction) {

        for (command in tx.commands) {
            when (command.value) {

                is Commands.Issue -> {
                    requireThat {
                        "This transaction should not have any input ServiceState".using(
                            tx.inputsOfType<ServiceState>().isEmpty()
                        )
                        "This transaction should output at least one ServiceState".using(
                            tx.outputsOfType<ServiceState>().isNotEmpty()
                        )
                    }

                    tx.outputsOfType<ServiceState>().forEach { serviceState ->
                        requireThat {
                            "Contract identifier must not be blank".using(serviceState.contractIdentifier.isNotBlank())
                            "Service number must not be blank".using(serviceState.serviceNbr.isNotBlank())
                            "Serial number must not be blank".using(serviceState.serialNbr.isNotBlank())
                            "Unit price must not be negative".using(serviceState.unitPrice >= 0f)
                        }
                    }
                }

                is Commands.Update -> {
                    requireThat {
                        "This transaction should have at least one input ServiceState".using(
                            tx.inputsOfType<ServiceState>().isNotEmpty()
                        )
                        "This transaction should output at least one ServiceState".using(
                            tx.outputsOfType<ServiceState>().isNotEmpty()
                        )
                        "This transaction should have same input & output ServiceState size".using(
                            tx.inputsOfType<ServiceState>().size == tx.outputsOfType<ServiceState>().size
                        )
                    }

                    tx.outputsOfType<ServiceState>().forEach { serviceState ->
                        requireThat {
                            "Service number must not be blank".using(serviceState.serviceNbr.isNotBlank())
                            "Service start date must be before or equal to end date".using(
                                !serviceState.serviceStartDate.isAfter(serviceState.serviceEndDate)
                            )
                            "Unit price must not be negative".using(serviceState.unitPrice >= 0f)
                        }
                    }
                }
            }
        }
    }
}

