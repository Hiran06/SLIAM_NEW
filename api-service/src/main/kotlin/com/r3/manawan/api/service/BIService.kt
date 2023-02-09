package com.r3.manawan.api.service

import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.states.BasisToken
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.Payment
import java.time.LocalDate
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.messaging.vaultQueryBy
import net.corda.core.node.services.vault.Builder.between
import net.corda.core.node.services.vault.DEFAULT_PAGE_NUM
import net.corda.core.node.services.vault.DEFAULT_PAGE_SIZE
import net.corda.core.node.services.vault.PageSpecification
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.Sort
import net.corda.core.node.services.vault.SortAttribute
import net.corda.core.node.services.vault.builder
import org.slf4j.Logger
import org.slf4j.LoggerFactory

enum class FindByType {
    CREATION_DATE, UPDATE_DATE
}

interface BIService {
    fun findManawanTokens(findByType: FindByType, fromDate: LocalDate, toDate: LocalDate) : List<BIManawanToken>
    fun findBasisTokens(findByType: FindByType, fromDate: LocalDate, toDate: LocalDate) : List<BIBasisToken>
    fun findPayments(findByType: FindByType, fromDate: LocalDate, toDate: LocalDate) : List<BIPayment>
}

open class BIServiceImpl(private val manawanRpcConnection: CordaRPCConnection) : BIService {

    private val logger: Logger = LoggerFactory.getLogger(BIServiceImpl::class.java)

    override fun findManawanTokens(findByType: FindByType, fromDate: LocalDate, toDate: LocalDate) : List<BIManawanToken> {
        logger.info("Finding on-ledger ManawanTokens...")
        val tokens = mutableListOf<ManawanToken>()
        var pageNum = DEFAULT_PAGE_NUM
        val sortAttribute = SortAttribute.Custom(ManawanSchemaV1.PersistentManawanToken::class.java, "createdDate")

        val criteria = if (findByType == FindByType.CREATION_DATE)
            ManawanSchemaV1.PersistentManawanToken::createdDate.between(fromDate, toDate)
        else
            ManawanSchemaV1.PersistentManawanToken::updatedDate.between(fromDate, toDate)

        do {
            val pageSpec = PageSpecification(pageNumber = pageNum, pageSize = DEFAULT_PAGE_SIZE)
            val sorting = Sort(listOf(Sort.SortColumn(sortAttribute, Sort.Direction.ASC)))
            val results = manawanRpcConnection.proxy.vaultQueryBy<ManawanToken>(
                criteria = QueryCriteria.VaultCustomQueryCriteria(criteria),
                sorting = sorting,
                paging = PageSpecification(pageNum)
            )
            tokens.addAll(results.states.map { it.state.data } )
            pageNum++
        } while ((pageSpec.pageSize * (pageNum - 1)) <= results.totalStatesAvailable)
        logger.info("Returning ${tokens.size} on-ledger ManawanTokens...")
        return tokens.map { BIManawanToken(it) }
    }

    override fun findBasisTokens(findByType: FindByType, fromDate: LocalDate, toDate: LocalDate) : List<BIBasisToken> {
        logger.info("Finding on-ledger BasisTokens...")
        val tokens = mutableListOf<BasisToken>()
        var pageNum = DEFAULT_PAGE_NUM
        val sortAttribute = SortAttribute.Custom(ManawanSchemaV1.PersistentBasisToken::class.java, "createdDate")

        val criteria = if (findByType == FindByType.CREATION_DATE)
            ManawanSchemaV1.PersistentBasisToken::createdDate.between(fromDate, toDate)
        else
            ManawanSchemaV1.PersistentBasisToken::updatedDate.between(fromDate, toDate)

        do {
            val pageSpec = PageSpecification(pageNumber = pageNum, pageSize = DEFAULT_PAGE_SIZE)
            val sorting = Sort(listOf(Sort.SortColumn(sortAttribute, Sort.Direction.ASC)))
            val results = manawanRpcConnection.proxy.vaultQueryBy<BasisToken>(
                criteria = QueryCriteria.VaultCustomQueryCriteria(criteria),
                sorting = sorting,
                paging = PageSpecification(pageNum)
            )
            tokens.addAll(results.states.map { it.state.data } )
            pageNum++
        } while ((pageSpec.pageSize * (pageNum - 1)) <= results.totalStatesAvailable)
        logger.info("Returning ${tokens.size} on-ledger BasisTokens...")
        return tokens.map { BIBasisToken(it) }
    }

