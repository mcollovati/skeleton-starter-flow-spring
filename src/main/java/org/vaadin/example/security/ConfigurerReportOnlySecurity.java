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
 * The configurer with {@code reportOnly()}, as an application may try before
 * it enforces the policy. Spring Security still creates the nonce, so Vaadin
 * sends no policy of its own: a page in the strict mode is sent without an
 * enforced policy.
 */
@Configuration
@EnableWebSecurity
@Profile(Cases.CONFIGURER_REPORT_ONLY)
public class ConfigurerReportOnlySecurity {

    @Bean
    SecurityFilterChain vaadinChain(HttpSecurity http) {
        http.with(vaadin(), vaadin -> vaadin.loginView(LoginView.class)
                .contentSecurityPolicy(policy -> {
                }, config -> config.reportOnly()));
        return http.build();
    }
}
