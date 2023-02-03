package com.r3.manawan.api.service

import com.r3.manawan.api.client.dto.ManawanTokenDto
import com.r3.manawan.api.client.dto.TokenApproval
import com.r3.manawan.api.client.dto.TokenRatingDto
import com.r3.manawan.api.client.dto.convertFromDto
import com.r3.manawan.api.client.dto.convertToDto
import com.r3.manawan.api.model.Investor
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.manawantoken.ApproveManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.BurnManawanTokensFlow
import com.r3.manawan.cordapp.flows.manawantoken.CalculateNotionalValueFlow
import com.r3.manawan.cordapp.flows.manawantoken.CalculateResidualValueManawanTokenFlow
import com.r3.manawan.cordapp.flows.manawantoken.EditManawanTokenRating
import com.r3.manawan.cordapp.flows.manawantoken.ProposeManawanToken
import com.r3.manawan.cordapp.flows.manawantoken.UpdateManawanTokenAnalytics
import com.r3.manawan.cordapp.flows.payment.CreateCouponPaymentsFlow
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.BasisToken
import com.r3.manawan.cordapp.states.BasisTokenStatus
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.TokenRating
import com.r3.manawan.cordapp.util.Parties
import java.time.LocalDate
import java.util.UUID
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.messaging.FlowHandle
import net.corda.core.messaging.vaultQueryBy
import net.corda.core.node.services.vault.DEFAULT_PAGE_NUM
import net.corda.core.node.services.vault.DEFAULT_PAGE_SIZE
import net.corda.core.node.services.vault.PageSpecification
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.Sort
import net.corda.core.node.services.vault.SortAttribute
import net.corda.core.node.services.vault.builder
import net.corda.core.utilities.getOrThrow
import org.slf4j.Logger
import org.slf4j.LoggerFactory

interface ManawanTokenService {
    fun proposeToken(investorDto: Investor, manawanTokenDto: ManawanTokenDto): UUID?
    fun getTokens(roles: List<String>, organisation: String): List<ManawanTokenDto?>
    fun getToken(tokenId: String): ManawanTokenDto?
    fun getToken(tokenId: String, roles: List<String>, organisation: String): ManawanTokenDto?
    fun approveToken(tokenId: String, approver: String, status: ApprovalStatus)
    fun editTokenRating(tokenId: String, rating: TokenRatingDto)
    fun getTokensByApprovalStatus(approvalStatus: ApprovalStatus): List<ManawanTokenDto?>
    fun updateManawanTokenAnalytics()
    fun burnManawanTokens()
    fun calculateNotionalValue()
    fun createCouponPayments()
    fun calculateResidualValue(tokenId: String): Double?
}

class ManawanTokenServiceImpl(val conn: CordaRPCConnection) : ManawanTokenService {
    companion object {
        val logger: Logger = LoggerFactory.getLogger(ManawanTokenServiceImpl::class.java)
    }

    override fun proposeToken(investorDto: Investor, manawanTokenDto: ManawanTokenDto): UUID? {
        val tokenData = manawanTokenDto.convertFromDto()
        val flow: FlowHandle<FlowResult<UUID>> = conn.proxy.startFlowDynamic(
            ProposeManawanToken::class.java,
            tokenData
        )

        // Wait for the flow to complete
        return flow.returnValue.get().result
    }

    override fun getTokens(roles: List<String>, organisation: String): List<ManawanTokenDto> =
        if (roles.contains("manawan-investor")) {
            findTokensForInvestor(organisation)
        } else if (roles.contains("manawan-asset-originator")) {
            findTokensForOriginator(organisation)
        } else findAllTokens()

    override fun getToken(tokenId: String): ManawanTokenDto? {
        return conn.proxy.vaultQuery(ManawanToken::class.java).states
            .map { it.convertToDto() }
            .firstOrNull { it.id.toString() == tokenId }
    }

    override fun getToken(tokenId: String, roles: List<String>, organisation: String): ManawanTokenDto? =
        if (roles.contains("manawan-investor")) {
            findTokensForInvestor(organisation).firstOrNull { it.id.toString() == tokenId }
        } else if (roles.contains("manawan-asset-originator")) {
            findTokensForOriginator(organisation).firstOrNull { it.id.toString() == tokenId }
        } else {
            conn.proxy.vaultQuery(ManawanToken::class.java).states
                .map { it.convertToDto() }
                .first { it.id.toString() == tokenId }
        }

