package com.r3.ncr.api.config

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
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.util.matcher.AntPathRequestMatcher
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.UrlBasedCorsConfigurationSource


enum class SecurityRole(val roleName: String) {
    NCR_ADMIN("ncr-admin"),
    NCR_CLIENT("ncr-client")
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
                          private val corsConfig: CorsConfig) {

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
                .requestMatchers("/login", "/refreshAccessToken", "/logout", "/h2-console/**", "/actuator/**", "/userinfo").permitAll()

                // Protected endpoints
                .requestMatchers(HttpMethod.GET, "/customers/**").hasAnyAuthority(SecurityRole.NCR_CLIENT.roleName, SecurityRole.NCR_ADMIN.roleName)

                .requestMatchers(HttpMethod.GET, "/users/profile/**", "/users/reset-credential/**")
                .hasAnyAuthority(SecurityRole.NCR_CLIENT.roleName, SecurityRole.NCR_ADMIN.roleName)
                .requestMatchers("/assets/servicetag/control-panel/**").hasAnyAuthority(SecurityRole.NCR_ADMIN.roleName)

                .requestMatchers(
                    "/assets/**",
                    "/contracts/**",
                    "/sites/**",
                    "/customer-map/**",
                    "/audit-log/customer-map"
                ).hasAnyAuthority(SecurityRole.NCR_CLIENT.roleName, SecurityRole.NCR_ADMIN.roleName)

                .requestMatchers("/data/reset", "/impex/**", "/users/**/reset-credential**", "/**/impex/**")
                .hasAuthority(SecurityRole.NCR_ADMIN.roleName)

                // Everything else
                .anyRequest().hasAuthority(SecurityRole.NCR_ADMIN.roleName)
            }
            .oauth2ResourceServer { oauth2 ->
                oauth2.jwt { jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()) }
            }.exceptionHandling { it.accessDeniedHandler(accessDeniedHandler) } // Set the custom handler

        return http.build()
    }

    private fun corsConfigurationSource(): UrlBasedCorsConfigurationSource {
        val configuration = CorsConfiguration()
        logger.info("CORSAllowedOrigins -->${corsConfig.allowedOrigins}")
        //configuration.allowedOrigins = listOf("http://localhost:3000", "https://ui.ncr-staging.r3-ps.com","https://ui.ncr-uat.r3-ps.com","https://ui.ncr-preprod.r3-ps.co.uk")
        configuration.allowedOrigins = corsConfig.allowedOrigins
        configuration.allowedMethods = listOf("GET", "POST", "PUT", "DELETE","OPTIONS")
        configuration.allowedHeaders = listOf<String> ("Content-Type", "X-Requested-With","Access-Control-Expose-Headers","X-Total-Count", "X-PAGE-Count", "Authorization","x-xsrf-token","x-servicetag-all-count","x-servicetag-completed-count","x-servicetag-overwritten-count","x-servicetag-pendingsync-count","x-servicetag-recentlyupdated-count")
        configuration.allowCredentials = true
        configuration.exposedHeaders = listOf<String> ("Access-Control-Expose-Headers","X-Total-Count", "X-PAGE-Count","Authorization","x-servicetag-all-count","x-servicetag-completed-count","x-servicetag-overwritten-count","x-servicetag-pendingsync-count","x-servicetag-recentlyupdated-count")
        val source = UrlBasedCorsConfigurationSource()
        source.registerCorsConfiguration("/**", configuration)
        return source
    }


}
