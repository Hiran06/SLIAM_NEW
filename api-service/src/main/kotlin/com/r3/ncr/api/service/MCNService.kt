package com.r3.ncr.api.service

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import com.r3.ncr.api.dto.MCNSourceErrorResponse
import com.r3.ncr.api.dto.McnSourceResponse
import com.r3.ncr.api.enums.CustomerIDToMCNMap
import com.r3.ncr.api.exception.ExceptionMessages
import com.r3.ncr.api.exception.McnAPIException
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.web.client.RestClient

interface MCNService {
    fun fetchMCNForUser(emailId: String): List<String>
}

open class MCNServiceNCR(
    private val restClient: RestClient
): MCNService {
    val logger: Logger = LoggerFactory.getLogger(this::class.java)

    override fun fetchMCNForUser(emailId: String): List<String>{
        try {
            val response = restClient.get()
                .uri("users/me")
                .header("ao-api-key-user", emailId)
                .retrieve()
                .onStatus({ it.isError }) { _, res ->
                    val errorJson = res.body.readAllBytes().decodeToString()
                    val error = jacksonObjectMapper().readValue<MCNSourceErrorResponse>(errorJson ?: "{}")
                    throw McnAPIException(error.errors.body.joinToString(", "))
                }
                .body(McnSourceResponse::class.java)
            return response?.mcns ?: emptyList()
        }catch (me: McnAPIException){
            logger.error("Failed to fetch MCN: ${me.message}")
            throw McnAPIException(me.message!!)
        }catch (e:Exception){
            logger.error("MCN fetch Error: ${e.message}")
            throw McnAPIException(ExceptionMessages.INTERNAL_ERROR)
        }
    }
}

open class MCNServiceR3: MCNService {

    override fun fetchMCNForUser(emailId: String): List<String> {
        val mcn = CustomerIDToMCNMap.entries.firstOrNull { (it.emailId == emailId) }?.mcn
        if(mcn == null)
            return emptyList()
        else
            return mcn.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
    }

}