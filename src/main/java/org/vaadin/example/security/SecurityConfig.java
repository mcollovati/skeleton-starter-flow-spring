package org.vaadin.example.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;
import org.vaadin.example.views.LoginView;

import com.vaadin.flow.spring.security.VaadinSecurityConfigurer;

/**
 * The usual Vaadin security setup: {@link VaadinSecurityConfigurer} with a
 * Flow login view.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain vaadinSecurityFilterChain(HttpSecurity http)
            throws Exception {
        return http.with(VaadinSecurityConfigurer.vaadin(),
                vaadin -> vaadin.loginView(LoginView.class)).build();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return Users.create();
    }
}
