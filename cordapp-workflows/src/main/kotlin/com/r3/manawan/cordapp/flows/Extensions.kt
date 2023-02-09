package com.r3.manawan.cordapp.flows

import java.time.LocalDate
import net.corda.core.contracts.ContractState
import net.corda.core.contracts.StateAndRef
import net.corda.core.node.ServiceHub
import net.corda.core.transactions.TransactionBuilder

fun TransactionBuilder.addInputStates(states: Iterable<StateAndRef<ContractState>>): TransactionBuilder =
    apply { states.forEach { addInputState(it) } }

fun TransactionBuilder.addOutputStates(states: Iterable<ContractState>): TransactionBuilder =
    apply { states.forEach { addOutputState(it) } }

fun TransactionBuilder.addReferenceStates(states: Iterable<StateAndRef<ContractState>>) =
    apply { states.forEach { addReferenceState(it.referenced()) } }

fun ServiceHub.localDate(): LocalDate = clock.instant().atZone(clock.zone).toLocalDate()