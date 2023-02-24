package com.r3.ncr.cordapp.flows.ncrtoken

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.BaseInitiator
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.localDate
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.NcrToken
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

        val manawanTokens = serviceHub.vaultService.queryBy(NcrToken::class.java,
            criteria = builder
            {
                QueryCriteria.VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentNcrToken::rampUpEnd.lessThanOrEqual(
                        serviceHub.localDate()
                    )
                )
            }).states

        // check if the NcrTokens have no BasisTokens
        val result = mutableListOf<UUID>()
        return FlowResult.Success(result)
    }
}
