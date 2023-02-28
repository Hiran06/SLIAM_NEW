package com.r3.ncr.cordapp.states

import net.corda.core.identity.CordaX500Name
import net.corda.testing.core.TestIdentity

class ContractTest {

    private var customer = TestIdentity(CordaX500Name("Customer", "LA", "US"))
    private var owner = TestIdentity(CordaX500Name("Owner", "LA", "US"))

}