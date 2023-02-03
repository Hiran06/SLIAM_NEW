package com.r3.manawan.api.service

import com.r3.manawan.api.client.dto.CreatePaymentDto
import com.r3.manawan.api.client.dto.DefaultPaymentDto
import com.r3.manawan.api.client.dto.InsurancePaymentDto
import com.r3.manawan.api.client.dto.PaymentDto
import com.r3.manawan.api.client.dto.toDefaultPaymentData
import com.r3.manawan.api.client.dto.toDto
import com.r3.manawan.api.client.dto.toInsurancePaymentData
import com.r3.manawan.api.client.dto.toPaymentData
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.accounts.LookUpManawanAccountFlow
import com.r3.manawan.cordapp.flows.manawantoken.CalculateCashValueManawanTokenFlow
import com.r3.manawan.cordapp.flows.manawantoken.CalculateNotionalValueManawanTokenFlow
import com.r3.manawan.cordapp.flows.payment.ConfirmPayment
import com.r3.manawan.cordapp.flows.payment.CreateDefaultPayments
import com.r3.manawan.cordapp.flows.payment.CreateInsurancePayments
import com.r3.manawan.cordapp.flows.payment.CreateLeasingPayments
import com.r3.manawan.cordapp.flows.payment.CreatePendingPayments
import com.r3.manawan.cordapp.flows.payment.IssueSchedulePayments
import com.r3.manawan.cordapp.flows.payment.RunningFeePayments
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.Payment
import com.r3.manawan.cordapp.states.PaymentConfirmation
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import java.time.LocalDate
import java.util.UUID
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.messaging.FlowHandle
import net.corda.core.messaging.vaultQueryBy
import net.corda.core.node.services.Vault
import net.corda.core.node.services.vault.Builder.`in`
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.node.services.vault.QueryCriteria.VaultQueryCriteria
import net.corda.core.node.services.vault.Sort
import net.corda.core.node.services.vault.SortAttribute
import net.corda.core.node.services.vault.builder
import net.corda.core.utilities.getOrThrow

interface ManawanPaymentService {
    fun createsSchedulePayments(payments: List<CreatePaymentDto>): List<UUID>?
    fun listPayments(
        tokenId: UUID?,
        fromAccountId: UUID?,
        toAccountId: UUID?,
        state: PaymentState?,
        type: List<PaymentStatus>?
    ): List<PaymentDto>?

    fun confirmPayment(confirmation: PaymentConfirmation): UUID?
    fun listTokenPayments(tokenId: UUID): List<PaymentDto>
    fun createPendingPayments(originatorId: UUID): List<UUID>?
    fun createLeasingPayments(originatorId: UUID): List<UUID>?
    fun listPayments(accountId: UUID, state: PaymentState, paymentStatus: PaymentStatus): List<PaymentDto>?
    fun createDefaultPayment(defaultPaymentDto: List<DefaultPaymentDto>): List<UUID>?
    fun createInsurancePayment(insurancePaymentDto: List<InsurancePaymentDto>): List<UUID>?
}

interface OriginatorPaymentService {
    fun createLeasingPayments(originatorId: UUID): List<UUID>?
    fun createDefaultPayment(defaultPaymentDto: List<DefaultPaymentDto>): List<UUID>?
    fun createInsurancePayment(insurancePaymentDto: List<InsurancePaymentDto>): List<UUID>?
}

interface InvestorPaymentService {

    fun createRunningFeePayments(): List<UUID>?
}

class InvestorPaymentServiceImpl(private val conn: CordaRPCConnection) : InvestorPaymentService {

    override fun createRunningFeePayments(): List<UUID>? {
        val flow: FlowHandle<FlowResult<List<UUID>>> = conn.proxy.startFlowDynamic(
            RunningFeePayments::class.java
        )
        // Wait for the flow to complete
        println("${flow.returnValue}")
        return flow.returnValue.getOrThrow().result
    }
}

class OriginatorPaymentServiceImpl(private val conn: CordaRPCConnection) : OriginatorPaymentService {

    override fun createLeasingPayments(originatorId: UUID): List<UUID>? {
        val flow: FlowHandle<FlowResult<List<UUID>>> = conn.proxy.startFlowDynamic(
            CreateLeasingPayments::class.java,
            originatorId
        )
        // Wait for the flow to complete
        return flow.returnValue.getOrThrow().result
    }

    override fun createDefaultPayment(defaultPaymentDto: List<DefaultPaymentDto>): List<UUID>? {
        val flow: FlowHandle<FlowResult<List<UUID>>> = conn.proxy.startFlowDynamic(
            CreateDefaultPayments::class.java,
            defaultPaymentDto.toDefaultPaymentData()
        )
        // Wait for the flow to complete
        return flow.returnValue.getOrThrow().result
    }

    override fun createInsurancePayment(insurancePaymentDto: List<InsurancePaymentDto>): List<UUID>? {
        val flow: FlowHandle<FlowResult<List<UUID>>> = conn.proxy.startFlowDynamic(
            CreateInsurancePayments::class.java,
            insurancePaymentDto.toInsurancePaymentData()
        )
        // Wait for the flow to complete
        return flow.returnValue.getOrThrow().result
    }

}

