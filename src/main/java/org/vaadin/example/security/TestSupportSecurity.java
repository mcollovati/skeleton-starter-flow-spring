package org.vaadin.example.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Lets the browser post violation reports and the tests read them and the
 * logged warnings without a login (see {@code CspReportController}). The chain
 * matches only these paths, so it does not change what the cases test.
 */
@Configuration
public class TestSupportSecurity {

    @Bean
    @Order(0)
    SecurityFilterChain testSupportChain(HttpSecurity http) {
        http.securityMatcher(Cases.REPORT_PATH, Cases.WARNINGS_PATH)
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .csrf(AbstractHttpConfigurer::disable);
        return http.build();
    }
}
