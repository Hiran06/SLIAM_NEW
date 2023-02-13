package com.r3.manawan.cordapp.util

import net.corda.core.identity.CordaX500Name

enum class Parties(val partyName: String) {
    manawan("Manawan"),
    INVESTOR("Investor"),
    ORIGINATOR("Originator");

    fun getX500Name() : CordaX500Name{
        return CordaX500Name(partyName, "Manawan", "DE")
    }

    fun getAccountName(acctName: String) : String {
        return partyName + ":" + acctName
    }
}