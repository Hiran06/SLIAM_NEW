package com.r3.ncr.api.service

import com.r3.ncr.api.dto.McnSourceResponse
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import com.r3.ncr.api.enums.CustomerIDToMCNMap
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.web.client.RestClient

interface UserInfoService {
    fun userInfo(authentication: JwtAuthenticationToken): Map<String, Any?>
}

open class UserInfoServiceImpl(
    private val restClient: RestClient?,
    private val isNCRInfra: Boolean
): UserInfoService {
    val logger: Logger = LoggerFactory.getLogger(this::class.java)

    private fun fetchMCNForUser(emailId: String): List<String>{
        if(isNCRInfra) {
            val response = restClient!!.get()
                .uri("users/me")
                .header("ao-api-key-user", emailId)
                .retrieve()
                .body(McnSourceResponse::class.java)

            return response?.mcns ?: emptyList()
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

    override fun userInfo(authentication: JwtAuthenticationToken): Map<String, Any?> {
        val jwt = authentication.token
        logger.info("Jwt Token Claims==>$jwt")

        val roles = jwt.getClaimAsStringList("roles") ?: run {
            val roles = jwt.getClaimAsString("roles")
            roles?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList()
        }


        val name = jwt.getClaimAsString("name")
            ?: listOfNotNull(
                jwt.getClaimAsString("given_name"),
                jwt.getClaimAsString("family_name")
            ).joinToString(" ").takeIf { it.isNotBlank() }


        val emailId = jwt.getClaimAsString("unique_name")
            ?: jwt.getClaimAsString("preferred_username")
            ?: jwt.getClaimAsString("username")
            ?: jwt.getClaimAsString("emails") // Some B2C policies return array under "emails"
            ?: jwt.getClaimAsString("email")

        val mcns = fetchMCNForUser(emailId.toString())

        return mapOf(
            "name" to name,
            "roles" to roles,
            "emailId" to emailId,
            "mcns" to mcns
        )
    }

}