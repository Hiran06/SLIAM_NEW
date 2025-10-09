package com.r3.ncr.api.service

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import com.r3.ncr.api.dto.MCNSourceErrorResponse
import com.r3.ncr.api.dto.McnSourceResponse
import com.r3.ncr.api.enums.CustomerIDToMCNMap
import com.r3.ncr.api.exception.ExceptionMessages
import com.r3.ncr.api.exception.McnAPIException
import org.springframework.web.client.RestClient

interface MCNService {
    fun fetchMCNForUser(emailId: String): List<String>
}

open class MCNServiceImpl(
    private val restClient: RestClient?,
    private val isNCRInfra: Boolean
): MCNService {

    override fun fetchMCNForUser(emailId: String): List<String>{
        if(isNCRInfra) {
            try {
                val response = restClient!!.get()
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
                throw McnAPIException(me.message!!)
            }catch (e:Exception){
                throw McnAPIException(ExceptionMessages.INTERNAL_ERROR)
            }
        }else{
            return getMockMCN(emailId)
        }
    }

    private fun getMockMCN(emailId: String): List<String> {
        val mcn = CustomerIDToMCNMap.entries.firstOrNull { (it.emailId == emailId) }?.mcn
        if(mcn == null)
            return emptyList()
        else
            return listOf(mcn)
    }

}