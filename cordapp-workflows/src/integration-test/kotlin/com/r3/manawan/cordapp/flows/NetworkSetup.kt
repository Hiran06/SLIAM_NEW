package com.r3.manawan.cordapp.flows

import com.r3.manawan.cordapp.ManawanTokenDataBuilder
import com.r3.manawan.cordapp.flows.accounts.CreateNewManawanAccountFlow
import com.r3.manawan.cordapp.flows.accounts.CreateNewInvestorAccountFlow
import com.r3.manawan.cordapp.flows.accounts.CreateNewOriginatorAccountFlow
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.services.ManawanRepository
import com.r3.manawan.cordapp.states.BasisToken
import com.r3.manawan.cordapp.states.BurnReason
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.Payment
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import java.time.LocalDate
import java.util.UUID
import net.corda.core.contracts.StateAndRef
import net.corda.core.identity.CordaX500Name
import net.corda.core.node.services.Vault
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.Sort
import net.corda.core.node.services.vault.SortAttribute
import net.corda.core.node.services.vault.builder
import net.corda.testing.common.internal.testNetworkParameters
import net.corda.testing.node.MockNetwork
import net.corda.testing.node.MockNetworkParameters
import net.corda.testing.node.StartedMockNode
import net.corda.testing.node.TestCordapp
import org.junit.After
import org.junit.Before

abstract class NetworkSetup(private val withAccounts: Boolean = true) {

    lateinit var network: MockNetwork
    lateinit var investor: StartedMockNode
    lateinit var originator: StartedMockNode
    lateinit var manawan: StartedMockNode
    val manawanRepository get() = manawan.services.cordaService(ManawanRepository::class.java)
    val investorRepository get() = investor.services.cordaService(ManawanRepository::class.java)
    val originatorRepository get() = originator.services.cordaService(ManawanRepository::class.java)
    lateinit var originatorAccount1: UUID
    lateinit var originatorAccount2: UUID
    lateinit var originatorAccount3: UUID

    @Before
    fun setup() {
        network = MockNetwork(
            MockNetworkParameters(
                cordappsForAllNodes = listOf(
                    TestCordapp.findCordapp("com.r3.manawan.cordapp.contracts"),
                    TestCordapp.findCordapp("com.r3.manawan.cordapp.flows"),
                    TestCordapp.findCordapp("com.r3.corda.lib.accounts.contracts"),
                    TestCordapp.findCordapp("com.r3.corda.lib.accounts.workflows"),
                    TestCordapp.findCordapp("com.r3.corda.lib.ci")
                )
            ).withNetworkParameters(testNetworkParameters(minimumPlatformVersion = 4))
        )

        investor = network.createPartyNode(CordaX500Name("Investor", "Manawan", "DE"))
        originator = network.createPartyNode(CordaX500Name("Originator", "Manawan", "DE"))
        manawan = network.createPartyNode(CordaX500Name("Manawan", "Manawan", "DE"))
        network.runNetwork()

        if (withAccounts) {
            // Create required accounts
            val manawanFuture = manawan.startFlow(CreateNewManawanAccountFlow())
            val investorFuture = investor.startFlow(CreateNewInvestorAccountFlow(ManawanTokenDataBuilder().investorName))
            val origFuture1 = originator.startFlow(CreateNewOriginatorAccountFlow("Originator1"))
            val origFuture2 = originator.startFlow(CreateNewOriginatorAccountFlow("Originator2"))
            val origFuture3 = originator.startFlow(CreateNewOriginatorAccountFlow("Originator3"))
            network.runNetwork()

            manawanFuture.get()
            investorFuture.get()
            originatorAccount1 = origFuture1.get()
            originatorAccount2 = origFuture2.get()
            originatorAccount3 = origFuture3.get()
            network.runNetwork()
        }
    }

    @After
    fun tearDown() {
        if (::network.isInitialized) {
            network.stopNodes()
        }
    }

    fun StartedMockNode.findBasisTokenWithId(id: UUID): BasisToken {
        val inputCriteria = QueryCriteria.VaultCustomQueryCriteria(builder {
            ManawanSchemaV1.PersistentBasisToken::uuid.equal(id, true)
        }).and(QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED))