class ManawanPaymentServiceImpl(private val conn: CordaRPCConnection) : ManawanPaymentService {

    private fun lookupManawanAccount(): UUID {
        val flow: FlowHandle<UUID> = conn.proxy.startFlowDynamic(LookUpManawanAccountFlow::class.java)
        return flow.returnValue.getOrThrow()
    }

    override fun createsSchedulePayments(payments: List<CreatePaymentDto>): List<UUID>? {
        // Clone the payments and then set the Manawan account id in each
        val manawanAccountId = lookupManawanAccount()
        val paymentsToAdd = payments.map { it.copy(toAccount = manawanAccountId).toPaymentData() }

        val flow: FlowHandle<FlowResult<List<UUID>>> = conn.proxy.startFlowDynamic(
            IssueSchedulePayments::class.java,
            paymentsToAdd
        )
        // Wait for the flow to complete
        val rslt = flow.returnValue.getOrThrow()

        return rslt.result
    }

    override fun listPayments(
        tokenId: UUID?,
        fromAccountId: UUID?,
        toAccountId: UUID?,
        state: PaymentState?,
        type: List<PaymentStatus>?
    ): List<PaymentDto> {
        try {
            var criteria: QueryCriteria = VaultQueryCriteria()
            if (tokenId != null)
                criteria = criteria.and(
                    VaultCustomQueryCriteria(
                        ManawanSchemaV1.PersistentPayment::tokenId.equal(tokenId)
                    )
                )
            if (fromAccountId != null)
                criteria = criteria.and(
                    VaultCustomQueryCriteria(
                        ManawanSchemaV1.PersistentPayment::fromAccount.equal(fromAccountId)
                    )
                )
            if (toAccountId != null)
                criteria = criteria.and(
                    VaultCustomQueryCriteria(
                        ManawanSchemaV1.PersistentPayment::toAccount.equal(toAccountId)
                    )
                )
            if (state != null)
                criteria = criteria.and(
                    VaultCustomQueryCriteria(
                        ManawanSchemaV1.PersistentPayment::state.equal(state.ordinal)
                    )
                )
            if (type != null)
                criteria = criteria.and(
                    VaultCustomQueryCriteria(
                        ManawanSchemaV1.PersistentPayment::type.`in`(type)
                    )
                )

            return conn.proxy.vaultQueryBy<Payment>(criteria).states.toDto()
        } catch (e: Exception) {
            e.printStackTrace()
            return emptyList()
        }
    }

    override fun confirmPayment(confirmation: PaymentConfirmation): UUID? {
        val flow: FlowHandle<FlowResult<UUID>> = conn.proxy.startFlowDynamic(
            ConfirmPayment::class.java,
            confirmation
        )
        // Wait for the flow to complete
        val result = flow.returnValue.getOrThrow().result

        val payment = conn.proxy.vaultQueryBy<Payment>(
            QueryCriteria.VaultCustomQueryCriteria(
                ManawanSchemaV1.PersistentPayment::uuid.equal(confirmation.id)
            )
        ).states.firstOrNull()
        if (payment!!.state.data.type.equals(PaymentStatus.INVESTMENT_PAYMENT)) {
            // calculate notional value
            val inputCriteria = VaultCustomQueryCriteria(builder {
                ManawanSchemaV1.PersistentManawanToken::uuid.equal(payment.state.data.tokenId)
            })
            val token = conn.proxy.vaultQueryBy<ManawanToken>(
                inputCriteria
            ).states.firstOrNull()
            conn.proxy.startFlowDynamic(CalculateNotionalValueManawanTokenFlow::class.java, token).returnValue.getOrThrow()
        }

        return result
    }

    override fun listTokenPayments(tokenId: UUID): List<PaymentDto> =
        conn.proxy.vaultQueryBy<Payment>(
            criteria = builder
            {
                VaultCustomQueryCriteria(
                    ManawanSchemaV1.PersistentPayment::tokenId.equal(
                        tokenId
                    )
                )
            }, sorting = Sort(
                listOf(
                    Sort.SortColumn(
                        SortAttribute.Custom(ManawanSchemaV1.PersistentPayment::class.java, "scheduledDate"),
                        Sort.Direction.ASC
                    )
                )
            )
        ).states.toDto()

    override fun listPayments(accountId: UUID, state: PaymentState, paymentStatus: PaymentStatus): List<PaymentDto>? =
        conn.proxy.vaultQueryBy<Payment>(
            criteria = builder
            {
                VaultCustomQueryCriteria(
                    ManawanSchemaV1.PersistentPayment::state.equal(state)
                ).and(
                    VaultCustomQueryCriteria(
                        ManawanSchemaV1.PersistentPayment::type.equal(paymentStatus)
                    )
                ).and (
                    VaultQueryCriteria().withStatus(Vault.StateStatus.UNCONSUMED)
                        .withExternalIds(listOf(accountId))
                    )
            }
        ).states.toDto()

