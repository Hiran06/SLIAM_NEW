package com.r3.ncr.api.config

import org.keycloak.adapters.springsecurity.KeycloakConfiguration
import org.keycloak.adapters.springsecurity.authentication.KeycloakAuthenticationProvider
import org.keycloak.adapters.springsecurity.config.KeycloakWebSecurityConfigurerAdapter
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.annotation.Bean
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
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

    override fun configure(http: HttpSecurity) {
        super.configure(http)
        http.cors().and().csrf().disable()
            .cors().configurationSource(corsConfigurationSource()).and()
            //.sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS).and()
            .authorizeRequests()
            .antMatchers(HttpMethod.GET, "/customers**").hasAnyAuthority(SecurityRole.NCR_ADMIN.roleName)
            .antMatchers(HttpMethod.GET, "/customers/**").hasAnyAuthority(SecurityRole.NCR_CLIENT.roleName, SecurityRole.NCR_ADMIN.roleName)
            .antMatchers(HttpMethod.GET, "/users/profile**","/users/reset-credential**").hasAnyAuthority(SecurityRole.NCR_CLIENT.roleName, SecurityRole.NCR_ADMIN.roleName)
            .antMatchers("/logout**", "/assets**","/assets/**","/contracts**",
                "/contracts/**","/sites**","/sites/**").hasAnyAuthority(SecurityRole.NCR_CLIENT.roleName, SecurityRole.NCR_ADMIN.roleName)
            .antMatchers("/login", "/refreshAccessToken","/logout").permitAll()
            .antMatchers("/impex**", "/impex/**","/users/**/reset-credential**").hasAuthority(SecurityRole.NCR_ADMIN.roleName)
            .anyRequest().hasAuthority(SecurityRole.NCR_ADMIN.roleName)
    }

    /*override fun configure(http: HttpSecurity) {
        super.configure(http)
        http.cors().and().csrf().disable()
            .cors().configurationSource(corsConfigurationSource()).and()
            .authorizeRequests()
            .antMatchers().permitAll()
            .anyRequest().permitAll()
    }*/

    @Bean
    open fun corsConfigurationSource(): CorsConfigurationSource {
        val source = UrlBasedCorsConfigurationSource()
        val config = CorsConfiguration()
        config.allowedOrigins = listOf ("localhost:3000","*");
        config.allowCredentials = true
        config.allowedHeaders = listOf<String> ("Content-Type", "X-Requested-With","Access-Control-Expose-Headers","X-Total-Count", "X-PAGE-Count", "Authorization")
        config.exposedHeaders = listOf<String> ("Access-Control-Expose-Headers","X-Total-Count", "X-PAGE-Count")
        config.allowedMethods = listOf<String>("POST", "PUT", "GET", "DELETE", "PATCH")
        source.registerCorsConfiguration("/**", config);
        return source;
    }

}

