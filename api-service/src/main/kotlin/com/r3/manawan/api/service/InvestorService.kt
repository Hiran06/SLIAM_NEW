package com.r3.manawan.api.service

import com.r3.manawan.api.model.Approval
import com.r3.manawan.api.model.Investor
import com.r3.manawan.api.model.enum.ApprovalStatus
import com.r3.manawan.api.repository.InvestorRepository
import com.r3.manawan.cordapp.flows.accounts.CreateNewInvestorAccountFlow
import java.util.UUID
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.messaging.FlowHandle
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service

interface InvestorService {
    fun createInvestorAccount(investor: Investor): UUID
    fun lookupInvestorByName(investorName: String): Investor
    fun getInvestorById(investorId: String): Investor
    fun listInvestorsByState(state: String?, approvalStatus: ApprovalStatus?): List<Investor>
    fun updateInvestor(investorId: String, investor: Investor): Investor
    fun deleteInvestor(investorId: String)
    fun listUnapprovedInvestors(): List<Investor>
    fun approveInvestor(
        investorId: String,
        approval: Approval,
        approvalStatus: ApprovalStatus = ApprovalStatus.Approved
    )
}

class InvestorServiceImpl(val conn: CordaRPCConnection, val investorRepository: InvestorRepository) : InvestorService {

    override fun createInvestorAccount(investor: Investor): UUID {
        if (investorRepository.findByInvestorName(investor.investorName).isPresent)
            throw DataIntegrityViolationException("Investor already exists with name ${investor.investorName}")

        val flow: FlowHandle<UUID> = conn.proxy.startFlowDynamic(
            CreateNewInvestorAccountFlow::class.java,
            investor.investorName
        )

        // Wait for the flow to complete

        val newInvestorId = flow.returnValue.get()
        investorRepository.save(investor.copy(id = newInvestorId.toString()))
        return newInvestorId
    }

    override fun lookupInvestorByName(investorName: String): Investor {
        return investorRepository.findByInvestorName(investorName).get()
    }

    override fun getInvestorById(investorId: String): Investor = investorRepository.findById(investorId).get()

    override fun listInvestorsByState(state: String?, approvalStatus:ApprovalStatus?): List<Investor> {
        return investorRepository.findAllByStateAndApprovalStatus(state, approvalStatus).toList()
    }

    override fun updateInvestor(investorId: String, investor: Investor): Investor {
        TODO("Not yet implemented")
    }

    override fun deleteInvestor(investorId: String) {
        TODO("Not yet implemented")
    }

    override fun listUnapprovedInvestors(): List<Investor> = investorRepository.listUnprovedInvestors()

    override fun approveInvestor(investorId: String, approval: Approval, approvalStatus: ApprovalStatus) =
        investorRepository.approveInvestor(investorId, approval, approvalStatus)
}

@Service
class StubInvestorService(private val investorRepository: InvestorRepository) : InvestorService {

    override fun createInvestorAccount(investor: Investor): UUID {
        if (investorRepository.findByInvestorName(investor.investorName).isPresent)
            throw DataIntegrityViolationException("Investor already exists with name ${investor.investorName}")

        val newId = UUID.randomUUID()
        investorRepository.save(investor.copy(id = newId.toString()))
        return newId
    }

    override fun lookupInvestorByName(investorName: String): Investor {
        return investorRepository.findByInvestorName(investorName).orElseThrow { error("Investor with this name does not exist") }
    }

    override fun getInvestorById(investorId: String): Investor {
        return investorRepository.findById(investorId).orElseThrow { error("Investor with this id does not exist") }
    }

    override fun listInvestorsByState(state: String?, approvalStatus: ApprovalStatus?): List<Investor> {
        return investorRepository.findAllByStateAndApprovalStatus(state, approvalStatus).toList()
    }

    override fun updateInvestor(investorId: String, investor: Investor): Investor {
        val investorToUpdate = getInvestorById(investorId)
        val updatedInvestor = investorToUpdate.copy(
            investorName = investor.investorName,
            investorType = investor.investorType,
            country = investor.country,
            investorLEI = investor.investorLEI,
            calculatedRiskLevel = investor.calculatedRiskLevel,
            investorAddress = investor.investorAddress,
            primaryContactName = investor.primaryContactName,
            investorPrimaryPhone = investor.investorPrimaryPhone,
            investorPrimaryEmail = investor.investorPrimaryEmail
        )
        return investorRepository.save(updatedInvestor)
    }

    override fun deleteInvestor(investorId: String) =
        investorRepository.deleteInvestor(investorId)

    override fun listUnapprovedInvestors(): List<Investor> = investorRepository.listUnprovedInvestors()

    override fun approveInvestor(investorId: String, approval: Approval, approvalStatus: ApprovalStatus) =
        investorRepository.approveInvestor(investorId, approval, approvalStatus)
}