    override fun approveToken(tokenId: String, approver: String, status: ApprovalStatus) {
        println("Inside service the status is $status")
        val flow: FlowHandle<FlowResult<UUID>> = conn.proxy.startFlowDynamic(
            ApproveManawanToken::class.java,
            UUID.fromString(tokenId),
            approver,
            status
        )

        val flowResult = flow.returnValue.get()
        println(flowResult.msg)
        if (flowResult.code != 0) {
            throw Error(flowResult.msg)
        }
    }

    override fun editTokenRating(tokenId: String, rating: TokenRatingDto) {
        val flow: FlowHandle<FlowResult<UUID>> = conn.proxy.startFlowDynamic(
            EditManawanTokenRating::class.java,
            UUID.fromString(tokenId),
            TokenRating(
                creditRating = rating.creditRating,
                esgRating = rating.esgRating
            )
        )

        // Wait for the flow to complete
        flow.returnValue.get()
    }

    override fun getTokensByApprovalStatus(approvalStatus: ApprovalStatus): List<ManawanTokenDto?> {
        return conn.proxy.vaultQueryBy<ManawanToken>(criteria = builder {
            QueryCriteria.VaultCustomQueryCriteria(
                ManawanSchemaV1.PersistentManawanToken::approvalStatus.equal(
                    approvalStatus
                )
            )
        }).states.map { it.convertToDto() }
    }

    override fun updateManawanTokenAnalytics() {
        val flow: FlowHandle<FlowResult<List<UUID>>> =
            conn.proxy.startFlowDynamic(UpdateManawanTokenAnalytics::class.java)

        // Wait for the flow to complete
        flow.returnValue.get()
    }

    override fun burnManawanTokens() {

        val flow: FlowHandle<FlowResult<List<UUID>>> =
            conn.proxy.startFlowDynamic(BurnManawanTokensFlow::class.java)

        // Wait for the flow to complete
        flow.returnValue.getOrThrow()
    }

    override fun calculateNotionalValue() {
        val flow: FlowHandle<FlowResult<List<UUID>>> =
            conn.proxy.startFlowDynamic(CalculateNotionalValueFlow::class.java)

        // Wait for the flow to complete
        val flowResult = flow.returnValue.getOrThrow()
        if (flowResult.code == StatusCode.SUCCESS.code) {
            logger.info("Notional value calculated successfully ${flowResult.result}")
            } else {
            logger.error("failed to calculate notional value ${flowResult.e}")
        }
    }

    override fun createCouponPayments() {
        val flow: FlowHandle<FlowResult<List<UUID>>> =
            conn.proxy.startFlowDynamic(CreateCouponPaymentsFlow::class.java)
        flow.returnValue.getOrThrow()
    }

    override fun calculateResidualValue(tokenId: String): Double? {
        val flow: FlowHandle<FlowResult<Double>> =
            conn.proxy.startFlowDynamic(CalculateResidualValueManawanTokenFlow::class.java, UUID.fromString(tokenId))

        // Wait for the flow to complete
        return flow.returnValue.getOrThrow().result
    }

    private fun findTokensForInvestor(investorName: String): List<ManawanTokenDto> =
        conn.proxy.vaultQueryBy<ManawanToken>(criteria = builder
        {
            QueryCriteria.VaultCustomQueryCriteria(
                ManawanSchemaV1.PersistentManawanToken::investorName.equal(
                    investorName
                )
            )
        }).states.map { it.convertToDto() }

    private fun findBasisTokensForOriginator(originatorName: String): List<UUID> {
        val basisTokenStatusCriteria =
            QueryCriteria.VaultCustomQueryCriteria(builder {
                ManawanSchemaV1.PersistentBasisToken::status.equal(
                    BasisTokenStatus.FILLED_INTO_manawan_TOKEN
                )
            })
        val originatorCriteria =
            QueryCriteria.VaultCustomQueryCriteria(builder {
                ManawanSchemaV1.PersistentBasisToken::originatorName.equal(
                    Parties.ORIGINATOR.getAccountName(originatorName)
                )
            })

        return conn.proxy.vaultQueryBy<BasisToken>(
            criteria = basisTokenStatusCriteria.and(originatorCriteria)
        ).states.map { it.state.data.manawanTokenId ?: UUID.randomUUID() }
    }

