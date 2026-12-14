package org.vaadin.example.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;
import org.vaadin.example.views.LoginView;

import com.vaadin.flow.spring.SpringSecurityConfiguration;
import com.vaadin.flow.spring.security.VaadinSecurityConfigurer;

/**
 * Spring Security with {@link VaadinSecurityConfigurer}, without Spring Boot.
 * <p>
 * {@link SpringSecurityConfiguration} (vaadin/flow#27806) registers the beans
 * that {@link VaadinSecurityConfigurer} needs, as Boot's
 * {@code SpringSecurityAutoConfiguration} does in a Spring Boot app.
 */
@Configuration
@EnableWebSecurity
@Import(SpringSecurityConfiguration.class)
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
