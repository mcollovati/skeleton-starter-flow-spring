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
 * A policy written by hand that only stops framing, a common use of a policy.
 * Spring Security creates a nonce, so Vaadin sends no policy of its own: a page
 * in the strict mode runs with no restriction on its scripts.
 */
@Configuration
@EnableWebSecurity
@Profile(Cases.HEADERS_FRAME_ANCESTORS)
public class HeadersFrameAncestorsSecurity {

    public static final String POLICY = "frame-ancestors 'self'";

    @Bean
    SecurityFilterChain vaadinChain(HttpSecurity http) {
        http.headers(headers -> headers
                .contentSecurityPolicy(csp -> csp.policyDirectives(POLICY)));
        http.with(vaadin(), vaadin -> vaadin.loginView(LoginView.class));
        return http.build();
    }
}
