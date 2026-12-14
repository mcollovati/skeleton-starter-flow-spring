package org.vaadin.example;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * The application configuration. Finds the views and
 * {@link org.vaadin.example.security.SecurityConfig}.
 */
@Configuration
@ComponentScan
public class AppConfig {
}
