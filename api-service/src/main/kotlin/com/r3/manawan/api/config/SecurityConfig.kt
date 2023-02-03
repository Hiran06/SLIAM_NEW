package com.r3.manawan.api.config

import org.keycloak.adapters.springboot.KeycloakSpringBootConfigResolver
import org.keycloak.adapters.springsecurity.KeycloakConfiguration
import org.keycloak.adapters.springsecurity.authentication.KeycloakAuthenticationProvider
import org.keycloak.adapters.springsecurity.config.KeycloakWebSecurityConfigurerAdapter
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.core.authority.mapping.SimpleAuthorityMapper
import org.springframework.security.core.session.SessionRegistryImpl
import org.springframework.security.web.authentication.session.RegisterSessionAuthenticationStrategy
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy

enum class SecurityRole(val roleName: String) {
    manawan_ADMIN("manawan-admin"),
    manawan_ONBOARDER("manawan-onboarder"),
    manawan_INVESTOR("manawan-investor"),
    manawan_ASSET_ORIGINATOR("manawan-asset-originator")
    ;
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

    override fun configure(http: HttpSecurity) {
        super.configure(http)
        http.authorizeRequests()
            .antMatchers("/authenticated/admin*").hasAuthority(SecurityRole.manawan_ADMIN.roleName)
            .antMatchers("/authenticated/onboarder*").hasAuthority(SecurityRole.manawan_ONBOARDER.roleName)
            .antMatchers("/authenticated/investor*").hasAuthority(SecurityRole.manawan_INVESTOR.roleName)
            .anyRequest().permitAll()
            .and().csrf().disable()
    }
}
