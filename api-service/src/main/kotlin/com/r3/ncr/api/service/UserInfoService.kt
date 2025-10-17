package com.r3.ncr.api.service

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.slf4j.Logger
import org.slf4j.LoggerFactory

interface UserInfoService {
    fun userInfo(authentication: JwtAuthenticationToken): Map<String, Any?>
}

open class UserInfoServiceImpl(
    private val mcnService: MCNService
) : UserInfoService {
    val logger: Logger = LoggerFactory.getLogger(this::class.java)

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

        var mcns = emptyList<String>()
        if(!(roles.contains("ncr-admin") || roles.contains("ncr-user"))) {
            mcns = mcnService.fetchMCNForUser(emailId.toString())
        }

        return mapOf(
            "name" to name,
            "roles" to roles,
            "emailId" to emailId,
            "mcns" to mcns
        )
    }

}