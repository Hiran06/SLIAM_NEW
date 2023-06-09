package com.r3.ncr.cordapp.flows

import java.time.LocalDate
import net.corda.core.contracts.ContractState
import net.corda.core.contracts.StateAndRef
import net.corda.core.identity.Party
import net.corda.core.node.ServiceHub
import net.corda.core.transactions.TransactionBuilder
import java.time.LocalDateTime

infix fun <T> List<T>.equalsIgnoreOrder(other: List<T>) = this.size == other.size && this.toSet() == other.toSet()

fun TransactionBuilder.addInputStates(states: Iterable<StateAndRef<ContractState>>): TransactionBuilder =
    apply { states.forEach { addInputState(it) } }

fun TransactionBuilder.addOutputStates(states: Iterable<ContractState>): TransactionBuilder =
    apply { states.forEach { addOutputState(it) } }

fun TransactionBuilder.addReferenceStates(states: Iterable<StateAndRef<ContractState>>) =
    apply { states.forEach { addReferenceState(it.referenced()) } }

fun ServiceHub.localDate(): LocalDate = clock.instant().atZone(clock.zone).toLocalDate()

fun ServiceHub.localDateTime(): LocalDateTime = clock.instant().atZone(clock.zone).toLocalDateTime()

private val trueValSet = setOf<String>("true", "yes", "1")
fun String.toBooleanVal(): Boolean {
    return this.toLowerCase() in trueValSet
}

fun Party.counterParty(ncr: Party, client: Party): Party = if (this == ncr) client else ncr