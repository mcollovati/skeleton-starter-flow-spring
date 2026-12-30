package org.vaadin.example.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;
import org.vaadin.example.views.LoginView;

import com.vaadin.flow.spring.security.NavigationAccessControlConfigurer;
import com.vaadin.flow.spring.security.VaadinSecurityConfigurer;

/**
 * The usual Vaadin security setup, the same for all three apps. It never names
 * the mapping of the Vaadin servlet, except for the path rules below.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Set to a path such as {@code /ui} to protect the views with path rules
     * ({@code RoutePathAccessChecker}) instead of their annotations. Use an
     * empty value for the root mapping.
     */
    public static final String PATH_RULES = "app.path-rules-prefix";

    @Bean
    public SecurityFilterChain vaadinSecurityFilterChain(HttpSecurity http,
            Environment environment) throws Exception {
        String prefix = environment.getProperty(PATH_RULES);
        if (prefix != null) {
            http.authorizeHttpRequests(rules -> rules
                    .requestMatchers(prefix + "/admin").hasRole("ADMIN")
                    .requestMatchers(prefix + "/private").authenticated()
                    .requestMatchers(prefix + "/", prefix + "/login")
                    .permitAll());
        }
        // Only the custom app has a REST API
        http.authorizeHttpRequests(
                rules -> rules.requestMatchers("/api/**").authenticated());
        return http.with(VaadinSecurityConfigurer.vaadin(),
                vaadin -> vaadin.loginView(LoginView.class)).build();
    }

    @Bean
    public NavigationAccessControlConfigurer navigationAccessControlConfigurer(
            Environment environment) {
        NavigationAccessControlConfigurer configurer = new NavigationAccessControlConfigurer();
        return environment.getProperty(PATH_RULES) != null
                ? configurer.withRoutePathAccessChecker()
                : configurer.withAnnotatedViewAccessChecker();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return Users.create();
    }
}
