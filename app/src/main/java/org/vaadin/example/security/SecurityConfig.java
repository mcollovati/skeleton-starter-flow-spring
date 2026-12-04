package org.vaadin.example.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

import com.vaadin.flow.server.ContentSecurityPolicy;

import static com.vaadin.flow.spring.security.VaadinSecurityConfigurer.vaadin;

/**
 * Spring Security for the application. It sends Vaadin's strict Content
 * Security Policy, with the nonce that Spring Security creates for each
 * request, and the sources that the application needs beyond it.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) {
        http.with(vaadin(), vaadin -> vaadin.loginView(LoginView.class)
                .contentSecurityPolicy(SecurityConfig::addSources,
                        // First only report what the policy would block
                        config -> config.reportOnly()));
        return http.build();
    }

    private static void addSources(ContentSecurityPolicy policy) {
        // Google Fonts stylesheet of the app shell
        policy.addSources("style-src", "https://fonts.googleapis.com");
        policy.addSources("font-src", "https://fonts.gstatic.com");
        // External image on the reports view, and the host it redirects to
        policy.addSources("img-src", "https://picsum.photos",
                "https://fastly.picsum.photos");
        // OpenStreetMap IFrame on the reports view
        policy.addSources("frame-src", "https://www.openstreetmap.org");
        // maplibre: style and tiles, its stylesheet and its worker
        policy.addSources("connect-src", "https://demotiles.maplibre.org");
        policy.addSources("style-src", "https://unpkg.com");
        policy.addSources("worker-src", "blob:", "https://unpkg.com");
        // Replaces the X-Frame-Options header of the old configuration
        policy.addSources("frame-ancestors", "'self'");
    }

    @Bean
    UserDetailsService users() {
        return new InMemoryUserDetailsManager(
                User.withUsername("user").password("{noop}user").roles("USER")
                        .build(),
                User.withUsername("admin").password("{noop}admin")
                        .roles("USER", "ADMIN").build());
    }
}