        return services.vaultService.queryBy(
            BasisToken::class.java,
            inputCriteria
        ).states[0].state.data
    }

    fun StartedMockNode.findOldestScheduledPaymentById(id: UUID): StateAndRef<Payment>? {
        val inputCriteria = QueryCriteria.VaultCustomQueryCriteria(builder {
            ManawanSchemaV1.PersistentPayment::tokenId.equal(id, true)
        }).and(QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED))

        val scheduledPayments = services.vaultService.queryBy(Payment::class.java, inputCriteria).states

        val earliestPayment =
            scheduledPayments.stream().map { it.state.data.scheduledDate }.min(LocalDate::compareTo).get()
        return scheduledPayments.firstOrNull { it.state.data.scheduledDate == earliestPayment }
    }

    fun StartedMockNode.findPaymentById(id: UUID): StateAndRef<Payment>? {
        val inputCriteria = QueryCriteria.VaultCustomQueryCriteria(builder {
            ManawanSchemaV1.PersistentPayment::uuid.equal(id, true)
        }).and(QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED))

        return services.vaultService.queryBy(Payment::class.java, inputCriteria).states.firstOrNull()
    }

    fun StartedMockNode.findAllBasisTokens(accountId: UUID? = null): List<StateAndRef<BasisToken>> {
        var inputCriteria = QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED)
        if (accountId != null) {
            inputCriteria = inputCriteria.withExternalIds(listOf(accountId))
        }
        return services.vaultService.queryBy(
            BasisToken::class.java,
            inputCriteria
        ).states
    }

    fun StartedMockNode.findBasisTokenWithId(accountId: UUID? = null, id: UUID): BasisToken {
        var inputCriteria = QueryCriteria.VaultCustomQueryCriteria(builder {
            ManawanSchemaV1.PersistentBasisToken::uuid.equal(id, true)
        }).and(QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED))
        if (accountId != null) {
            inputCriteria = inputCriteria.and(QueryCriteria.VaultQueryCriteria().withExternalIds(listOf(accountId)))
        }

        return services.vaultService.queryBy(
            BasisToken::class.java,
            inputCriteria
        ).states[0].state.data
    }

    fun StartedMockNode.findManawanTokenWithId(accountId: UUID? = null, id: UUID): ManawanToken {
        var inputCriteria = QueryCriteria.VaultCustomQueryCriteria(builder {
            ManawanSchemaV1.PersistentManawanToken::uuid.equal(id, true)
        }).and(QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED))
        if (accountId != null) {
            inputCriteria = inputCriteria.and(QueryCriteria.VaultQueryCriteria().withExternalIds(listOf(accountId)))
        }

        return services.vaultService.queryBy(
            ManawanToken::class.java,
            inputCriteria
        ).states[0].state.data
    }

    fun StartedMockNode.findManawanStateAndRefWithId(accountId: UUID? = null, id: UUID): StateAndRef<ManawanToken> {
        var inputCriteria = QueryCriteria.VaultCustomQueryCriteria(builder {
            ManawanSchemaV1.PersistentManawanToken::uuid.equal(id, true)
        }).and(QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED))
        if (accountId != null) {
            inputCriteria = inputCriteria.and(QueryCriteria.VaultQueryCriteria().withExternalIds(listOf(accountId)))
        }

        return services.vaultService.queryBy(
            ManawanToken::class.java,
            inputCriteria
        ).states[0]
    }

    fun StartedMockNode.findAllPaymentForBasisToken(id: UUID): List<StateAndRef<Payment>> {
        val inputCriteria = QueryCriteria.VaultCustomQueryCriteria(builder {
            ManawanSchemaV1.PersistentPayment::tokenId.equal(id, true)
        }).and(QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED))

        return services.vaultService.queryBy(Payment::class.java, inputCriteria).states
    }

    fun StartedMockNode.findBurnReasonsForBasisToken(id: UUID): List<StateAndRef<BurnReason>> {
        val inputCriteria = QueryCriteria.VaultCustomQueryCriteria(builder {
            ManawanSchemaV1.PersistentBurnReason::basisTokenId.equal(id, true)
        }).and(QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED))

        return services.vaultService.queryBy(BurnReason::class.java, inputCriteria).states
    }

    fun StartedMockNode.findScheduledLeasingPaymentsById(id: UUID): List<StateAndRef<Payment>> {
        val inputCriteria = QueryCriteria.VaultCustomQueryCriteria(builder {
            ManawanSchemaV1.PersistentPayment::tokenId.equal(id, true)
        }).and(QueryCriteria.VaultCustomQueryCriteria(builder {
            ManawanSchemaV1.PersistentPayment::state.equal(PaymentState.SCHEDULED, true)
        })).and(QueryCriteria.VaultCustomQueryCriteria(builder {
            ManawanSchemaV1.PersistentPayment::type.equal(PaymentStatus.LEASING_PAYMENT, true)
        })).and(QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED))

        return services.vaultService.queryBy(Payment::class.java, inputCriteria).states
    }

    fun StartedMockNode.findAmortisationPaymentsById(manawanTokenId: UUID): List<StateAndRef<Payment>> =
        manawan.services.vaultService.queryBy(
            Payment::class.java,
            QueryCriteria.VaultCustomQueryCriteria(builder {
                ManawanSchemaV1.PersistentPayment::tokenId.equal(manawanTokenId, true)
            }).and(QueryCriteria.VaultCustomQueryCriteria(builder {
                ManawanSchemaV1.PersistentPayment::type.equal(PaymentStatus.AMORTISATION_PAYMENT)
            })).and(QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED)),
            sorting = Sort(
                listOf(
                    Sort.SortColumn(
                        SortAttribute.Custom(ManawanSchemaV1.PersistentPayment::class.java, "scheduledDate"),
                        Sort.Direction.ASC
                    )
                )
            )
        ).states

}