package com.agrilink.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Disables Spring Security's auto-generated HTTP Basic password prompt.
 *
 * Without this bean, Spring Boot sees spring-security on the classpath and
 * generates a random password shown in the console — causing the browser
 * to show a login dialog for ALL URLs including Swagger UI.
 *
 * Our JwtAuthFilter (GlobalFilter, order=-1) handles authentication.
 * Spring Security here just needs to stay out of the way.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)   // removes the password popup
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)   // removes the /login redirect
                .authorizeExchange(auth -> auth.anyExchange().permitAll()) // allow all — JwtAuthFilter handles auth
                .build();
    }
}
