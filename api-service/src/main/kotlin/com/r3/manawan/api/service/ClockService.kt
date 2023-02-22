package com.r3.manawan.api.service

import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.GetClockDate
import com.r3.manawan.cordapp.flows.SetClockFlow
import java.time.LocalDate
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.messaging.FlowHandle
import net.corda.core.utilities.getOrThrow

interface ClockService {
    fun setClock(date: String): List<String?>

    fun getClockDate(): List<LocalDate>
}

class ClockServiceImpl(private val conn: Set<CordaRPCConnection>): ClockService {

    override fun setClock(date: String):  List<String?> {
        val result = mutableListOf<String?>()
        conn.forEach {
            val flow: FlowHandle<FlowResult<String>> = it.proxy.startFlowDynamic(
                SetClockFlow::class.java,
                LocalDate.parse(date)
            )
            // Wait for the flow to complete
            val flowResult = flow.returnValue.getOrThrow()
            result.add(flowResult.result!!.toString())
        }
        return result
    }

    override fun getClockDate(): List<LocalDate> =
        conn.map {
            val flow: FlowHandle<FlowResult<LocalDate>> = it.proxy.startFlowDynamic(
                GetClockDate::class.java
            )
            // Wait for the flow to complete
            flow.returnValue.getOrThrow().result!!
        }

}