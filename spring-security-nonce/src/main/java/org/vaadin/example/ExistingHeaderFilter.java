package org.vaadin.example;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.vaadin.example.security.Cases;

/**
 * A servlet filter that runs before Spring Security and Vaadin and sets a
 * Content Security Policy header of the application, as an application with
 * its own policy may do (vaadin/flow#27612).
 * <ul>
 * <li>{@code warn-existing-report-only}: a
 * {@code Content-Security-Policy-Report-Only} header. Vaadin in the warn mode
 * keeps it, does not send its own policy, and logs a warning once.</li>
 * <li>{@code warn-existing-enforced}: an enforced
 * {@code Content-Security-Policy} header. Vaadin in the warn mode leaves it and
 * sends its own report-only policy next to it.</li>
 * </ul>
 */
@Configuration
@Profile({ Cases.WARN_EXISTING_REPORT_ONLY, Cases.WARN_EXISTING_ENFORCED,
        Cases.STRICT_EXISTING_REPORT_ONLY, Cases.STRICT_EXISTING_ENFORCED })
public class ExistingHeaderFilter {

    /** The report-only policy of the application. */
    public static final String REPORT_ONLY_POLICY = "default-src 'self'";

    /** The enforced policy of the application, it does not restrict scripts. */
    public static final String ENFORCED_POLICY = "frame-ancestors 'self'";

    @Bean
    FilterRegistrationBean<Filter> existingCspHeaderFilter(
            org.springframework.core.env.Environment environment) {
        boolean reportOnly = environment
                .matchesProfiles(Cases.WARN_EXISTING_REPORT_ONLY,
                        Cases.STRICT_EXISTING_REPORT_ONLY);
        Filter filter = new Filter() {
            @Override
            public void doFilter(ServletRequest request,
                    ServletResponse response, FilterChain chain)
                    throws IOException, ServletException {
                HttpServletResponse http = (HttpServletResponse) response;
                if (reportOnly) {
                    http.setHeader("Content-Security-Policy-Report-Only",
                            REPORT_ONLY_POLICY);
                } else {
                    http.setHeader("Content-Security-Policy", ENFORCED_POLICY);
                }
                chain.doFilter(request, response);
            }
        };
        FilterRegistrationBean<Filter> registration = new FilterRegistrationBean<>(
                filter);
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        registration.addUrlPatterns("/*");
        return registration;
    }
}
