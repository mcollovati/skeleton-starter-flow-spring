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
 * The default policy of the strict mode, configured in Spring Security with
 * {@code VaadinSecurityConfigurer.contentSecurityPolicy()}.
 * <p>
 * Also used with {@code vaadin.contentSecurityPolicy=warn} and {@code off}
 * (profiles {@code configurer-warn}, {@code configurer-off}): the Javadoc says
 * the page is then blocked, because Vaadin puts no nonce on its scripts.
 */
@Configuration
@EnableWebSecurity
@Profile({ Cases.CONFIGURER, Cases.CONFIGURER_WARN, Cases.CONFIGURER_OFF })
public class ConfigurerSecurity {

    @Bean
    SecurityFilterChain vaadinChain(HttpSecurity http) {
        http.with(vaadin(), vaadin -> vaadin.loginView(LoginView.class)
                .contentSecurityPolicy());
        return http.build();
    }
}
