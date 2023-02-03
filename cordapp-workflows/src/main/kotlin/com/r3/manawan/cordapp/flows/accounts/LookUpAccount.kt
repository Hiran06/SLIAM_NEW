package com.r3.manawan.cordapp.flows.accounts

import co.paralleluniverse.fibers.Suspendable
import com.r3.corda.lib.accounts.workflows.flows.AccountInfoByName
import com.r3.manawan.cordapp.util.Parties
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC
import java.util.*

@StartableByRPC
@InitiatingFlow
class LookUpManawanAccountFlow() : FlowLogic<UUID>() {

    @Suspendable
    override fun call(): UUID {
        val name = Parties.manawan.getAccountName("Manawan")
        logger.info("Finding Manawan account with name: " + name)
        val accounts = subFlow(AccountInfoByName(name))
        return accounts.first().state.data.identifier.id
    }
}

@StartableByRPC
@InitiatingFlow
class LookUpInvestorAccountFlow(private val acctName: String) : FlowLogic<UUID>() {

    @Suspendable
    override fun call(): UUID {
        val name = Parties.INVESTOR.getAccountName(acctName)
        logger.info("Finding Investor account with name: " + name)
        val accounts = subFlow(AccountInfoByName(name))
        return accounts.first().state.data.identifier.id
    }
}


@StartableByRPC
@InitiatingFlow
class LookUpOriginatorAccountFlow(private val acctName: String) : FlowLogic<UUID>() {

    @Suspendable
    override fun call(): UUID {
        val name = Parties.ORIGINATOR.getAccountName(acctName)
        logger.info("Finding Originator account with name: " + name)
        val accounts = subFlow(AccountInfoByName(name))
        return accounts.first().state.data.identifier.id
    }
}