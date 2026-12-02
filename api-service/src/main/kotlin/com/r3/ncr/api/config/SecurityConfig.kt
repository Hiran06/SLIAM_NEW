package com.r3.ncr.api.config

import com.nimbusds.jwt.JWTParser
import com.r3.ncr.api.corda.CorsConfig
import com.r3.ncr.api.dto.CustomAccessDeniedHandler
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator
import org.springframework.security.oauth2.core.OAuth2Error
import org.springframework.security.oauth2.core.OAuth2TokenValidator
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtDecoders
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter
import org.springframework.security.web.SecurityFilterChain
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.UrlBasedCorsConfigurationSource

enum class SecurityRole(val roleName: String) {
    NCR_ADMIN("ncr-admin"),
    NCR_CLIENT("ncr-client"),
    NCR_USER("ncr-user")
}

enum class UserGroup(val groupName: String) {
    NCR_GROUP("ncr"),
    NCR_CLIENT_GROUP("ncr-clients")
}

const val SYSTEM_USER = "system"


@EnableWebSecurity
@EnableMethodSecurity
@Configuration
open class SecurityConfig(private val accessDeniedHandler: CustomAccessDeniedHandler,
                          private val corsConfig: CorsConfig,private val aadConfig: AzureADConfig) {

    private val logger: Logger = LoggerFactory.getLogger(SecurityConfig::class.java)

    @Bean
    open fun jwtAuthenticationConverter(): JwtAuthenticationConverter {
        val converter = JwtAuthenticationConverter()
        converter.setJwtGrantedAuthoritiesConverter { jwt ->
            val authorities = mutableListOf<GrantedAuthority>()
            val roles = jwt.getClaimAsStringList("roles")
            logger.debug("Extracted roles from JWT: {}", roles)
            roles?.forEach { role ->
                 authorities.add(SimpleGrantedAuthority(role))
            }
            authorities
        }
        return converter
    }

    @Bean
    open fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .cors { it.configurationSource(corsConfigurationSource()) }
            .csrf { it.disable() }
            .headers { it.frameOptions { frame -> frame.sameOrigin() } }
            .authorizeHttpRequests { authorize -> authorize
                // Public endpoints
                .requestMatchers("/login", "/refreshAccessToken", "/logout", "/userinfo","/token-exchange","/api/authorities").permitAll()
                .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/metrics", "/actuator/metrics/**").permitAll()
                .requestMatchers("/actuator/**").denyAll()

                // Protected endpoints
                .requestMatchers(HttpMethod.GET, "/customers/**").hasAnyAuthority(SecurityRole.NCR_CLIENT.roleName, SecurityRole.NCR_ADMIN.roleName,
                    SecurityRole.NCR_USER.roleName)

                .requestMatchers(HttpMethod.GET, "/users/profile/**", "/users/reset-credential/**")
                .hasAnyAuthority(SecurityRole.NCR_CLIENT.roleName, SecurityRole.NCR_ADMIN.roleName)
                .requestMatchers("/assets/servicetag/control-panel/**","/assets/siteName/control-panel/**","/assets/control-panel/**").hasAnyAuthority(SecurityRole.NCR_ADMIN.roleName)

                // MAC Request control panel is admin-only
                .requestMatchers("/manual-update-requests/control-panel/**").hasAuthority(SecurityRole.NCR_ADMIN.roleName)
                .requestMatchers(HttpMethod.POST, "/manual-update-requests").hasAnyAuthority(SecurityRole.NCR_CLIENT.roleName, SecurityRole.NCR_ADMIN.roleName, SecurityRole.NCR_USER.roleName)

                // Admin-only audit endpoints
                .requestMatchers(HttpMethod.POST, "/assets/trigger-audit").hasAuthority(SecurityRole.NCR_ADMIN.roleName)

                .requestMatchers(
                    "/assets/**"
                ).hasAnyAuthority(SecurityRole.NCR_CLIENT.roleName, SecurityRole.NCR_ADMIN.roleName, SecurityRole.NCR_USER.roleName)

                .requestMatchers(HttpMethod.GET, "/sites/search").hasAnyAuthority(SecurityRole.NCR_CLIENT.roleName, SecurityRole.NCR_ADMIN.roleName, SecurityRole.NCR_USER.roleName)

                .requestMatchers(
                    "/contracts/**",
                    "/sites/**",
                    "/customer-map/**",
                    "/audit-log/customer-map"
                ).hasAnyAuthority(SecurityRole.NCR_CLIENT.roleName, SecurityRole.NCR_ADMIN.roleName)

                .requestMatchers(HttpMethod.GET, "/impex/manual/download")
                .hasAnyAuthority(SecurityRole.NCR_CLIENT.roleName, SecurityRole.NCR_ADMIN.roleName, SecurityRole.NCR_USER.roleName)

                .requestMatchers("/data/reset", "/impex/**","/api/welcomeAdmin")
                .hasAuthority(SecurityRole.NCR_ADMIN.roleName)

                .requestMatchers("/api/welcomeUser")
                .hasAuthority(SecurityRole.NCR_CLIENT.roleName)

                // Everything else
                .anyRequest().hasAuthority(SecurityRole.NCR_ADMIN.roleName)
            }
            .oauth2ResourceServer { it.jwt { jwt -> jwt.decoder(jwtDecoder()) } }

        return http.build()
    }

    private fun corsConfigurationSource(): UrlBasedCorsConfigurationSource {
        val configuration = CorsConfiguration()
        configuration.allowedOrigins = corsConfig.allowedOrigins
        configuration.allowedMethods = listOf("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
        configuration.allowedHeaders = listOf<String> ("Content-Type", "X-Requested-With","Access-Control-Expose-Headers","X-Total-Count", "X-PAGE-Count", "Authorization","x-xsrf-token")
        configuration.allowCredentials = true
        configuration.exposedHeaders = listOf<String> ("Access-Control-Expose-Headers","X-Total-Count", "X-PAGE-Count","Authorization")
        val source = UrlBasedCorsConfigurationSource()
        source.registerCorsConfiguration("/**", configuration)
        return source
    }

    @Bean
    open fun jwtDecoder(): JwtDecoder {
        val audienceValidator = audienceValidator()
        return JwtDecoder { tokenValue ->
            try {
                // Parse token to extract issuer (from claims)
                val jwtParser = JWTParser.parse(tokenValue)
                val claims = jwtParser.jwtClaimsSet
                val issuerFromToken = claims.issuer
                    ?: throw IllegalArgumentException("Missing issuer in token")

                logger.debug("Issuer from JWT token ==> $issuerFromToken")
                val isB2C = issuerFromToken.contains(aadConfig.b2cDomain, ignoreCase = true)

                val decoder: NimbusJwtDecoder = if (isB2C) {
                    // Use JWKS for B2C (policy-specific)
                    val jwkSetUri =
                        "https://${aadConfig.b2cTenantName}.b2clogin.com/${aadConfig.b2cTenantName}.onmicrosoft.com/discovery/v2.0/keys?p=${aadConfig.b2cPolicy}"
                    NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build().apply {
                        // Custom validator: check iss == claim from token
                        val issuerValidator = OAuth2TokenValidator<Jwt> { jwt ->
                            if (jwt.claims["iss"] == issuerFromToken) {
                                OAuth2TokenValidatorResult.success()
                            } else {
                                OAuth2TokenValidatorResult.failure(
                                    OAuth2Error("invalid_token", "The iss claim is not valid", null)
                                )
                            }
                        }

                        this.setJwtValidator(
                            DelegatingOAuth2TokenValidator(
                                listOf(audienceValidator, issuerValidator)
                            )
                        )
                    }
                } else {
                    // For Azure AD, we can use issuer-based discovery
                    JwtDecoders.fromOidcIssuerLocation(issuerFromToken) as NimbusJwtDecoder
                }

                // Decode
                decoder.decode(tokenValue)
            } catch (e: Exception) {
                throw IllegalStateException("JWT decoding failed: ${e.message}", e)
            }
        }
    }

    // Custom validator to check if the 'aud'(clientId) claim is in our allowed list
    private fun audienceValidator(): OAuth2TokenValidator<Jwt> {
        return OAuth2TokenValidator<Jwt> { jwt ->
            val audiences: List<String> = jwt.audience.toList()
            if (audiences.any { it in aadConfig.clientIdList }) {
                OAuth2TokenValidatorResult.success()
            } else {
                val error = OAuth2Error("invalid_token", "The required audience is missing or invalid.", null)
                OAuth2TokenValidatorResult.failure(error)
            }
        }
    }

}
