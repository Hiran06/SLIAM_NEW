package com.r3.manawan.cordapp.services

import com.r3.manawan.cordapp.flows.localDate
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenFinderService
import com.r3.manawan.cordapp.states.BasisToken
import com.r3.manawan.cordapp.states.PaymentData
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import java.time.LocalDate
import java.util.UUID
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.Builder.notNull
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.node.services.vault.builder
import net.corda.core.serialization.SingletonSerializeAsToken

@CordaService
class CalculatePendingPaymentService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun calculatePerManawanTokenAndOriginator(manawanAccount: UUID, originatorId: UUID): List<PaymentData> {
        // filter by Originator
        val inputCriteria = VaultCustomQueryCriteria(
            ManawanSchemaV1.PersistentBasisToken::manawanToken.notNull()
        ).and(VaultCustomQueryCriteria(
            ManawanSchemaV1.PersistentBasisToken::originatorId.equal(originatorId)
        ))
        // sum of assetPurchasePrice per manawanToken
        val sum = builder {
            ManawanSchemaV1.PersistentBasisToken::totalClaim.sum(
                groupByColumns = listOf(
                    ManawanSchemaV1.PersistentBasisToken::manawanToken
                )
            )
        }
        val sumCriteria = VaultCustomQueryCriteria(sum)

        // filter the tokens created the last week - created with the weekly file upload now
        val datesCriteria = VaultCustomQueryCriteria(
                ManawanSchemaV1.PersistentBasisToken::createdDate.equal(
                    serviceHub.localDate()
                )
            )

        // result contains sum(price) and manawanTokenId
        val result: List<Any> = serviceHub.vaultService.queryBy<BasisToken>(
            inputCriteria.and(sumCriteria).and(datesCriteria)
        ).otherResults

        val payments = mutableListOf<PaymentData>()
        for (i in result.indices step 2) {
            val manawanTokenId = UUID.fromString(result[i + 1].toString())
            val finderService: ManawanTokenFinderService = serviceHub.cordaService(ManawanTokenFinderService::class.java)
            val manawanToken = finderService.findStateAndRefById(manawanTokenId).state.data
            // scheduled amount = sum(BT total claim) * (1 - discount rate)
            payments.add(
                PaymentData(
                    state = PaymentState.SCHEDULED,
                    type = PaymentStatus.INVESTMENT_RELEASE,
                    tokenId = UUID.fromString(result[i + 1].toString()),
                    fromAccount = manawanAccount,
                    toAccount = originatorId,
                    scheduledDate = LocalDate.now(),
                    scheduledAmount = result[i].toString().toDouble() * (1 - manawanToken.discountPercent * 0.01)
                )
            )
        }

        return payments
    }
}
