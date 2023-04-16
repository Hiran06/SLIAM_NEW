package com.r3.ncr.api.config

import org.keycloak.adapters.springsecurity.KeycloakConfiguration
import org.keycloak.adapters.springsecurity.authentication.KeycloakAuthenticationProvider
import org.keycloak.adapters.springsecurity.config.KeycloakWebSecurityConfigurerAdapter
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.annotation.Bean
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.core.authority.mapping.SimpleAuthorityMapper
import org.springframework.security.core.session.SessionRegistryImpl
import org.springframework.security.web.authentication.session.RegisterSessionAuthenticationStrategy
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource

enum class SecurityRole(val roleName: String) {
    NCR_ADMIN("ncr-admin"),
    NCR_CLIENT("ncr-client")
}

enum class UserGroup(val groupName: String) {
    NCR_GROUP("ncr"),
    NCR_CLIENT_GROUP("ncr-clients")
}


@KeycloakConfiguration
@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true)
open class SecurityConfig : KeycloakWebSecurityConfigurerAdapter() {

    @Autowired
    @Throws(Exception::class)
    fun configureGlobal(auth: AuthenticationManagerBuilder) {
//        val keycloakAuthenticationProvider = keycloakAuthenticationProvider()
//        auth.authenticationProvider(keycloakAuthenticationProvider)
        auth.authenticationProvider(getKeycloakAuthenticationProvider())
    }

    private fun getKeycloakAuthenticationProvider(): KeycloakAuthenticationProvider? {
        val authenticationProvider = keycloakAuthenticationProvider()
        val mapper = SimpleAuthorityMapper()
        mapper.setPrefix("")
        authenticationProvider.setGrantedAuthoritiesMapper(mapper)
        return authenticationProvider
    }

    @Bean
    override fun sessionAuthenticationStrategy(): SessionAuthenticationStrategy? {
        return RegisterSessionAuthenticationStrategy(SessionRegistryImpl())
    }

    /*override fun configure(http: HttpSecurity) {
        super.configure(http)
        http.authorizeRequests()
            .antMatchers("/authenticated/admin*").hasAuthority(SecurityRole.manawan_ADMIN.roleName)
            .antMatchers("/authenticated/onboarder*").hasAuthority(SecurityRole.manawan_ONBOARDER.roleName)
            .antMatchers("/authenticated/investor*").hasAuthority(SecurityRole.manawan_INVESTOR.roleName)
            .anyRequest().permitAll()
            .and().csrf().disable()
    }*/

    override fun configure(http: HttpSecurity) {
        super.configure(http)
        http.cors().and().csrf().disable()
            .cors().configurationSource(corsConfigurationSource()).and()
            .authorizeRequests()
            .antMatchers("/","/login", "/refreshAccessToken").permitAll()
            .anyRequest().permitAll()
    }
    @Bean
    open fun corsConfigurationSource(): CorsConfigurationSource {
        val source = UrlBasedCorsConfigurationSource()
        val config = CorsConfiguration()
        config.allowedOrigins = listOf ("localhost:3000","*");
        config.allowCredentials = true
        config.allowedHeaders = listOf<String> ("Content-Type", "X-Requested-With","Access-Control-Expose-Headers","X-Total-Count", "X-PAGE-Count")
        config.exposedHeaders = listOf<String> ("Access-Control-Expose-Headers","X-Total-Count", "X-PAGE-Count")
        config.allowedMethods = listOf<String>("POST", "PUT", "GET", "DELETE", "PATCH")
        source.registerCorsConfiguration("/**", config);
        return source;
    }

}

