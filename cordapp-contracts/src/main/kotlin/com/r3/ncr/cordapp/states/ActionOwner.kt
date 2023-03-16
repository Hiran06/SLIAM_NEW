package com.r3.ncr.cordapp.states

import net.corda.core.serialization.CordaSerializable

@CordaSerializable
enum class ActionOwner() {
    NCR,
    Client;
}