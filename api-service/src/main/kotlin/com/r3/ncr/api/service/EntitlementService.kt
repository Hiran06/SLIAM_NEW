package com.r3.ncr.api.service

import com.r3.ncr.api.dto.toServiceData
import com.r3.ncr.api.extensions.isNullOrEmpty
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.repository.EntitlementRepository
import com.r3.ncr.api.service.AssetServiceImpl.Companion.logger
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.query.AssetQueryFlows
import com.r3.ncr.cordapp.flows.query.ServiceQueryFlows
import com.r3.ncr.cordapp.flows.service.ServiceIssueUpdateFlow
import com.r3.ncr.cordapp.flows.service.ServicesAutomationUpdateFlow
import com.r3.ncr.cordapp.states.asset.AssetState
import com.r3.ncr.cordapp.states.service.EntitlementWrapper
import com.r3.ncr.cordapp.states.service.ServiceIdentifier
import com.r3.ncr.cordapp.states.service.ServiceState
import com.r3.ncr.cordapp.states.service.SuggestedAction
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.messaging.FlowHandle
import net.corda.core.node.services.Vault
import net.corda.core.utilities.getOrThrow
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.time.Duration
import java.time.LocalDateTime

interface EntitlementService {

    fun getEntitlementById(serviceId: String): Entitlement
    fun listEntitlement(paramMap: Map<String, String>, pageable: Pageable): Page<Entitlement>
    fun listServicesForAssetFromLedger(serialNbr: String):List<ServiceState>
    fun onLedgerEntitlementCreateUpdate(entitlements: List<Entitlement>)

    fun onLedgerEntitlementSuggestionCreateUpdate(entitlements: List<EntitlementWrapper>): FlowResult<List<FlowResult<ServiceIdentifier>>>
}


open class EntitlementServiceImpl (
    private val entitlementRepository: EntitlementRepository,
    private val ncrRpcConnection: CordaRPCConnection
) : EntitlementService {

    override fun getEntitlementById(serviceId: String): Entitlement = entitlementRepository.findById(serviceId).get()

    override fun listEntitlement(paramMap: Map<String, String>, pageable: Pageable): Page<Entitlement> {
        return entitlementRepository.findAll(CriteriaSpecBuilderUtil.buildEntitlementSpecification(paramMap), pageable)
    }

    override fun listServicesForAssetFromLedger(serialNbr: String): List<ServiceState> {
        val flow: FlowHandle<FlowResult<Vault.Page<ServiceState>>> = ncrRpcConnection.proxy.startFlowDynamic(
            ServiceQueryFlows.ListServicesStatesForAsset::class.java, serialNbr
        )

        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code && flowResult.result != null) {
            flowResult.result!!.states.map { it.state.data }
        } else {
            throw DataIntegrityViolationException(
                "Reason: Code- " + flowResult.code + " Message- " + flowResult.msg, flowResult.e
            )
        }
    }

    override fun onLedgerEntitlementCreateUpdate(entitlements: List<Entitlement>) {
        try {
            logger.debug("Inside onLedgerEntitlementCreateUpdate()")
            val startTimeStamp = LocalDateTime.now()

            val serviceDataList = entitlements.map { it.toServiceData() }
            val flow: FlowHandle<FlowResult<List<ServiceIdentifier>>> =
                ncrRpcConnection.proxy.startFlowDynamic(
                    ServiceIssueUpdateFlow.Initiator::class.java,
                    serviceDataList
                )

            val flowResult = flow.returnValue.get()
            logger.debug("onLedgerEntitlementCreateUpdate Flow Completed")

            val serviceResponseList = flowResult.result
            if (!serviceResponseList.isNullOrEmpty()) {
                entitlementRepository.saveAll(entitlements)
                entitlementRepository.flush()

                val executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
                logger.debug("onLedgerEntitlementCreateUpdate() successful, took $executionTime ms")
            } else {
                logger.error("Something went wrong: ${flowResult.msg}")
            }
        }catch(e:Exception){
            e.printStackTrace()
            logger.error("Error while calling onLedgerEntitlementCreateUpdate: ${e.message}")
        }
    }

    override fun onLedgerEntitlementSuggestionCreateUpdate(entitlements: List<EntitlementWrapper>): FlowResult<List<FlowResult<ServiceIdentifier>>> {
        try {
            logger.debug("Inside onLedgerEntitlementSuggestionCreateUpdate()")
            val startTimeStamp = LocalDateTime.now()

            val flow: FlowHandle<FlowResult<List<FlowResult<ServiceIdentifier>>>> =
                ncrRpcConnection.proxy.startFlowDynamic(
                    ServicesAutomationUpdateFlow.Initiator::class.java,
                    entitlements
                )

            val flowResult = flow.returnValue.get()
            logger.info("onLedgerEntitlementSuggestionCreateUpdate Flow Completed")

            val serviceResponseList = flowResult.result ?: emptyList()
            val failedRecordCount = serviceResponseList.count { it.code != 0 }
            if (flowResult.code == StatusCode.SUCCESS.code && failedRecordCount == 0) {
                val executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
                logger.debug("onLedgerEntitlementSuggestionCreateUpdate() successful, took $executionTime ms")
            } else {
                logger.info(
                    "onLedgerEntitlementSuggestionCreateUpdate returned failure details. " +
                        "code=${flowResult.code}, msg=${flowResult.msg}, error=${flowResult.e?.message}, " +
                        "recordCount=${serviceResponseList.size}, failedRecordCount=$failedRecordCount"
                )
            }
            return flowResult
        }catch(e:Exception){
            e.printStackTrace()
            logger.info("Error while calling onLedgerEntitlementSuggestionCreateUpdate: ${e.message}")
            return FlowResult.Error(
                statusCode = StatusCode.SOMETHING_WENT_WRONG,
                e = e,
                msg = e.message ?: "Unknown error while calling onLedgerEntitlementSuggestionCreateUpdate"
            )
        }
    }

}