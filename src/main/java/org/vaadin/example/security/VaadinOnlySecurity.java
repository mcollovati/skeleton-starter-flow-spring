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
 */
@Configuration
@EnableWebSecurity
@Profile(Cases.VAADIN_ONLY)
public class VaadinOnlySecurity {

    @Bean
    SecurityFilterChain vaadinChain(HttpSecurity http) {
        http.with(vaadin(), vaadin -> vaadin.loginView(LoginView.class));
        return http.build();
    }
}
