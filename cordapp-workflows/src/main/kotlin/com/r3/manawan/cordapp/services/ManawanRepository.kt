package com.r3.manawan.cordapp.services

import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.BasisToken
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.Payment
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import java.util.UUID
import kotlin.reflect.KProperty1
import net.corda.core.contracts.ContractState
import net.corda.core.contracts.StateAndRef
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.node.services.Vault
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.Builder.greaterThanOrEqual
import net.corda.core.node.services.vault.Builder.notNull
import net.corda.core.node.services.vault.PageSpecification
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.builder
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import net.corda.core.serialization.SingletonSerializeAsToken

@CordaService
class ManawanRepository(val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun findStateAndRefByIdPayment(uuid: UUID): StateAndRef<Payment>? =
        customQuerySingle(ManawanSchemaV1.PersistentPayment::uuid, uuid)

    fun findStateAndRefByIdBasisToken(uuid: UUID): StateAndRef<BasisToken>? =
        customQuerySingle(ManawanSchemaV1.PersistentBasisToken::uuid, uuid)

    fun findAllStateAndRefForPayments(): List<StateAndRef<Payment>> = queryAll()

    fun findAllStateAndRefForManawanToken(): List<StateAndRef<ManawanToken>> = queryAll()

    fun findAllByAccountId(uuid: UUID): List<StateAndRef<Payment>> =
        queryAll(
            QueryCriteria.VaultQueryCriteria().withStatus(Vault.StateStatus.UNCONSUMED).withExternalIds(listOf(uuid))
        )

    fun findAllLatePaymentsByTokenId(uuid: UUID, lateDays: Int = 1): List<StateAndRef<Payment>> =
        queryAll(
            QueryCriteria.VaultCustomQueryCriteria(
                ManawanSchemaV1.PersistentPayment::tokenId.equal(uuid),
                Vault.StateStatus.ALL
            ).and(
                QueryCriteria.VaultCustomQueryCriteria(
                    ManawanSchemaV1.PersistentPayment::paymentLateDays.greaterThanOrEqual(
                        lateDays
                    ), Vault.StateStatus.ALL
                )
            )
        )

    fun findAllByStateForAccount(state: PaymentState, uuid: UUID): List<StateAndRef<Payment>> {
        val criteria = builder {
            QueryCriteria.VaultCustomQueryCriteria(ManawanSchemaV1.PersistentPayment::state.equal(state)).and(
                QueryCriteria.VaultQueryCriteria().withStatus(Vault.StateStatus.UNCONSUMED)
                    .withExternalIds(listOf(uuid))
            )
        }
        return queryAll(criteria)
    }

    fun findAllByTypeForAccount(type: PaymentStatus, uuid: UUID): List<StateAndRef<Payment>> {
        val criteria = builder {
            QueryCriteria.VaultCustomQueryCriteria(ManawanSchemaV1.PersistentPayment::type.equal(type)).and(
                QueryCriteria.VaultQueryCriteria().withStatus(Vault.StateStatus.UNCONSUMED)
                    .withExternalIds(listOf(uuid))
            )
        }
        return queryAll(criteria)
    }

    fun findAllApprovedAndNonNullNotionalTokens(): List<StateAndRef<ManawanToken>> = queryAll(
        QueryCriteria.VaultCustomQueryCriteria(
            ManawanSchemaV1.PersistentManawanToken::approvalStatus.equal(ApprovalStatus.APPROVED)
        ).and(
            QueryCriteria.VaultCustomQueryCriteria(
                ManawanSchemaV1.PersistentManawanToken::notionalValue.notNull()
            )
        )
    )

    fun findAllApprovedTokens(): List<StateAndRef<ManawanToken>> = queryAll(
        QueryCriteria.VaultCustomQueryCriteria(
            ManawanSchemaV1.PersistentManawanToken::approvalStatus.equal(
                ApprovalStatus.APPROVED
            )
        )
    )

    fun findPaymentStateAndRefForAccount(uuid: UUID, account: UUID): StateAndRef<Payment>? {
        return querySingle(QueryCriteria.VaultCustomQueryCriteria(
            ManawanSchemaV1.PersistentPayment::uuid.equal(uuid)
        ).and(
            QueryCriteria.VaultCustomQueryCriteria(
                ManawanSchemaV1.PersistentPayment::fromAccount.equal(account)
            )))
    }

    inline fun <reified S : QueryableState, T : PersistentState, V : Any> customQuerySingle(
        column: KProperty1<T, V?>,
        value: V
    ): StateAndRef<S>? {
        val expression = builder { column.equal(value, false) }
        val criteria = QueryCriteria.VaultCustomQueryCriteria(expression = expression)
        return querySingle(criteria)
    }

    inline fun <reified S : ContractState> querySingle(criteria: QueryCriteria): StateAndRef<S>? =
        serviceHub.vaultService
            .queryBy<S>(criteria, paging = PageSpecification(1, 2))
            .states.singleOrNull()

    inline fun <reified S : ContractState> queryAll(
        criteria: QueryCriteria = QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED)
    ): List<StateAndRef<S>> = serviceHub.vaultService.queryBy<S>(criteria = criteria).states

}