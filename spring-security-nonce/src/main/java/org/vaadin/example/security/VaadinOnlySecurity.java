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
 * Spring Security without a Content Security Policy. Spring Security creates
 * no nonce, so Vaadin creates its own and sends its own policy (production
 * mode only). (Same as with no Spring Security at all.)
 * <p>
 * Also used by the cases of vaadin/flow#27612 in the warn and off modes:
 * Vaadin sends its policy as report-only (warn) or nothing (off).
 */
@Configuration
@EnableWebSecurity
@Profile({ Cases.VAADIN_ONLY, Cases.WARN_VAADIN_ONLY, Cases.WARN_REPORT_URI,
        Cases.WARN_EXISTING_REPORT_ONLY, Cases.WARN_EXISTING_ENFORCED,
        Cases.OFF_VAADIN_ONLY, Cases.STRICT_REPORT_URI,
        Cases.STRICT_EXISTING_REPORT_ONLY, Cases.STRICT_EXISTING_ENFORCED })
public class VaadinOnlySecurity {

    @Bean
    SecurityFilterChain vaadinChain(HttpSecurity http) {
        http.with(vaadin(), vaadin -> vaadin.loginView(LoginView.class));
        return http.build();
    }
}
