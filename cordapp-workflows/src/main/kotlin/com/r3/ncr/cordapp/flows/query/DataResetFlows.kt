package com.r3.ncr.cordapp.flows.query

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.StatusCode
import net.corda.core.flows.FlowException
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.StartableByRPC
import javax.persistence.*

object DataResetFlows {

    @StartableByRPC
    class ResetOnLedgerData(private val truncateTableNames: String) : FlowLogic<StatusCode>() {
        @Suspendable
        override fun call(): StatusCode {
            logger.debug("DataResetFlows truncateTableNames =>$truncateTableNames")
            try {
                return serviceHub.withEntityManager {
                    val sql = "TRUNCATE TABLE $truncateTableNames CASCADE"
                    createNativeQuery(sql).executeUpdate()
                    logger.debug ( "Successfully truncated the table: $truncateTableNames")
                    StatusCode.SUCCESS
                }
            } catch (e: Exception) {
                throw FlowException("Error truncating the table: ${e.message}", e)
            }
        }
    }

}