package com.route.notification.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class SecurityConfig {

    private final SecurityErrorHandler securityErrorHandler;
    private final JwtService jwtService;
    private final ObjectMapper objectMapper;
    private final String internalKey;

    public SecurityConfig(SecurityErrorHandler securityErrorHandler,
                          JwtService jwtService,
                          ObjectMapper objectMapper,
                          @Value("${app.internal-key}") String internalKey) {
        this.securityErrorHandler = securityErrorHandler;
        this.jwtService = jwtService;
        this.objectMapper = objectMapper;
        this.internalKey = internalKey;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/internal/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated()
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(securityErrorHandler)
                        .accessDeniedHandler(securityErrorHandler)
                )
                // 31.7: X-Internal-Key check for /internal/** (runs first)
                .addFilterBefore(new InternalKeyFilter(internalKey, objectMapper), UsernamePasswordAuthenticationFilter.class)
                // JWT check for the user endpoints
                .addFilterBefore(new JwtAuthenticationFilter(jwtService), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /** No users live here; this empty manager stops Spring Boot from generating a default password. */
    @Bean
    public UserDetailsService userDetailsService() {
        return new InMemoryUserDetailsManager();
    }
}