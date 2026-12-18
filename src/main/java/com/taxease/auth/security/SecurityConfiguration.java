package com.taxease.auth.security;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfiguration {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JsonAuthenticationEntryPoint entryPoint,
                                            @Value("${mode:mysql}") String mode) throws Exception {
        boolean h2Mode = "h2".equalsIgnoreCase(mode);
        if (h2Mode) {
            http.headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));
        }
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> {
                    authorize.requestMatchers("/api/auth/signup", "/api/auth/login",
                            "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html",
                            "/actuator/health", "/actuator/health/**", "/actuator/info").permitAll();
                    if (h2Mode) {
                        authorize.requestMatchers("/h2-console/**").permitAll();
                    }
                    authorize.anyRequest().authenticated();
                })
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(entryPoint))
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .authenticationEntryPoint(entryPoint)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(this::authenticationFrom)))
                .build();
    }

    private UserAuthenticationToken authenticationFrom(Jwt jwt) {
        try {
            Long userId = Long.valueOf(jwt.getSubject());
            return new UserAuthenticationToken(userId, jwt, List.of(new SimpleGrantedAuthority("SCOPE_user")));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("JWT subject must be a user ID", exception);
        }
    }
}
