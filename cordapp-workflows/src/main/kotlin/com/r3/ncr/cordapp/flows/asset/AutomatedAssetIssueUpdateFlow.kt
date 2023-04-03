package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.asset.subflow.AutomatedAssetIssueFlow
import com.r3.ncr.cordapp.flows.asset.subflow.AutomatedAssetUpdateFlow
import com.r3.ncr.cordapp.services.NcrRepository
import com.r3.ncr.cordapp.states.asset.*
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.*
import net.corda.core.utilities.ProgressTracker
import java.util.*
/**
 * This Flow to be called on Bulk ingestion of Asset for issuance, update or retirement
 * */
object AutomatedAssetIssueUpdateFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(private val assetData: AssetData) : FlowLogic<FlowResult<UUID>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<UUID> {
            logger.info("Running AutomatedAssetIssueUpdate Flow")
            val ncrRepository: NcrRepository = serviceHub.cordaService(NcrRepository::class.java)

            val assetStateRef : StateAndRef<AssetState>? = ncrRepository.findAssetStateAndRefByProductIdAndSerialNo(assetData.productId, assetData.serialNbr)
            val flowResult :FlowResult<UUID> = if(assetStateRef != null){
                subFlow(AutomatedAssetUpdateFlow.Initiator(assetStateRef.state.data.linearId.id.toString(), assetData))
            }else{
                subFlow(AutomatedAssetIssueFlow.Initiator(assetData))
            }
            return flowResult
        }

    }

}
