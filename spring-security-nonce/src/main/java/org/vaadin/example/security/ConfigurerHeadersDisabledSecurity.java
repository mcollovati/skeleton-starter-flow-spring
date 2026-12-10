package org.vaadin.example.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.vaadin.example.views.LoginView;

import static com.vaadin.flow.spring.security.VaadinSecurityConfigurer.vaadin;

/**
 * The application turned off the headers of Spring Security, for example
 * because a reverse proxy sets them, and then uses the configurer. The
 * configurer calls {@code http.headers()} again in {@code init()}: does that
 * bring back the default headers (X-Frame-Options, X-Content-Type-Options,
 * Cache-Control...)?
 */
@Configuration
@EnableWebSecurity
@Profile(Cases.CONFIGURER_HEADERS_DISABLED)
public class ConfigurerHeadersDisabledSecurity {

    @Bean
    SecurityFilterChain vaadinChain(HttpSecurity http) {
        http.headers(AbstractHttpConfigurer::disable);
        http.with(vaadin(), vaadin -> vaadin.loginView(LoginView.class)
                .contentSecurityPolicy());
        return http.build();
    }
}
