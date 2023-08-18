package com.r3.ncr.cordapp.flows

import com.r3.ncr.cordapp.AssetDataBuilder
import com.r3.ncr.cordapp.flows.asset.ProposeAssetIssuanceFlow
import com.r3.ncr.cordapp.states.asset.AssetIdentifier
import java.util.concurrent.Future
import kotlin.test.assertEquals
import org.junit.Test

class ProposeAssetIssuanceFlowTests : NetworkSetup() {

    @Test
    fun propose_asset_issuance_succeed() {
        val assetData = AssetDataBuilder().build()

        val future: Future<FlowResult<AssetIdentifier>> = ncrNode.startFlow(ProposeAssetIssuanceFlow.Initiator(assetData))
        network.runNetwork()

        assertEquals(StatusCode.SUCCESS.code, future.get().code)
    }



}

