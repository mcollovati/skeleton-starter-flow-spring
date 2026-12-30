package org.vaadin.example;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.PropertySource;

import com.vaadin.flow.spring.SpringSecurityConfiguration;
import com.vaadin.flow.spring.annotation.EnableVaadin;

/**
 * The root application context. The {@code web} and {@code api} packages belong
 * to the context of the {@code DispatcherServlet}.
 */
@Configuration
@PropertySource("classpath:app.properties")
@ComponentScan(excludeFilters = @ComponentScan.Filter(type = FilterType.REGEX, pattern = "org\\.vaadin\\.example\\.(web|api)\\..*"))
@EnableVaadin("org.vaadin.example")
@Import(SpringSecurityConfiguration.class)
public class AppConfig {
}
