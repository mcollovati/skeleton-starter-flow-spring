package org.vaadin.example;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import com.vaadin.flow.spring.SpringSecurityConfiguration;
import com.vaadin.flow.spring.security.VaadinSecurityConfigurer;

/** Spring MVC and the usual Vaadin security setup, nothing special. */
@Configuration
@ComponentScan
@EnableWebMvc
@EnableWebSecurity
@Import(SpringSecurityConfiguration.class)
public class AppConfig {

    @Bean
    public SecurityFilterChain vaadinSecurityFilterChain(HttpSecurity http)
            throws Exception {
        return http.with(VaadinSecurityConfigurer.vaadin(), vaadin -> {
        }).build();
    }
}
