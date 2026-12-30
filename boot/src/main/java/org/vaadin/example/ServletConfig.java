package org.vaadin.example;

import jakarta.servlet.MultipartConfigElement;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.error.ErrorPage;
import org.springframework.boot.web.error.ErrorPageRegistrar;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.ShallowEtagHeaderFilter;
import org.vaadin.example.probe.DispatchTrace;

import com.vaadin.flow.spring.SpringBootAutoConfiguration;
import com.vaadin.flow.spring.SpringServlet;
import com.vaadin.flow.spring.VaadinConfigurationProperties;

/** The servlets, filters and error pages of the Spring Boot app. */
@Configuration
public class ServletConfig {

    /**
     * The app's own Vaadin servlet, as in the chapter "Customizing Vaadin
     * Servlet and Service" of the documentation. The app can give it a name.
     */
    @Bean
    @ConditionalOnProperty(Settings.SERVLET_NAME)
    public ServletRegistrationBean<SpringServlet> appVaadinServlet(
            ObjectProvider<MultipartConfigElement> multipartConfig,
            VaadinConfigurationProperties properties,
            ApplicationContext context, Environment environment) {
        ServletRegistrationBean<SpringServlet> registration = SpringBootAutoConfiguration
                .configureServletRegistrationBean(multipartConfig, properties,
                        new AppServlet(context));
        registration
                .setName(environment.getRequiredProperty(Settings.SERVLET_NAME));
        return registration;
    }

    public static class AppServlet extends SpringServlet {
        public AppServlet(ApplicationContext context) {
            super(context, true);
        }
    }

    /**
     * A {@code ServletRegistrationBean<SpringServlet>} would replace Vaadin's
     * own servlet, so the second servlet uses an initializer.
     */
    @Bean
    public ServletContextInitializer secondVaadinServlet(
            ApplicationContext context, Environment environment) {
        return servletContext -> SecondServlet.register(servletContext,
                context, environment);
    }

    @Bean
    public FilterRegistrationBean<DispatchTrace> dispatchTrace() {
        FilterRegistrationBean<DispatchTrace> registration = new FilterRegistrationBean<>(
                new DispatchTrace());
        registration.setDispatcherTypes(DispatchTrace.TYPES);
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }

    /** Wraps the response and writes it after the servlet has returned. */
    @Bean
    public FilterRegistrationBean<ShallowEtagHeaderFilter> etagFilter() {
        FilterRegistrationBean<ShallowEtagHeaderFilter> registration = new FilterRegistrationBean<>(
                new ShallowEtagHeaderFilter());
        registration.addUrlPatterns("/probe/etag", "/ui/probe/etag");
        return registration;
    }

    @Bean
    public ErrorPageRegistrar errorPages() {
        return registry -> registry.addErrorPages(
                new ErrorPage(HttpStatus.GONE, "/probe/error-page"));
    }
}
