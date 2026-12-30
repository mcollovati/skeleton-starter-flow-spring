package org.vaadin.example.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;
import org.vaadin.example.views.LoginView;

import com.vaadin.flow.spring.security.NavigationAccessControlConfigurer;
import com.vaadin.flow.spring.security.VaadinSecurityConfigurer;

/**
 * The usual Vaadin security setup, the same for all three apps. Spring Security
 * writes its headers when the response is committed, which is what a forward in
 * Tomcat 11 can break.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain vaadinSecurityFilterChain(HttpSecurity http)
            throws Exception {
        // The endpoints of Spring MVC and the probe, with and without /ui
        http.authorizeHttpRequests(rules -> rules
                .requestMatchers("/api/**", "/files/**", "/excluded/**",
                        "/public.txt", "/probe/**", "/*/public.txt",
                        "/*/probe/**", "/error")
                .permitAll());
        return http.with(VaadinSecurityConfigurer.vaadin(),
                vaadin -> vaadin.loginView(LoginView.class)).build();
    }

    @Bean
    public NavigationAccessControlConfigurer navigationAccessControlConfigurer() {
        return new NavigationAccessControlConfigurer()
                .withAnnotatedViewAccessChecker();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return Users.create();
    }
}
