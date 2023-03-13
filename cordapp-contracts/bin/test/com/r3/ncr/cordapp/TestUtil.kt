package com.r3.ncr.cordapp

import java.util.UUID
import net.corda.core.identity.Party

data class AssetBuilder(
    var owner: Party,
    var client: Party,
    var id: UUID = UUID.randomUUID()
) {

    fun withId(id: UUID): AssetBuilder {
        this.id = id
        return this
    }

    /*fun build(): Asset {
        return Asset (
            owner = owner,
            client = client,
            id = id,
            assetType = assetType
        )
    }*/
}