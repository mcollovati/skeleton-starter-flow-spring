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
 * The configurer with a policy that the application changes. The main view
 * shows an image from {@code http://127.0.0.1:<port>}, which is another origin
 * than {@code http://localhost:<port>}: it only loads because of the added
 * {@code img-src} source.
 */
@Configuration
@EnableWebSecurity
@Profile(Cases.CONFIGURER_CUSTOM)
public class ConfigurerCustomSecurity {

    public static final String EXTRA_IMG_SRC = "http://127.0.0.1:*";

    @Bean
    SecurityFilterChain vaadinChain(HttpSecurity http) {
        http.with(vaadin(),
                vaadin -> vaadin.loginView(LoginView.class)
                        .contentSecurityPolicy(policy -> policy
                                .addSources("img-src", EXTRA_IMG_SRC)
                                .setDirective("form-action", "'self'")));
        return http.build();
    }
}
