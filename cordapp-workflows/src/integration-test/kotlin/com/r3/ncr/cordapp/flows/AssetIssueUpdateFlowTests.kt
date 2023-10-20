package com.r3.ncr.cordapp.flows

import com.r3.ncr.cordapp.AssetDataBuilder
import com.r3.ncr.cordapp.flows.asset.AssetIssueUpdateFlow
import com.r3.ncr.cordapp.states.asset.AssetState
import com.r3.ncr.cordapp.states.asset.SingleAssetFlowResponse
import net.corda.core.concurrent.CordaFuture
import java.util.concurrent.Future
import kotlin.test.assertEquals
import org.junit.Test

class AssetIssueUpdateFlowTests : NetworkSetup() {

    @Test
    fun automated_asset_issue_succeed() {
        val assetData = AssetDataBuilder().build()

        val future: CordaFuture<FlowResult<List<SingleAssetFlowResponse>>> = ncrNode.startFlow(AssetIssueUpdateFlow.Initiator(listOf(assetData)))
        network.runNetwork()

        assertEquals(StatusCode.SUCCESS.code, future.get().code)
    }

    

}

