package com.r3.ncr.cordapp.flows

import com.r3.ncr.cordapp.AssetDataBuilder
import com.r3.ncr.cordapp.flows.asset.AssetIssueUpdateFlow
import com.r3.ncr.cordapp.states.asset.AssetIdentifier
import java.util.concurrent.Future
import kotlin.test.assertEquals
import org.junit.Test

class AssetIssueUpdateFlowTests : NetworkSetup() {

    @Test
    fun automated_asset_issue_succeed() {
        val assetData = AssetDataBuilder().build()

        val future: Future<FlowResult<AssetIdentifier>> = ncr.startFlow(AssetIssueUpdateFlow.Initiator(assetData))
        network.runNetwork()

        assertEquals(StatusCode.SUCCESS.code, future.get().code)
    }

    

}

