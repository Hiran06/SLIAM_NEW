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

    override fun configure(http: HttpSecurity) {
        super.configure(http)

        http.csrf().disable()
            .authorizeRequests()
            .antMatchers("/login*").permitAll()
            .antMatchers("/logout*").permitAll()
            .anyRequest().authenticated()

        //http.authorizeRequests()
            //.antMatchers("/authenticated/admin*").hasAuthority(SecurityRole.NCR_ADMIN.roleName)
           // .antMatchers("/login**").permitAll()
            //.and().authenticationProvider(getKeycloakAuthenticationProvider())
    }


}

