package com.r3.ncr.cordapp.util

import net.corda.core.identity.CordaX500Name

enum class Parties(val partyName: String) {
    NCR("NCR"),
    CUSTOMER("Customer");

    fun getX500Name() : CordaX500Name{
        return CordaX500Name(partyName, "NCR", "US")
    }

    fun getAccountName(acctName: String) : String {
        return "$partyName:$acctName"
    }
}