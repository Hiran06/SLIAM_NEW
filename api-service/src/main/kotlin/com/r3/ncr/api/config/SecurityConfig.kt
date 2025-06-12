package com.r3.ncr.api.config

import com.r3.ncr.api.corda.CorsConfig
import com.r3.ncr.api.dto.CustomAccessDeniedHandler
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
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
            logger.info("Extracted roles from JWT: {}", roles)
            roles?.forEach { role ->
                logger.info("role iteration--$role")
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
            .authorizeHttpRequests { authorize ->
                authorize
                    .requestMatchers(AntPathRequestMatcher("/login"), AntPathRequestMatcher("/refreshAccessToken"), AntPathRequestMatcher("/logout"), AntPathRequestMatcher("/h2-console/**"),AntPathRequestMatcher("/actuator/health")).permitAll()
                    .antMatchers(HttpMethod.GET, "/customers**").hasAnyAuthority(SecurityRole.NCR_ADMIN.roleName)
                    .antMatchers(HttpMethod.GET, "/customers/**").hasAnyAuthority(SecurityRole.NCR_CLIENT.roleName, SecurityRole.NCR_ADMIN.roleName)
                    .antMatchers(HttpMethod.GET, "/users/profile**","/users/reset-credential**").hasAnyAuthority(SecurityRole.NCR_CLIENT.roleName, SecurityRole.NCR_ADMIN.roleName)
                    .antMatchers("/logout**", "/assets**","/assets/**","/contracts**",
                        "/contracts/**","/sites**","/sites/**, /customer-map**, /customer-map/**").hasAnyAuthority(SecurityRole.NCR_CLIENT.roleName, SecurityRole.NCR_ADMIN.roleName)
                    .antMatchers("/login", "/refreshAccessToken","/logout", "/h2-console/**").permitAll()
                    .antMatchers("/impex**", "/impex/**","/users/**/reset-credential**","/**/impex/**").hasAnyAuthority(SecurityRole.NCR_ADMIN.roleName)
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
        configuration.allowedMethods = listOf("GET", "POST", "PUT", "DELETE")
        configuration.allowedHeaders = listOf<String> ("Content-Type", "X-Requested-With","Access-Control-Expose-Headers","X-Total-Count", "X-PAGE-Count", "Authorization","x-xsrf-token")
        configuration.allowCredentials = true
        configuration.exposedHeaders = listOf<String> ("Access-Control-Expose-Headers","X-Total-Count", "X-PAGE-Count","Authorization")
        val source = UrlBasedCorsConfigurationSource()
        source.registerCorsConfiguration("/**", configuration)
        return source
    }


}