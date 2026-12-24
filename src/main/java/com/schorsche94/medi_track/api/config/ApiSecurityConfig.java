package com.schorsche94.medi_track.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.http.HttpMethod;

@Configuration
public class ApiSecurityConfig {

    private static final String READ_SCOPE = "SCOPE_medi-track.read";
    private static final String WRITE_SCOPE = "SCOPE_medi-track.write";

    @Bean
    SecurityFilterChain apiSecurityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/v1/**").hasAuthority(READ_SCOPE)
                        .requestMatchers(HttpMethod.HEAD, "/v1/**").hasAuthority(READ_SCOPE)
                        .requestMatchers(HttpMethod.POST, "/v1/**").hasAuthority(WRITE_SCOPE)
                        .requestMatchers(HttpMethod.PUT, "/v1/**").hasAuthority(WRITE_SCOPE)
                        .requestMatchers(HttpMethod.PATCH, "/v1/**").hasAuthority(WRITE_SCOPE)
                        .requestMatchers(HttpMethod.DELETE, "/v1/**").hasAuthority(WRITE_SCOPE)
                        .requestMatchers("/v1/**").denyAll()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
                .build();
    }
}
