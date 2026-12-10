package org.vaadin.example;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Sets a Content Security Policy header on every response before Vaadin
 * writes the page, like an application filter or a proxy-side filter would.
 * <p>
 * {@code repro.existing-header} selects the header:
 * <ul>
 * <li>{@code enforced} (default): {@code Content-Security-Policy}</li>
 * <li>{@code report-only}: {@code Content-Security-Policy-Report-Only}, the
 * case where Vaadin already logs a warning, for comparison</li>
 * <li>{@code none}: no header</li>
 * </ul>
 */
@Component
public class ExistingCspHeaderFilter extends OncePerRequestFilter {

    static final String POLICY = "frame-ancestors 'self'";

    private final String existingHeader;

    public ExistingCspHeaderFilter(
            @Value("${repro.existing-header:enforced}") String existingHeader) {
        this.existingHeader = existingHeader;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        switch (existingHeader) {
        case "enforced" -> response.setHeader("Content-Security-Policy", POLICY);
        case "report-only" -> response
                .setHeader("Content-Security-Policy-Report-Only", POLICY);
        case "none" -> {
        }
        default -> throw new IllegalArgumentException(
                "repro.existing-header must be enforced, report-only or none, not "
                        + existingHeader);
        }
        filterChain.doFilter(request, response);
    }
}
