package org.vaadin.example.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

import static com.vaadin.flow.spring.security.VaadinSecurityConfigurer.vaadin;

/**
 * Spring Security for the application. Before the migration, it also sends
 * the application's own Content-Security-Policy header, which only
 * restricts framing.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) {
        http.headers(headers -> headers.contentSecurityPolicy(
                csp -> csp.policyDirectives("frame-ancestors 'self'")));
        // Scripts that the reports view loads from the server
        http.authorizeHttpRequests(
                auth -> auth.requestMatchers("/js/**").permitAll());
        http.with(vaadin(), vaadin -> vaadin.loginView(LoginView.class));
        return http.build();
    }

    @Bean
    UserDetailsService users() {
        return new InMemoryUserDetailsManager(
                User.withUsername("user").password("{noop}user").roles("USER")
                        .build(),
                User.withUsername("admin").password("{noop}admin")
                        .roles("USER", "ADMIN").build());
    }
}
