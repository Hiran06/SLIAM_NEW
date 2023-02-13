package com.r3.manawan.cordapp.flows.manawantoken

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.localDate
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.states.BasisToken
import com.r3.manawan.cordapp.states.ManawanToken
import java.util.UUID
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.builder

@InitiatingFlow
@StartableByRPC
class BurnManawanTokensFlow : BaseInitiator<List<UUID>>() {

    @Suspendable
    override fun call(): FlowResult<List<UUID>> {

        val manawanTokens = serviceHub.vaultService.queryBy(ManawanToken::class.java,
            criteria = builder
            {
                QueryCriteria.VaultCustomQueryCriteria(
                    ManawanSchemaV1.PersistentManawanToken::rampUpEnd.lessThanOrEqual(
                        serviceHub.localDate()
                    )
                )
            }).states

        // check if the ManawanTokens have no BasisTokens
        val result = mutableListOf<UUID>()
        manawanTokens.forEach {
            val basisTokens = serviceHub.vaultService.queryBy(BasisToken::class.java,
                criteria = builder {
                    QueryCriteria.VaultCustomQueryCriteria(
                        ManawanSchemaV1.PersistentBasisToken::manawanToken.equal(it.state.data.id)
                    )
                }).states
            if (basisTokens.isEmpty()) {
                subFlow(BurnManawanToken(it.state.data.id))
                result.add(it.state.data.id)
            }

        }
        return FlowResult.Success(result)
    }
}
