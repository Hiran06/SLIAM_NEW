package com.r3.ncr.cordapp.states

import net.corda.core.serialization.CordaSerializable

@CordaSerializable
enum class ServiceCategory(val description: String) {
    SERVICE("Service"),
    WARRANTY("Warranty"),
    atm_installation("ATM Installation"),
    atm_reloc("ATM Relocation"),
    cash_replenishment("Cash Replenishment"),
    repairs("ATM Repairs"),
    software_upgrade("Software Upgrade")
}