package com.r3.manawan.api.service

import com.r3.manawan.api.client.dto.BasisTokenStateDto
import com.r3.manawan.api.client.dto.BasisTokenUpdateDto
import com.r3.manawan.api.client.dto.BurnReasonStateDto
import com.r3.manawan.api.client.dto.convertToData
import com.r3.manawan.api.client.dto.convertToStateDto
import com.r3.manawan.api.model.BasisToken
import com.r3.manawan.api.model.FileStorage
import com.r3.manawan.api.model.enum.Status
import com.r3.manawan.api.repository.BasisTokenRepository
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.basistoken.BasisTokenIssueInitiator
import com.r3.manawan.cordapp.flows.basistoken.BurnBasisTokenFlow
import com.r3.manawan.cordapp.flows.basistoken.PostBasisTokenUpdateInitiator
import com.r3.manawan.cordapp.flows.payment.BurnLeasingPayments
import com.r3.manawan.cordapp.flows.query.BasisTokensQueryFlow
import com.r3.manawan.cordapp.flows.query.BurnReasonQueryFlow
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.states.BasisTokenIdentifier
import com.r3.manawan.cordapp.states.BurnReasons
import java.util.Optional
import java.util.UUID
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.messaging.FlowHandle
import net.corda.core.messaging.startFlow
import net.corda.core.messaging.vaultQueryBy
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.builder
import net.corda.core.utilities.getOrThrow
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.data.jpa.domain.Specification

interface BasisTokenService {
    fun createBasisToken(basisToken: BasisToken, tokenId: String)
    fun findBasisTokens(queryCriteria: BasisTokenQueryCriteria): List<BasisToken>
    fun monthlyBasisTokenUpdate(updateReport: BasisTokenUpdateDto)
    fun getBasisTokenState(ledgerId: String): BasisTokenStateDto?
    fun getBurnReasonState(tokenId: String): BurnReasonStateDto?
    fun burnOutstandingLeasingPayments(basisTokenId: UUID): UUID?
    fun burnBasisTokens(basisTokenId: UUID, burnReason: BurnReasons): UUID?
}

