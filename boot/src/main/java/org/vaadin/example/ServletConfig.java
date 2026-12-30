package org.vaadin.example;

import jakarta.servlet.Filter;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.web.SecurityFilterChain;

import com.vaadin.flow.spring.SpringServlet;

/**
 * The ways a Spring Boot app can change how the Vaadin servlet is registered.
 * Without any {@code app.*} property, Vaadin registers its servlet itself, from
 * {@code vaadin.url-mapping}.
 */
@Configuration
public class ServletConfig {

    /**
     * The app's own registration. Vaadin's registration backs off. The mapping
     * does not come from {@code vaadin.url-mapping}.
     */
    @Bean
    @ConditionalOnProperty(ServletMappings.SERVLET_MAPPING)
    public ServletRegistrationBean<SpringServlet> appVaadinServlet(
            ApplicationContext context, Environment environment) {
        ServletRegistrationBean<SpringServlet> registration = new ServletRegistrationBean<>(
                new SpringServlet(context, false),
                ServletMappings.get(environment, null));
        registration.setName("appVaadinServlet");
        registration.setAsyncSupported(true);
        registration.setLoadOnStartup(
                ServletMappings.loadOnStartup(environment));
        return registration;
    }

    /**
     * A second Vaadin servlet. A {@code ServletRegistrationBean<SpringServlet>}
     * would replace Vaadin's own servlet, so this uses an initializer.
     */
    @Bean
    @ConditionalOnProperty(ServletMappings.SECOND_MAPPING)
    public ServletContextInitializer secondVaadinServlet(
            ApplicationContext context, Environment environment) {
        return servletContext -> ServletMappings
                .addSecondServlet(servletContext, context, environment);
    }

    /**
     * A servlet filter that needs the security filter chain. Spring Boot
     * creates all filter and servlet beans before it registers the first one,
     * so the chain is built before the Vaadin servlet is registered.
     */
    @Bean
    @ConditionalOnProperty("app.early-filter")
    public FilterRegistrationBean<Filter> earlyFilter(
            SecurityFilterChain securityFilterChain) {
        FilterRegistrationBean<Filter> registration = new FilterRegistrationBean<>(
                (request, response, chain) -> {
                    request.setAttribute("filters",
                            securityFilterChain.getFilters().size());
                    chain.doFilter(request, response);
                });
        registration.setName("earlyFilter");
        return registration;
    }
}
