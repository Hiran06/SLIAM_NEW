package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.asset.AssetData
import com.r3.ncr.cordapp.states.asset.AssetIdentifier
import com.r3.ncr.cordapp.states.asset.AssetState
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC
import net.corda.core.utilities.ProgressTracker

/**
 * This Flow to be called on Bulk ingestion of Asset for issuance, update or retirement
 * */
object AssetIssueUpdateFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(private val assetData: AssetData) : FlowLogic<FlowResult<AssetIdentifier>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<AssetIdentifier> {
            logger.info("Running AssetIssueUpdate Flow")
            val ledgerRepository: LedgerRepository = serviceHub.cordaService(LedgerRepository::class.java)

            val assetStateRef: StateAndRef<AssetState>? =
                ledgerRepository.findAssetStateAndRefByProductIdAndSerialNo(assetData.productId, assetData.serialNbr)
            val flowResult: FlowResult<AssetIdentifier> = if (assetStateRef != null) {
                subFlow(UpdateAssetFlow.Initiator(assetStateRef.state.data.assetId.toString(), assetData))
            } else {
                subFlow(IssueAssetFlow.Initiator(assetData))
            }
            return flowResult
        }

    }

}