    override fun findPayments(findByType: FindByType, fromDate: LocalDate, toDate: LocalDate) : List<BIPayment> {
        logger.info("Finding on-ledger Payments...")
        val payments = mutableListOf<Payment>()
        var pageNum = DEFAULT_PAGE_NUM
        val sortAttribute = SortAttribute.Custom(ManawanSchemaV1.PersistentPayment::class.java, "createdDate")

        val criteria = if (findByType == FindByType.CREATION_DATE)
            ManawanSchemaV1.PersistentPayment::createdDate.between(fromDate, toDate)
        else
            ManawanSchemaV1.PersistentPayment::updatedDate.between(fromDate, toDate)

        do {
            val pageSpec = PageSpecification(pageNumber = pageNum, pageSize = DEFAULT_PAGE_SIZE)
            val sorting = Sort(listOf(Sort.SortColumn(sortAttribute, Sort.Direction.ASC)))
            val results = manawanRpcConnection.proxy.vaultQueryBy<Payment>(
                criteria = QueryCriteria.VaultCustomQueryCriteria(criteria),
                sorting = sorting,
                paging = PageSpecification(pageNum)
            )
            payments.addAll(results.states.map { it.state.data } )
            pageNum++
        } while ((pageSpec.pageSize * (pageNum - 1)) <= results.totalStatesAvailable)
        logger.info("Returning ${payments.size} on-ledger Payments...")
        return payments.map { BIPayment(it) }
    }
}

interface CsvFriendly {
    abstract fun getHeaderData() : List<String>
    abstract fun getFieldData() : List<Any>
}

public class BIManawanToken (val t: ManawanToken) : CsvFriendly {
    override fun getHeaderData(): List<String> {
        return listOf("id", "investorName", "startDate", "crefoLowerBound", "crefoUpperBound",
            "companyMaxConcentrationPercent", "industryMaxConcentrationPercent", "plannedNominal", "rampUpPeriod",
            "nominalCouponPercent", "couponPaymentFrequencyMonths", "approvalStatus", "creditRating", "esgRating",
            "createdBy", "approvedBy", "createdDate", "approvedDate", "updatedDate", "weightedCrefoScore", "assetType",
            "tokenName", "assetResidualValuePercent", "originatorNames", "discountPercent", "maxLeasingPeriod",
            "couponPaymentOffset", "tokenMaxLifeMonths", "maturityDate", "upfrontFeePercent", "runningFeePercent",
            "cashPayoutPercent", "maxAverageCrefoScore", "notionalValue", "cashValue")
    }
    override fun getFieldData(): List<Any> {
        return listOf(
            t.id, t.investorName, t.startDate, t.crefoLowerBound, t.crefoUpperBound, t.companyMaxConcentrationPercent,
            t.industryMaxConcentrationPercent, t.plannedNominal, t.rampUpPeriod, t.nominalCouponPercent,
            t.couponPaymentFrequencyMonths, t.approvalStatus, t.creditRating, t.esgRating, t.createdBy, t.approvedBy?:"",
            t.createdDate, t.approvedDate?:"", t.updatedDate?:"", t.weightedCrefoScore, t.assetType, t.tokenName, t.assetResidualValuePercent,
            t.originatorNames, t.discountPercent, t.maxLeasingPeriod, t.couponPaymentOffset, t.tokenMaxLifeMonths,
            t.maturityDate, t.runningFeePercent, t.cashPayoutPercent, t.maxAverageCrefoScore, t.notionalValue?:0, t.cashValue?:0)
    }
}

public class BIBasisToken (val t: BasisToken) : CsvFriendly {
    override fun getHeaderData(): List<String> {
        return listOf("id", "originatorId", "originatorName", "status", "manawanTokenId",
            "businessType", "companyName", "customerId", "customerIndustryCode", "customerCrefoScore", "assetId",
            "assetPurchasePrice", "contractStartDate", "contractTermMonths", "contractType", "residualValue",
            "monthlyRate", "monthlyInsuranceRate", "leasingFactor", "totalPaymentsMade", "createdDate", "updatedDate",
            "approvedDate", "paymentStateStatus", "earlyTermination")
    }
    override fun getFieldData(): List<Any> {
        return listOf(
            t.id, t.originatorId, t.originatorName, t.status, t.manawanTokenId?:"", t.businessType, t.companyName,
            t.customerId, t.customerIndustryCode, t.customerCrefoScore, t.assetId, t.assetPurchasePrice,
            t.contractStartDate, t.contractTermMonths, t.contractType, t.residualValue, t.monthlyRate,
            t.monthlyInsuranceRate, t.leasingFactor, t.totalPaymentsMade, t.createdDate, t.updatedDate, t.approvedDate?:"",
            t.paymentStateStatus, t.earlyTermination)
    }
}


public data class BIPayment(val t: Payment) : CsvFriendly {
    override fun getHeaderData(): List<String> {
        return listOf(
            "id", "state", "type", "tokenId", "fromAccount", "toAccount", "scheduledDate", "scheduledAmount",
            "paidDate", "paidAmount", "confirmedByUsername", "createdDate", "updatedDate", "paymentLateDays")
    }
    override fun getFieldData(): List<Any> {
        return listOf(t.id, t.state, t.type, t.tokenId, t.fromAccount, t.toAccount, t.scheduledDate,
            t.scheduledAmount, t.paidDate?:"", t.paidAmount, t.confirmedByUsername?:"", t.createdDate.toString(), t.updatedDate,
            t.paymentLateDays)
    }
}