open class BasisTokenServiceImpl(
    private val basisTokenRepository: BasisTokenRepository,
    private val conn: CordaRPCConnection
) : BasisTokenService {

    override fun monthlyBasisTokenUpdate(updateReport: BasisTokenUpdateDto) {

        logger.info("Starting Flow PostBasisTokenUpdateInitiator with basis token id ${updateReport.basisTokenId}")

        val flow: FlowHandle<FlowResult<Optional<BurnReasons>>> = conn.proxy.startFlowDynamic(
            PostBasisTokenUpdateInitiator::class.java,
            updateReport.originatorAccountId,
            updateReport.basisTokenId,
            updateReport.basisTokenUpdate
        )

        // Wait for the flow to complete
        val flowResult = flow.returnValue.get()
        if (flowResult.code == StatusCode.SUCCESS.code) {
            logger.info("Flow succeeded, burn reason is ${flowResult.result}")
            val token = basisTokenRepository.getBasisTokenByLedgerId(updateReport.basisTokenId.toString())
            val ledgerToken = conn.proxy.vaultQueryBy<com.r3.manawan.cordapp.states.BasisToken>(
                criteria = QueryCriteria.VaultCustomQueryCriteria(builder {
                    ManawanSchemaV1.PersistentBasisToken::uuid.equal(
                        updateReport.basisTokenId
                    )
                })
            ).states.singleOrNull()
            basisTokenRepository.updateStatusPayment(token.id!!, ledgerToken!!.state.data.paymentStateStatus)
        } else {
            logger.info("Flow aborted: ${flowResult.msg}")
        }

        // TODO
        //  Perhaps remove this below section as it is handled in [burnBasisTokens]?
        //  [PostBasisTokenUpdateInitiator] is never called from [MonthlyReportEventListener] for default and early repayment scenario
        if (flowResult.result!!.isPresent) {
            val token = basisTokenRepository.getBasisTokenByLedgerId(updateReport.basisTokenId.toString())
            basisTokenRepository.setStatus(token.id!!, getStatus(flowResult.result!!.get()))
        }
    }

    private fun getStatus(burnReason: BurnReasons): Status {
        when (burnReason) {
            BurnReasons.EndOfLife -> return Status.EndOfLife
            BurnReasons.EarlyRepayment -> return Status.EarlyRepayment
            BurnReasons.Default -> return Status.Default
        }
    }

    val logger: Logger = LoggerFactory.getLogger(BasisTokenServiceImpl::class.java)

    override fun createBasisToken(basisToken: BasisToken, tokenId: String) {
        logger.info("Starting Flow BasisTokenIssueInitiator for GT $tokenId")
        basisTokenRepository.setStatus(tokenId, Status.InProgress)

        val flow: FlowHandle<FlowResult<BasisTokenIdentifier>> = conn.proxy.startFlow(
            ::BasisTokenIssueInitiator,
            UUID.fromString(basisToken.originatorId),
            basisToken.convertToData()
        )

        // Wait for the flow to complete
        val flowResult = flow.returnValue.get()
        if (flowResult.code == StatusCode.SUCCESS.code) {
            val basisTokenIdentifier: BasisTokenIdentifier = flowResult.result!!
            logger.info("Flow succeeded with token id ${basisTokenIdentifier.basisTokenId}")
            basisTokenRepository.setLedgerIds(
                tokenId,
                basisTokenIdentifier.basisTokenId.toString(),
                basisTokenIdentifier.manawanTokenId.toString()
            )
            basisTokenRepository.setStatus(tokenId, Status.Completed)
        } else {
            logger.info("Flow aborted: ${flowResult.msg}")
            basisTokenRepository.setStatus(tokenId, Status.Aborted)
        }
    }

    override fun findBasisTokens(queryCriteria: BasisTokenQueryCriteria): List<BasisToken> {
        val spec = BasisTokenQuerySpecificationBuilder.build(queryCriteria)
        return basisTokenRepository.findAll(spec)
    }

    override fun getBasisTokenState(ledgerId: String): BasisTokenStateDto? {
        logger.info("Starting Flow BasisTokensQueryFlow ")

        val flow: FlowHandle<FlowResult<com.r3.manawan.cordapp.states.BasisToken?>> = conn.proxy.startFlow(
            ::BasisTokensQueryFlow,
            ledgerId
        )

        val flowResult = flow.returnValue.get()
        return flowResult.result?.convertToStateDto()
    }

    override fun getBurnReasonState(tokenId: String): BurnReasonStateDto? {
        logger.info("Starting Flow BurnReasonQueryFlow ")

        val flow: FlowHandle<FlowResult<com.r3.manawan.cordapp.states.BurnReason?>> = conn.proxy.startFlow(
            ::BurnReasonQueryFlow,
            tokenId
        )

        val flowResult = flow.returnValue.get()
        return flowResult.result?.convertToStateDto()
    }

    override fun burnOutstandingLeasingPayments(basisTokenId: UUID): UUID? {
        logger.info("Starting Flow BurnLeasingPayments with tokenId $basisTokenId")

        val flow: FlowHandle<FlowResult<UUID>> = conn.proxy.startFlow(
            ::BurnLeasingPayments,
            basisTokenId
        )
        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code) {
            logger.info("Outstanding leasing payments burnt successfully")
            flowResult.result!!
        } else {
            logger.info("Error in burning outstanding leasing payments")
            null
        }

    }

    override fun burnBasisTokens(basisTokenId: UUID, burnReason: BurnReasons): UUID? {
        logger.info("Starting Flow BurnBasisTokenFlow with tokenId $basisTokenId and reason ${burnReason.toString()}")

        val flow: FlowHandle<FlowResult<UUID>> = conn.proxy.startFlow(
            ::BurnBasisTokenFlow,
            basisTokenId,
            burnReason
        )
        val flowResult = flow.returnValue.getOrThrow()
        return if (flowResult.code == StatusCode.SUCCESS.code) {
            logger.info("Basis tokens burnt successfully")

            val token = basisTokenRepository.getBasisTokenByLedgerId(basisTokenId.toString())
            basisTokenRepository.save(token.copy(status = getStatus(burnReason)))
            logger.info("status of Basis tokens updated successfully in off ledger post burning")

            flowResult.result!!
        } else {
            logger.info("Error in burning basis tokens")
            null
        }
    }
}

