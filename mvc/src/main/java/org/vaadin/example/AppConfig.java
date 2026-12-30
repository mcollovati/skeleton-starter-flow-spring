package org.vaadin.example;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.PropertySource;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import com.vaadin.flow.spring.SpringSecurityConfiguration;

/** Finds the views, the endpoints and the security setup of common. */
@Configuration
@PropertySource("classpath:app.properties")
@ComponentScan
@EnableWebMvc
@Import(SpringSecurityConfiguration.class)
public class AppConfig {
}
