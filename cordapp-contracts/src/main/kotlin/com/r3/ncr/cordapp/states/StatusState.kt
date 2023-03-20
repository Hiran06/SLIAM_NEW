package com.r3.ncr.cordapp.states

import net.corda.core.serialization.CordaSerializable

interface StatusState {

    val status: Status?

}

/**
 * Statuses are defined as enum classes in the StatusState which should implement this Status interface.
 */
@CordaSerializable
interface Status