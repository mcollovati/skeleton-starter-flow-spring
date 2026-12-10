package org.vaadin.example.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.NegatedRequestMatcher;
import org.vaadin.example.views.LoginView;

import static com.vaadin.flow.spring.security.VaadinSecurityConfigurer.vaadin;

/**
 * The configurer, with a request matcher that leaves out {@code /no-policy}.
 * The PR says a Vaadin page of that path then has the nonce of Spring Security
 * on its scripts and no policy at all: Vaadin does not send its own one in
 * place of it.
 */
@Configuration
@EnableWebSecurity
@Profile(Cases.CONFIGURER_MATCHER)
public class ConfigurerMatcherSecurity {

    @Bean
    SecurityFilterChain vaadinChain(HttpSecurity http) {
        http.with(vaadin(), vaadin -> vaadin.loginView(LoginView.class)
                .contentSecurityPolicy(policy -> {
                }, config -> config.requestMatcher(new NegatedRequestMatcher(
                        PathPatternRequestMatcher.withDefaults()
                                .matcher("/" + Cases.NO_POLICY_PATH)))));
        return http.build();
    }
}