    override fun createPendingPayments(originatorId: UUID): List<UUID>? {
        val flow: FlowHandle<FlowResult<List<UUID>>> = conn.proxy.startFlowDynamic(
            CreatePendingPayments::class.java,
            originatorId
        )
        // Wait for the flow to complete
        return flow.returnValue.getOrThrow().result
    }

    override fun createLeasingPayments(originatorId: UUID): List<UUID>? {
        val flow: FlowHandle<FlowResult<List<UUID>>> = conn.proxy.startFlowDynamic(
            CreateLeasingPayments::class.java,
            originatorId
        )
        // Wait for the flow to complete
        return flow.returnValue.getOrThrow().result
    }

    override fun createDefaultPayment(defaultPaymentDto: List<DefaultPaymentDto>): List<UUID>? {
        val flow: FlowHandle<FlowResult<List<UUID>>> = conn.proxy.startFlowDynamic(
            CreateDefaultPayments::class.java,
            defaultPaymentDto.toDefaultPaymentData()
        )
        // Wait for the flow to complete
        return flow.returnValue.getOrThrow().result
    }

    override fun createInsurancePayment(insurancePaymentDto: List<InsurancePaymentDto>): List<UUID>? {
        val flow: FlowHandle<FlowResult<List<UUID>>> = conn.proxy.startFlowDynamic(
            CreateInsurancePayments::class.java,
            insurancePaymentDto.toInsurancePaymentData()
        )
        // Wait for the flow to complete
        return flow.returnValue.getOrThrow().result
    }
}

class StubManawanPaymentService : ManawanPaymentService {

    private val paymentRepository: MutableMap<UUID, PaymentDto> = HashMap()

    override fun createsSchedulePayments(payments: List<CreatePaymentDto>): List<UUID>? {
        val manawanAccountId = UUID.randomUUID()
        return payments.map {
            val id = UUID.randomUUID()
            paymentRepository.put(
                id, PaymentDto(
                    id = id,
                    type = it.type,
                    tokenId = it.tokenId,
                    fromAccount = it.fromAccount,
                    toAccount = manawanAccountId,
                    scheduledAmount = it.scheduledAmount,
                    scheduledDate = it.scheduledDate,
                    state = PaymentState.SCHEDULED,
                    paidAmount = 0.0,
                    paidDate = null,
                    confirmedByUsername = null,
                    createdDate = LocalDate.now(),
                    updatedDate = LocalDate.now()
                )
            )
            id
        }
    }

    override fun listPayments(
        tokenId: UUID?,
        fromAccountId: UUID?,
        toAccountId: UUID?,
        state: PaymentState?,
        type: List<PaymentStatus>?
    ): List<PaymentDto> {
        // Convert input to a set of values to make sure only one is not null
        return if (tokenId != null) {
            paymentRepository.values.filter { it.tokenId == tokenId }
        } else if (fromAccountId != null) {
            paymentRepository.values.filter { it.fromAccount == fromAccountId }
        } else if (toAccountId != null) {
            paymentRepository.values.filter { it.toAccount == toAccountId }
        } else if (state != null) {
            paymentRepository.values.filter { it.state == state }
        } else {
            paymentRepository.values.toList()
        }
    }

    override fun confirmPayment(confirmation: PaymentConfirmation): UUID? {
        val payment: PaymentDto = paymentRepository.get(confirmation.id)!!
        paymentRepository.put(payment.id, payment.copy(state = PaymentState.CONFIRMED))
        return payment.id
    }

    override fun listTokenPayments(tokenId: UUID): List<PaymentDto> {
        return paymentRepository.values.filter { it.tokenId == tokenId }
    }

    override fun createPendingPayments(originatorId: UUID): List<UUID> {
        return emptyList()
    }

    override fun createLeasingPayments(originatorId: UUID): List<UUID> {
        return emptyList()
    }

    override fun listPayments(accountId: UUID, state: PaymentState, paymentStatus: PaymentStatus): List<PaymentDto>? =
        paymentRepository.values.filter { (it.fromAccount == accountId || it.toAccount == accountId) && (it.state == state && it.type == paymentStatus) }

    override fun createDefaultPayment(defaultPaymentDto: List<DefaultPaymentDto>): List<UUID>? {
        return emptyList()
    }

    override fun createInsurancePayment(insurancePaymentDto: List<InsurancePaymentDto>): List<UUID>? {
        return emptyList()
    }
}

class StubOriginatorPaymentService : OriginatorPaymentService {

    override fun createLeasingPayments(originatorId: UUID): List<UUID> {
        return emptyList()
    }

    override fun createDefaultPayment(defaultPaymentDto: List<DefaultPaymentDto>): List<UUID>? {
        return emptyList()
    }

    override fun createInsurancePayment(insurancePaymentDto: List<InsurancePaymentDto>): List<UUID>? {
        return emptyList()
    }
}

class StubInvestorPaymentService : InvestorPaymentService {
    override fun createRunningFeePayments(): List<UUID>? {
        return emptyList()
    }
}