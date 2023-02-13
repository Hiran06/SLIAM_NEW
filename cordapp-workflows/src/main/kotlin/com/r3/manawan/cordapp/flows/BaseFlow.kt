package com.r3.manawan.cordapp.flows

import co.paralleluniverse.fibers.Suspendable
import com.r3.corda.lib.accounts.contracts.states.AccountInfo
import com.r3.corda.lib.accounts.workflows.accountService
import com.r3.corda.lib.accounts.workflows.flows.RequestKeyForAccount
import net.corda.core.flows.FlowLogic
import net.corda.core.identity.AbstractParty
import java.util.UUID
import com.r3.manawan.cordapp.util.Parties

abstract class BaseInitiator<T> : FlowLogic<FlowResult<T>>() {

    @Suspendable
    fun lookupAccountAndParty(accountId: UUID) : Pair<AccountInfo, AbstractParty> {
        val accountInfo: AccountInfo = accountService.accountInfo(accountId)!!.state.data
        val party = subFlow(RequestKeyForAccount(accountInfo))
        return Pair(accountInfo, party)
    }

    @Suspendable
    fun lookupAccountAndParty(partyType: Parties, accountName: String) : Pair<AccountInfo, AbstractParty> {
        val accountInfo: AccountInfo = accountService.accountInfo(partyType.getAccountName(accountName)).first().state.data
        val party = subFlow(RequestKeyForAccount(accountInfo))
        return Pair(accountInfo, party)
    }

    @Suspendable
    fun lookupManawanAccountAndParty() : Pair<AccountInfo, AbstractParty> {
        return lookupAccountAndParty(Parties.manawan, Parties.manawan.partyName)
    }

    fun log(message: String) {
        logger.info("[${javaClass.simpleName}]: $message}")
    }
}