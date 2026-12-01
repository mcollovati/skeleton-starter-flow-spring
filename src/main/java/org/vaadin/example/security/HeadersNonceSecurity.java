package org.vaadin.example.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.vaadin.example.views.LoginView;

import static com.vaadin.flow.spring.security.VaadinSecurityConfigurer.vaadin;

/**
 * A policy written by hand in Spring Security with the {@code {nonce}}
 * placeholder, without the configurer.
 */
@Configuration
@EnableWebSecurity
@Profile(Cases.HEADERS_NONCE)
public class HeadersNonceSecurity {

    public static final String POLICY = "script-src 'nonce-{nonce}' 'strict-dynamic'; "
            + "object-src 'none'; base-uri 'self'";

    @Bean
    SecurityFilterChain vaadinChain(HttpSecurity http) {
        http.headers(headers -> headers
                .contentSecurityPolicy(csp -> csp.policyDirectives(POLICY)));
        http.with(vaadin(), vaadin -> vaadin.loginView(LoginView.class));
        return http.build();
    }
}
