package org.vaadin.example;

import jakarta.servlet.MultipartConfigElement;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.error.ErrorPage;
import org.springframework.boot.web.error.ErrorPageRegistrar;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.boot.webmvc.autoconfigure.DispatcherServletPath;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.ShallowEtagHeaderFilter;
import org.springframework.web.servlet.DispatcherServlet;
import org.vaadin.example.probe.DispatchTrace;

/** The same filters and error page as in the {@code boot} module. */
@Configuration
public class ServletConfig {

    @Bean
    public FilterRegistrationBean<DispatchTrace> dispatchTrace() {
        FilterRegistrationBean<DispatchTrace> registration = new FilterRegistrationBean<>(
                new DispatchTrace());
        registration.setDispatcherTypes(DispatchTrace.TYPES);
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }

    /**
     * Maps the {@code DispatcherServlet} to {@code /*} instead of {@code /}, as
     * {@code VaadinMVCWebAppInitializer} does without Spring Boot. Requests then
     * have an empty servlet path, see vaadin/flow#28219.
     */
    @Configuration
    @ConditionalOnProperty(name = "app.dispatcher-mapping", havingValue = "/*")
    static class DispatcherMapping {

        @Bean
        public ServletRegistrationBean<DispatcherServlet> dispatcherServletRegistration(
                DispatcherServlet dispatcherServlet,
                MultipartConfigElement multipartConfig) {
            ServletRegistrationBean<DispatcherServlet> registration = new ServletRegistrationBean<>(
                    dispatcherServlet, "/*");
            registration.setName("dispatcherServlet");
            registration.setMultipartConfig(multipartConfig);
            return registration;
        }

        @Bean
        public DispatcherServletPath dispatcherServletPath() {
            return () -> "/";
        }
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
