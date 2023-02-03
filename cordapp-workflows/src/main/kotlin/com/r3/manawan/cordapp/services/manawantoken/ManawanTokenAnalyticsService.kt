package com.r3.manawan.cordapp.services.manawantoken

import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.states.BasisToken
import com.r3.manawan.cordapp.states.ManawanToken
import java.util.UUID
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.serialization.SingletonSerializeAsToken

@CordaService
class ManawanTokenAnalyticsService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun calculateAverageWeightedCrefo(manawanToken: UUID): Double {
        val inputCriteria = VaultCustomQueryCriteria(
            ManawanSchemaV1.PersistentBasisToken::manawanToken.equal(manawanToken)
        )

        val basisTokens = serviceHub.vaultService.queryBy<BasisToken>(inputCriteria).states
        if (basisTokens.isEmpty()) return 0.0
        val sumCrefo = basisTokens.sumBy { it.state.data.customerCrefoScore }

        return sumCrefo.toDouble() / basisTokens.size.toDouble()
    }

    fun calculateRunningFee(manawanToken: ManawanToken): Double {
        return manawanToken.notionalValue?.let {
            (manawanToken.notionalValue!!) * ((manawanToken.runningFeePercent) * 0.01)
        } ?: return 0.0
    }
}