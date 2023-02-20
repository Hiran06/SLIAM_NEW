package com.r3.ncr.cordapp.services.manawantoken

import com.r3.ncr.cordapp.states.NcrToken
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.serialization.SingletonSerializeAsToken

@CordaService
class ManawanTokenAnalyticsService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun calculateRunningFee(manawanToken: NcrToken): Double {
        return manawanToken.notionalValue?.let {
            (manawanToken.notionalValue!!) * ((manawanToken.runningFeePercent) * 0.01)
        } ?: return 0.0
    }
}