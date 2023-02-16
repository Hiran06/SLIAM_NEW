package com.r3.ncr.cordapp.flows.accounts

import co.paralleluniverse.fibers.Suspendable
import com.r3.corda.lib.accounts.contracts.states.AccountInfo
import com.r3.corda.lib.accounts.workflows.flows.AccountInfoByName
import com.r3.corda.lib.accounts.workflows.flows.CreateAccount
import com.r3.corda.lib.accounts.workflows.flows.ShareAccountInfo
import com.r3.ncr.cordapp.util.Parties
import java.util.UUID
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC
import net.corda.core.flows.StartableByService
import net.corda.core.identity.Party

@StartableByService
@StartableByRPC
@InitiatingFlow
class CreateNewManawanAccountFlow() : FlowLogic<UUID>() {

    @Suspendable
    override fun call(): UUID {
        val name = Parties.ncr.getAccountName(Parties.ncr.partyName)

        val investorParty: Party
        try {
            logger.info("Looking up Customer party")
            investorParty = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.CUSTOMER.getX500Name())!!
        } catch (e: Exception) {
            logger.error("Cannot find Customer party")
            throw e
        }
        // Check for account
        var account: StateAndRef<AccountInfo>? = subFlow(AccountInfoByName(name)).firstOrNull()
        if (account != null) {
            logger.info("Manawan account already exists")
        } else {
            logger.info("Creating Manawan account with name $name")
            account = subFlow(CreateAccount(name))
        }

        logger.info("Sharing account with Investor and Originator parties")
        subFlow(ShareAccountInfo(account, listOf(investorParty)))

        return account.state.data.identifier.id
    }
}

@StartableByRPC
@InitiatingFlow
class CreateNewInvestorAccountFlow(private val acctName: String) : FlowLogic<UUID>() {

    @Suspendable
    override fun call(): UUID {
        val name = Parties.CUSTOMER.getAccountName(acctName)

        // Check for account
        val account = subFlow(AccountInfoByName(name)).firstOrNull()
        if (account != null) {
            val id = account.state.data.identifier.id
            logger.info("Investor account already exists, returning $id")
            return id
        }

        val manawanParty: Party
        try {
            logger.info("Looking up Manawan party")
            manawanParty = serviceHub.identityService.wellKnownPartyFromX500Name(Parties.ncr.getX500Name())!!
        } catch (e: Exception) {
            logger.error("Cannot find Manawan party")
            throw e
        }

        logger.info("Creating investor account with name: " + name)
        val createdAccount = subFlow(CreateAccount(name))
        logger.info("Sharing investor account with Manawan party: $manawanParty")
        subFlow(ShareAccountInfo(createdAccount, listOf(manawanParty)))
        return createdAccount.state.data.identifier.id
    }
}