data class BasisTokenQueryCriteria(
    val originatorId: String? = null,
    val fileId: String? = null,
    val status: Status? = null,
    val contractNumber: Int? = null
)

class BasisTokenQuerySpecificationBuilder {
    companion object {
        fun build(queryCriteria: BasisTokenQueryCriteria): Specification<BasisToken>? {
            var spec: Specification<BasisToken>? = null
            spec = queryCriteria.originatorId?.let { originatorIdIs(queryCriteria.originatorId) } ?: spec
            spec = queryCriteria.status?.let { statusIs(queryCriteria.status) } ?: spec
            spec = queryCriteria.fileId?.let { fileIdIs(queryCriteria.fileId) } ?: spec
            spec = queryCriteria.contractNumber?.let { contractNumberIs(queryCriteria.contractNumber) } ?: spec
            return spec
        }

        fun originatorIdIs(originatorId: String): Specification<BasisToken> {
            return Specification<BasisToken> { root, _, criteriaBuilder ->
                criteriaBuilder.equal(root.get<String>("originatorId"), originatorId)
            }
        }

        fun statusIs(status: Status): Specification<BasisToken> {
            return Specification<BasisToken> { root, _, criteriaBuilder ->
                criteriaBuilder.equal(root.get<Status>("status"), status)
            }
        }

        fun fileIdIs(fileId: String): Specification<BasisToken> {
            return Specification<BasisToken> { root, _, criteriaBuilder ->
                criteriaBuilder.equal(root.get<FileStorage>("fileStorage").get<String>("id"), fileId)
            }
        }

        fun contractNumberIs(contractNumber: Int): Specification<BasisToken> {
            return Specification<BasisToken> { root, _, criteriaBuilder ->
                criteriaBuilder.equal(root.get<String>("contractNumber"), contractNumber)
            }
        }
    }
}

class StubBasisTokenService(private val basisTokenRepository: BasisTokenRepository) : BasisTokenService {

    override fun createBasisToken(basisToken: BasisToken, tokenId: String) {
        basisTokenRepository.save(basisToken)
        basisTokenRepository.setLedgerIds(tokenId, UUID.randomUUID().toString(), UUID.randomUUID().toString())
        basisTokenRepository.setStatus(tokenId, Status.Completed)
    }

    override fun findBasisTokens(queryCriteria: BasisTokenQueryCriteria): List<BasisToken> {
        val spec = BasisTokenQuerySpecificationBuilder.build(queryCriteria)
        return basisTokenRepository.findAll(spec)
    }

    override fun monthlyBasisTokenUpdate(updateReport: BasisTokenUpdateDto) {
        TODO("Not yet implemented")
    }

    override fun getBasisTokenState(ledgerId: String): BasisTokenStateDto? {
        TODO("Not yet implemented")
    }

    override fun getBurnReasonState(tokenId: String): BurnReasonStateDto? {
        TODO("Not yet implemented")
    }

    override fun burnOutstandingLeasingPayments(basisTokenId: UUID): UUID? {
        TODO("Not yet implemented")
    }

    override fun burnBasisTokens(basisTokenId: UUID, burnReason: BurnReasons): UUID? {
        TODO("Not yet implemented")
    }
}