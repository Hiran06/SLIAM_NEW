package com.r3.ncr.cordapp.flows

import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.asset.AssetState
import java.util.UUID
import net.corda.core.contracts.StateAndRef
import net.corda.core.identity.CordaX500Name
import net.corda.core.node.services.Vault
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.builder
import net.corda.testing.common.internal.testNetworkParameters
import net.corda.testing.node.MockNetwork
import net.corda.testing.node.MockNetworkParameters
import net.corda.testing.node.StartedMockNode
import net.corda.testing.node.TestCordapp
import org.junit.After
import org.junit.Before

abstract class NetworkSetup() {

    lateinit var network: MockNetwork
    lateinit var ncrNode: StartedMockNode
    lateinit var clientNode: StartedMockNode
    val ledgerRepository get() = ncrNode.services.cordaService(LedgerRepository::class.java)

    @Before
    fun setup() {
        network = MockNetwork(
            MockNetworkParameters(
                cordappsForAllNodes = listOf(
                    TestCordapp.findCordapp("com.r3.ncr.cordapp.contracts"),
                    TestCordapp.findCordapp("com.r3.ncr.cordapp.flows")
                )
            ).withNetworkParameters(testNetworkParameters(minimumPlatformVersion = 4))
        )

        clientNode = network.createPartyNode(CordaX500Name("Client", "London", "GB"))
        ncrNode = network.createPartyNode(CordaX500Name("NCR", "London", "GB"))
        network.runNetwork()
    }

    @After
    fun tearDown() {
        if (::network.isInitialized) {
            network.stopNodes()
        }
    }

    fun StartedMockNode.findAllAssetState(): List<StateAndRef<AssetState>> {
        return services.vaultService.queryBy(AssetState::class.java).states
    }

    fun StartedMockNode.findAssetStateWithId(assetId: UUID): AssetState {
        val inputCriteria = QueryCriteria.VaultCustomQueryCriteria(builder {
            NcrSchemaV1.PersistentAsset::id.equal(assetId, true)
        }).and(QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED))

        return services.vaultService.queryBy(
            AssetState::class.java,
            inputCriteria
        ).states[0].state.data
    }

}