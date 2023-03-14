package com.r3.ncr.cordapp.util

import net.corda.core.identity.CordaX500Name

enum class Parties(val partyName: String) {
    NCR("NCR"),
    CLIENT("Client");

    fun getX500Name() : CordaX500Name{
        return CordaX500Name(partyName, NCR.partyName, "US")
    }

    fun getAccountName(acctName: String) : String {
        return "$partyName:$acctName"
    }
}