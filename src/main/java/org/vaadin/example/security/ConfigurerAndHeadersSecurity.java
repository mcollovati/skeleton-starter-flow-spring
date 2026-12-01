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
 * A policy set with {@code http.headers()}, both before and after the
 * configurer. The Javadoc says the configurer replaces it. The policy of
 * {@code http.headers()} has {@code sandbox}, which no other policy has.
 */
@Configuration
@EnableWebSecurity
@Profile(Cases.CONFIGURER_AND_HEADERS)
public class ConfigurerAndHeadersSecurity {

    public static final String HEADERS_POLICY = "default-src 'self'; sandbox";

    @Bean
    SecurityFilterChain vaadinChain(HttpSecurity http) {
        http.headers(headers -> headers.contentSecurityPolicy(
                csp -> csp.policyDirectives(HEADERS_POLICY)));
        http.with(vaadin(), vaadin -> vaadin.loginView(LoginView.class)
                .contentSecurityPolicy());
        // Again after the configurer: the configurer applies its policy in
        // init(), which runs when the chain is built, after this call
        http.headers(headers -> headers.contentSecurityPolicy(
                csp -> csp.policyDirectives(HEADERS_POLICY)));
        return http.build();
    }
}
