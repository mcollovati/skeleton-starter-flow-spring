package org.vaadin.example.probe;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

import java.io.IOException;
import java.util.EnumSet;

/**
 * Records each pass of a request through the filter chain. Every app maps this
 * filter to {@link #TYPES}, so it sees a forward as a second pass.
 */
public class DispatchTrace implements Filter {

    public static final String ATTRIBUTE = "app.trace";
    public static final EnumSet<DispatcherType> TYPES = EnumSet.of(
            DispatcherType.REQUEST, DispatcherType.FORWARD,
            DispatcherType.ERROR);

    @Override
    public void doFilter(ServletRequest request, ServletResponse response,
            FilterChain chain) throws IOException, ServletException {
        Object before = request.getAttribute(ATTRIBUTE);
        String type = request.getDispatcherType().name();
        request.setAttribute(ATTRIBUTE,
                before == null ? type : before + ">" + type);
        chain.doFilter(request, response);
    }
}
