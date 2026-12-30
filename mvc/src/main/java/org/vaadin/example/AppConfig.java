package org.vaadin.example;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import com.vaadin.flow.spring.SpringSecurityConfiguration;

/** Finds the views and the security configuration of the common module. */
@Configuration
@ComponentScan
@Import(SpringSecurityConfiguration.class)
public class AppConfig {
}
