package org.vaadin.example.nobundle.security;

import static com.vaadin.flow.spring.security.VaadinSecurityConfigurer.vaadin;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer.AuthorizedUrl;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Profile security (vaadin/flow#28173): Spring Security sends the policy of
 * the strict mode with {@code VaadinSecurityConfigurer.contentSecurityPolicy()}.
 * It is enforced only in production mode with the mode strict, and
 * report-only otherwise. In production mode the mode comes from the build
 * (contentSecurityPolicy of the plugin) and the override, so a build with
 * strict and no override must enforce it.
 * <p>
 * No login: every request and every view is allowed, so that /mode opens.
 */
@Configuration
@EnableWebSecurity
public class ModeSecurity {

    @Bean
    SecurityFilterChain vaadinChain(HttpSecurity http) {
        http.with(vaadin(), vaadin -> vaadin.enableNavigationAccessControl(false)
                .anyRequest(AuthorizedUrl::permitAll).contentSecurityPolicy());
        return http.build();
    }
}
