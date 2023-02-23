package com.r3.ncr.cordapp.util

import net.corda.core.identity.CordaX500Name

enum class Parties(val partyName: String) {
    ncr("Ncr"),
    CUSTOMER("Customer");

    fun getX500Name() : CordaX500Name{
        return CordaX500Name(partyName, "Ncr", "US")
    }

    fun getAccountName(acctName: String) : String {
        return partyName + ":" + acctName
    }
}