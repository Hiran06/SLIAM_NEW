package com.r3.ncr.api.service

import com.r3.ncr.api.dto.toServiceData
import com.r3.ncr.api.extensions.isNullOrEmpty
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.repository.EntitlementRepository
import com.r3.ncr.api.service.AssetServiceImpl.Companion.logger
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.service.ServiceIssueUpdateFlow
import com.r3.ncr.cordapp.flows.service.ServicesAutomationUpdateFlow
import com.r3.ncr.cordapp.states.service.EntitlementWrapper
import com.r3.ncr.cordapp.states.service.ServiceIdentifier
import com.r3.ncr.cordapp.states.service.SuggestedAction
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.messaging.FlowHandle
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.time.Duration
import java.time.LocalDateTime

interface EntitlementService {

    fun createEntitlement(entitlement: Entitlement): String
    fun getEntitlementById(serviceId: String): Entitlement
    fun listEntitlement(paramMap: Map<String, String>, pageable: Pageable): Page<Entitlement>
    fun deleteEntitlement(serviceId: String)
    fun updateEntitlement(
        entitlementId: String,
        modifiedEntitlement: Entitlement
    ): Entitlement
    fun onLedgerEntitlementCreateUpdate(entitlements: List<Entitlement>)

    fun onLedgerEntitlementSuggestionCreateUpdate(entitlements: List<EntitlementWrapper>)
}


open class EntitlementServiceImpl (
    private val entitlementRepository: EntitlementRepository,
    private val ncrRpcConnection: CordaRPCConnection
) : EntitlementService {

    override fun createEntitlement(entitlement: Entitlement): String {
        var savedEntitlement : Entitlement? = null
        var isPresent = false
        if(entitlement.serviceNbr != null){
            if(entitlement.assetId != null){
                isPresent = entitlementRepository.findOneByAssetAndServiceNbr(entitlement.assetId.id!!, entitlement.serviceNbr).isPresent
            }

            if(entitlement.contractId != null){
                //isPresent = entitlementRepository.findOneByContractAndServiceNbr(entitlement.contractId.id!!, entitlement.serviceNbr).isPresent
            }

            if(!isPresent){
                savedEntitlement = entitlementRepository.save(entitlement)
            }
        }

        return savedEntitlement?.id.toString()
    }

    override fun getEntitlementById(serviceId: String): Entitlement = entitlementRepository.findById(serviceId).get()

    override fun listEntitlement(paramMap: Map<String, String>, pageable: Pageable): Page<Entitlement> {
        return entitlementRepository.findAll(CriteriaSpecBuilderUtil.buildEntitlementSpecification(paramMap), pageable)
    }

    override fun updateEntitlement(
        entitlementId: String,
        modifiedEntitlement: Entitlement
    ): Entitlement {
        val service = entitlementRepository.getReferenceById(entitlementId)

        return entitlementRepository.save(
            service.copy(
                serviceCategory = modifiedEntitlement.serviceCategory?: service.serviceCategory,
                serviceNbr = modifiedEntitlement.serviceNbr?: service.serviceNbr,
                serviceDesc = modifiedEntitlement.serviceDesc?: service.serviceDesc,
                contractId = modifiedEntitlement.contractId?: service.contractId,
                assetId = modifiedEntitlement.assetId?: service.assetId,
                updatedBy = modifiedEntitlement.updatedBy,
                updatedAt = LocalDateTime.now()
            )
        )
    }

    override fun onLedgerEntitlementCreateUpdate(entitlements: List<Entitlement>) {
        try {
            logger.info("Inside onLedgerEntitlementCreateUpdate()")
            val startTimeStamp = LocalDateTime.now()

            val serviceDataList = entitlements.map { it.toServiceData() }
            val flow: FlowHandle<FlowResult<List<ServiceIdentifier>>> =
                ncrRpcConnection.proxy.startFlowDynamic(
                    ServiceIssueUpdateFlow.Initiator::class.java,
                    serviceDataList
                )

            val flowResult = flow.returnValue.get()
            logger.info("onLedgerEntitlementCreateUpdate Flow Completed")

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

    override fun onLedgerEntitlementSuggestionCreateUpdate(entitlements: List<EntitlementWrapper>) {
        try {
            logger.info("Inside onLedgerEntitlementSuggestionCreateUpdate()")
            val startTimeStamp = LocalDateTime.now()

            val flow: FlowHandle<FlowResult<List<ServiceIdentifier>>> =
                ncrRpcConnection.proxy.startFlowDynamic(
                    ServicesAutomationUpdateFlow.Initiator::class.java,
                    entitlements
                )

            val flowResult = flow.returnValue.get()
            logger.info("onLedgerEntitlementSuggestionCreateUpdate Flow Completed")

            val serviceResponseList = flowResult.result
            if (!serviceResponseList.isNullOrEmpty()) {
                val executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
                logger.debug("onLedgerEntitlementSuggestionCreateUpdate() successful, took $executionTime ms")
            } else {
                logger.error("Something went wrong Automation: ${flowResult.msg}")
            }
        }catch(e:Exception){
            e.printStackTrace()
            logger.error("Error while calling onLedgerEntitlementSuggestionCreateUpdate: ${e.message}")
        }
    }

    override fun deleteEntitlement(serviceId: String) {
        entitlementRepository.findById(serviceId).orElseThrow {
            error("Service Id:$serviceId  does not exist")
        }
        entitlementRepository.deleteAssetContractEntitlement(serviceId)
    }

}