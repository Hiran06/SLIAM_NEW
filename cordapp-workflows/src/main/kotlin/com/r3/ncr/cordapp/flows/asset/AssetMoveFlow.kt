package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.asset.AssetData
import com.r3.ncr.cordapp.states.asset.SingleAssetMoveFlowResponse
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC

object AssetMoveFlow {
    private const val DEFAULT_CHUNK_SIZE = 50

    @InitiatingFlow
    @StartableByRPC
    class Initiator(
        private val assetDataList: List<List<AssetData>>,
        private val chunkSize: Int
    ) :
        FlowLogic<FlowResult<List<SingleAssetMoveFlowResponse>>>() {
        constructor(assetDataList: List<List<AssetData>>) : this(assetDataList, DEFAULT_CHUNK_SIZE)

        @Suspendable
        override fun call(): FlowResult<List<SingleAssetMoveFlowResponse>> {
            val ledgerRepository: LedgerRepository = serviceHub.cordaService(LedgerRepository::class.java)
            val assetFlowResponse = mutableListOf<SingleAssetMoveFlowResponse>()
            require(chunkSize > 0) { "chunkSize must be greater than 0" }
            logger.debug("Start Asset Move Flow")
            for (assets in assetDataList){
                val itemInstanceNbrs = assets.map { it.itemInstanceNbr }
                val existingStatesMap = ledgerRepository.findAssetStatesByItemInstanceNbrs(itemInstanceNbrs)

                val assetInputs = assets.mapNotNull { assetData ->
                    existingStatesMap[assetData.itemInstanceNbr]?.let { stateAndRef ->
                        assetData.copy(assetId = stateAndRef.state.data.assetId) to stateAndRef
                    }
                }
                assetInputs.chunked(chunkSize).forEach { chunk ->
                    logger.debug("Processing chunk of size ${chunk.size} (bucket size ${assetInputs.size})")
                    val response = subFlow(AssetMoveSubFlow.Initiator(chunk))
                    assetFlowResponse.addAll(response)
                }
            }
            return FlowResult.Success(assetFlowResponse)
        }
    }
}