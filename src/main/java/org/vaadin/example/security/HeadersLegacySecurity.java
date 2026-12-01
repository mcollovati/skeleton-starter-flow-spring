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
 * A policy written by hand without the nonce, as an application may have had
 * before it turned on the strict mode (the policy is the one the
 * {@code test-csp-strict-spring-security} module of Flow used before the PR).
 * Before the PR, Vaadin sent its own policy with its pages instead. Now Spring
 * Security sends this one, which blocks the inline scripts of the page.
 */
@Configuration
@EnableWebSecurity
@Profile(Cases.HEADERS_LEGACY)
public class HeadersLegacySecurity {

    public static final String POLICY = "default-src 'self'; form-action 'self'";

    @Bean
    SecurityFilterChain vaadinChain(HttpSecurity http) {
        http.headers(headers -> headers
                .contentSecurityPolicy(csp -> csp.policyDirectives(POLICY)));
        http.with(vaadin(), vaadin -> vaadin.loginView(LoginView.class));
        return http.build();
    }
}
