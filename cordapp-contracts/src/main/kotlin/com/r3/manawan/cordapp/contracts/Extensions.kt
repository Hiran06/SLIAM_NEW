package com.r3.manawan.cordapp.contracts

import net.corda.core.contracts.ContractState
import net.corda.core.transactions.LedgerTransaction

inline fun <reified T : ContractState> LedgerTransaction.requireZeroInputsOfType() =
    require(inputsOfType<T>().isEmpty()) { "No ${T::class.simpleName} state should be consumed" }

inline fun <reified T : ContractState> LedgerTransaction.requireSingleInputOfType() =
    requireNotNull(inputsOfType<T>().singleOrNull()) { "Single ${T::class.simpleName} input state is required" }

inline fun <reified T : ContractState> LedgerTransaction.requireSingleOutputOfType() =
    requireNotNull(outputsOfType<T>().singleOrNull()) { "Single ${T::class.simpleName} output state is required" }

inline fun <reified T : ContractState> LedgerTransaction.requireSingleReferenceOfType() =
    requireNotNull(referenceInputsOfType<T>().singleOrNull()) { "Single ${T::class.simpleName} reference state is required" }

inline fun <reified T : ContractState> LedgerTransaction.requireReferencesOfType(): List<T> =
    referenceInputsOfType<T>().also { refs ->
        require(refs.isNotEmpty()) { "Reference inputs of type ${T::class.simpleName} are required" }
    }

inline fun <reified T : ContractState> LedgerTransaction.requireZeroReferencesOfType(): List<T> =
    referenceInputsOfType<T>().also { refs ->
        require(refs.isEmpty()) { "Reference inputs of type ${T::class.simpleName} should not be provided" }
    }