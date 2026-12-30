package org.vaadin.example.api;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.vaadin.example.web.ApiController;
import org.vaadin.example.web.WebConfig;

/** The child context of the {@code DispatcherServlet}. */
@Configuration
@EnableWebMvc
@Import({ ApiController.class, WebConfig.class })
public class ApiConfig {
}
