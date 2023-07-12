package com.r3.ncr.cordapp.flows

import com.r3.ncr.cordapp.ContractDataBuilder
import com.r3.ncr.cordapp.flows.contract.ContractIssueUpdateFlow
import com.r3.ncr.cordapp.states.contract.ContractIdentifier
import org.junit.Test
import java.util.concurrent.Future
import kotlin.test.assertEquals

class AutomatedContractIssueUpdateFlowTests : NetworkSetup() {

    @Test
    fun automated_contract_issue_succeed() {
        val contractData = ContractDataBuilder().build()

        val future: Future<FlowResult<ContractIdentifier>> = ncrNode.startFlow(ContractIssueUpdateFlow.Initiator(contractData))
        network.runNetwork()

        assertEquals(StatusCode.SUCCESS.code, future.get().code)
    }

}

