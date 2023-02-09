package com.r3.manawan.api.service

import com.r3.manawan.api.model.Approval
import com.r3.manawan.api.model.Originator
import com.r3.manawan.api.model.enum.ApprovalStatus
import com.r3.manawan.api.repository.OriginatorRepository
import com.r3.manawan.cordapp.flows.accounts.CreateNewOriginatorAccountFlow
import com.r3.manawan.cordapp.flows.accounts.LookUpOriginatorAccountFlow
import java.util.UUID
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.messaging.FlowHandle
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service

interface OriginatorService {
    fun createOriginatorAccount(originator: Originator): UUID
    fun getOriginatorByName(originator: String): Originator
    fun getOriginatorById(originatorId: String): Originator
    fun listOriginatorsByState(state: String?, approvalStatus: ApprovalStatus?): List<Originator>
    fun updateOriginator(originatorId: String, originator: Originator): Originator
    fun deleteOriginator(originatorId: String)
    fun listUnapprovedOriginators(): List<Originator>
    fun approveOriginator(
        originatorId: String,
        approval: Approval,
        approvalStatus: ApprovalStatus = ApprovalStatus.Approved
    )
}

class OriginatorServiceImpl(private val conn: CordaRPCConnection, private val originatorRepository: OriginatorRepository) :
    OriginatorService {

    override fun createOriginatorAccount(originator: Originator): UUID {
        if (originatorRepository.findByOriginatorName(originator.originatorName).isPresent)
            throw DataIntegrityViolationException("Originator already exists with name ${originator.originatorName}")

        val flow: FlowHandle<UUID> = conn.proxy.startFlowDynamic(
            CreateNewOriginatorAccountFlow::class.java,
            originator.originatorName
        )

        // Wait for the flow to complete

        val newOriginatorId = flow.returnValue.get()
        originatorRepository.save(originator.copy(id = newOriginatorId.toString()))
        return newOriginatorId
    }

    override fun getOriginatorByName(originator: String): Originator {
        val flow: FlowHandle<UUID> = conn.proxy.startFlowDynamic(
            LookUpOriginatorAccountFlow::class.java,
            originator
        )

        // Wait for the flow to complete
        val uuid = flow.returnValue.get()

        return originatorRepository.findById(uuid.toString()).get()
    }

    override fun getOriginatorById(originatorId: String): Originator {
        return originatorRepository.findById(originatorId)
            .orElseThrow { error("Originator with this id does not exist") }
    }

    override fun listOriginatorsByState(state: String?, approvalStatus: ApprovalStatus?): List<Originator> {
        return originatorRepository.findAllByStateAndApprovalStatus(state, approvalStatus).toList()
    }

    override fun updateOriginator(originatorId: String, originator: Originator): Originator {
        TODO("Not yet implemented")
    }

    override fun deleteOriginator(originatorId: String) {
        TODO("Not yet implemented")
    }

    override fun listUnapprovedOriginators(): List<Originator> = originatorRepository.listUnprovedOriginators()

    override fun approveOriginator(originatorId: String, approval: Approval, approvalStatus: ApprovalStatus) =
        originatorRepository.approveOriginator(originatorId, approval, approvalStatus)
}

@Service
class StubOriginatorService(private val originatorRepository: OriginatorRepository) : OriginatorService {

    override fun createOriginatorAccount(originator: Originator): UUID {
        if (originatorRepository.findByOriginatorName(originator.originatorName).isPresent)
            throw DataIntegrityViolationException("Originator already exists with name ${originator.originatorName}")

        val newId = UUID.randomUUID()
        originatorRepository.save(originator.copy(id = newId.toString()))
        return newId
    }

    override fun getOriginatorByName(originator: String): Originator {
        return originatorRepository.findByOriginatorName(originator)
            .orElseThrow { error("Originator with the name '$originator' does not exist") }
    }

    override fun listOriginatorsByState(state: String?, approvalStatus: ApprovalStatus?): List<Originator> {
        return originatorRepository.findAllByStateAndApprovalStatus(state, approvalStatus).toList()
    }

    override fun getOriginatorById(originatorId: String): Originator {
        return originatorRepository.findById(originatorId)
            .orElseThrow { error("Originator with id $originatorId does not exist") }
    }

    override fun updateOriginator(originatorId: String, originator: Originator): Originator {
        val originatorToUpdate = getOriginatorById(originatorId)
        originatorToUpdate.apply {
            originatorName = originator.originatorName
            legalEntity = originator.legalEntity
            country = originator.country
            tradeRegisterNumber = originator.tradeRegisterNumber
            licenceType = originator.licenceType
            regulator = originator.regulator
            address = originator.address
            legalRepresentative = originator.legalRepresentative
            businessActivityType = originator.businessActivityType
            incorporationDate = originator.incorporationDate
            primaryEmail = originator.primaryEmail
            primaryPhone = originator.primaryPhone
        }
        return originatorRepository.save(originatorToUpdate)
    }

    override fun deleteOriginator(originatorId: String) =
        originatorRepository.deleteOriginator(originatorId)

    override fun listUnapprovedOriginators(): List<Originator> = originatorRepository.listUnprovedOriginators()

    override fun approveOriginator(originatorId: String, approval: Approval, approvalStatus: ApprovalStatus) =
        originatorRepository.approveOriginator(originatorId, approval, approvalStatus)
}
