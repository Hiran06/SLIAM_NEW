package com.r3.ncr.cordapp.services

import com.r3.ncr.cordapp.flows.asset.IssueAssetFlow
import com.r3.ncr.cordapp.flows.asset.UpdateAssetFlow
import com.r3.ncr.cordapp.states.asset.AssetData
import com.r3.ncr.cordapp.states.asset.SingleAssetFlowResponse
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.serialization.SingletonSerializeAsToken
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit


@CordaService
class AssetIssueUpdateService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun issueAssets( assets: kotlin.collections.List<AssetData>): List<SingleAssetFlowResponse>? {
        var taskExecutor: ExecutorService = Executors.newFixedThreadPool(8)
        var response: List<SingleAssetFlowResponse>? = null
        taskExecutor.execute {
            response = serviceHub.startFlow(IssueAssetFlow.Initiator(assets)).returnValue.get()
        }
        taskExecutor.shutdown()
        try {
            taskExecutor.awaitTermination(Long.MAX_VALUE, TimeUnit.NANOSECONDS);
        } catch ( e: InterruptedException) {
            println("Insert TaskExecutor Exception: $e")
        }
        println("V3 Insert Response Size : "+ response?.size)
        return response
    }

    fun updateAssets( assets: kotlin.collections.List<AssetData>): List<SingleAssetFlowResponse>? {
        var taskExecutor: ExecutorService = Executors.newFixedThreadPool(8)
        var response: List<SingleAssetFlowResponse>? = null

        val repository = serviceHub.cordaService(LedgerRepository::class.java)
        val statesMap = repository.findAssetStatesByItemInstanceNbrs(
            assets.map { it.itemInstanceNbr }
        )
        val inputs = assets.mapNotNull { asset ->
            statesMap[asset.itemInstanceNbr]?.let { stateAndRef ->
                asset.copy(assetId = stateAndRef.state.data.assetId) to stateAndRef
            }}

        taskExecutor.execute {
            response = serviceHub.startFlow(UpdateAssetFlow.Initiator(inputs)).returnValue.get()
        }
        taskExecutor.shutdown()
        try {
            taskExecutor.awaitTermination(Long.MAX_VALUE, TimeUnit.NANOSECONDS);
        } catch ( e: InterruptedException) {
            println("Insert TaskExecutor Exception: $e")
        }
        return response
    }
}