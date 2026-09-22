package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.asset.AssetData
import com.r3.ncr.cordapp.states.asset.AssetState
import com.r3.ncr.cordapp.states.asset.SingleAssetFlowResponse
import com.r3.ncr.cordapp.states.asset.SingleAssetMoveFlowResponse
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC

object AssetMoveFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(private val assetDataList: List<List<AssetData>>) :
        FlowLogic<FlowResult<List<SingleAssetMoveFlowResponse>>>() {

        @Suspendable
        override fun call(): FlowResult<List<SingleAssetMoveFlowResponse>> {
            val ledgerRepository: LedgerRepository = serviceHub.cordaService(LedgerRepository::class.java)
            val assetFlowResponse = mutableListOf<SingleAssetMoveFlowResponse>()
            logger.debug("Start Asset Move Flow")
            for (assets in assetDataList){

                val itemInstanceNbrs = assets.map { it.itemInstanceNbr }
                val assetInputs = mutableListOf<Pair<AssetData, StateAndRef<AssetState>>>()
                val existingStatesMap = ledgerRepository.findAssetStatesByItemInstanceNbrs(itemInstanceNbrs)

                assets.forEach { assetData ->
                    val stateAndRef = existingStatesMap[assetData.itemInstanceNbr]
                    if(stateAndRef!=null) {
                        val enrichedAssetData =
                            assetData.copy(assetId = stateAndRef.state.data.assetId)
                        assetInputs.add(enrichedAssetData to stateAndRef)
                    }
                }
                logger.debug("AssetInputs size =>${assetInputs.size}")
                val response = subFlow(AssetMoveSubFlow.Initiator(assetInputs))
                assetFlowResponse.addAll(response)
            }
            return FlowResult.Success(assetFlowResponse)

        }
    }
}