    private fun findTokensForOriginator(originatorName: String): List<ManawanTokenDto> {
        // TODO We need to find GTs where the list of originatorNames contains our name.
        //  There doesn't seem to be QueryCriteria support for Columns that are a List, so in the meantime pull all GTs and filter them offline
        //  Yuk.
        return findAllTokens().filter { it.originatorNames.contains(originatorName) }
    }

    private fun findAllTokens(): List<ManawanTokenDto> {
        val tokens = mutableListOf<ManawanTokenDto>()
        var pageNum = DEFAULT_PAGE_NUM
        val sortAttribute = SortAttribute.Custom(ManawanSchemaV1.PersistentManawanToken::class.java, "startDate")
        do {
            val pageSpec = PageSpecification(pageNumber = pageNum, pageSize = DEFAULT_PAGE_SIZE)
            val sorting = Sort(listOf(Sort.SortColumn(sortAttribute, Sort.Direction.ASC)))
            val results = conn.proxy.vaultQueryBy<ManawanToken>(sorting = sorting, paging = PageSpecification(pageNum))
            tokens.addAll(results.states.map { it.convertToDto() } )
            pageNum++
        } while ((pageSpec.pageSize * (pageNum - 1)) <= results.totalStatesAvailable)
        return tokens
    }
}

class StubManawanTokenService : ManawanTokenService {

    private val tokens: MutableMap<UUID, ManawanTokenDto> = HashMap()

    override fun proposeToken(investorDto: Investor, manawanTokenDto: ManawanTokenDto): UUID {
        val id = UUID.randomUUID()
        tokens[id] = manawanTokenDto.copy(id = id)
        return id
    }

    override fun getTokens(roles: List<String>, organisation: String): List<ManawanTokenDto?> {
        if (roles.contains("aifm-approver") || roles.contains("manawan-admin") || roles.contains(("manawan-token-manager"))) {
            return tokens.values.toList()
        }
        if (roles.contains("manawan-investor")) {
            return tokens.values.filter { it.investorName.equals(organisation) }.toList()
        }
        if (roles.contains("manawan-asset-originator")) {
            return tokens.values.filter { it.originatorNames.contains(organisation) }.toList()
        }
        return emptyList()
    }

    override fun getToken(tokenId: String): ManawanTokenDto? {
        val uuid: UUID? = try {
            UUID.fromString(tokenId)
        } catch (_: Exception) {
            null
        }
        return tokens[uuid]
    }

    override fun getToken(tokenId: String, roles: List<String>, organisation: String): ManawanTokenDto? {
        val uuid: UUID? = try {
            UUID.fromString(tokenId)
        } catch (_: Exception) {
            null
        }
        return tokens[uuid]
    }

    override fun approveToken(tokenId: String, approver: String, status: ApprovalStatus) {
        val token = tokens[UUID.fromString(tokenId)]
        if (status == ApprovalStatus.APPROVED) {
            val updatedToken = token?.copy(
                approvalStatus = TokenApproval.APPROVED,
                approvedBy = approver,
                approvedDate = LocalDate.now()
            )
            tokens[token?.id!!] = updatedToken!!
        } else {
            throw(Exception("Investor account is not approved!"))
        }

    }

    override fun editTokenRating(tokenId: String, rating: TokenRatingDto) {
        val token = tokens[UUID.fromString(tokenId)]
        val updatedToken = token?.copy(
            rating = TokenRatingDto(creditRating = rating.creditRating, esgRating = rating.esgRating),
            approvalStatus = TokenApproval.UNAPPROVED
        )
        tokens[token?.id!!] = updatedToken!!
    }

    override fun getTokensByApprovalStatus(approvalStatus: ApprovalStatus): List<ManawanTokenDto?> {
        return tokens.values.filter { it.approvalStatus.toString().equals(approvalStatus.toString()) }.toList()
    }

    override fun updateManawanTokenAnalytics() {}

    override fun burnManawanTokens() {}

    override fun calculateNotionalValue() {}

    override fun createCouponPayments() {}

    override fun calculateResidualValue(tokenId: String): Double? { return null}
}
