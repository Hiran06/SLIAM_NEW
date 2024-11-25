package com.r3.ncr.cordapp.contracts

import net.corda.core.identity.CordaX500Name
import net.corda.testing.core.TestIdentity
import net.corda.testing.node.MockServices

class AssetContractTest {

    private val ledgerServices: MockServices = MockServices(listOf("com.r3.ncr.cordapp"))

    private var ncr = TestIdentity(CordaX500Name("NCR", "London", "GB"))
    private var client = TestIdentity(CordaX500Name("Client", "London", "GB"))

}