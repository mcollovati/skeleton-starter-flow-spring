package org.vaadin.example.probe;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;

import com.vaadin.flow.server.RequestHandler;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinResponse;
import com.vaadin.flow.server.VaadinServiceInitListener;
import com.vaadin.flow.server.VaadinServlet;
import com.vaadin.flow.server.VaadinServletRequest;
import com.vaadin.flow.server.VaadinServletResponse;

/**
 * A Vaadin request handler for {@code /probe}. It shows how the request looks
 * when it reaches the Vaadin servlet, and answers in the ways a servlet can:
 * {@code /probe?do=...}.
 */
@Component
public class ProbeHandler implements VaadinServiceInitListener, RequestHandler {

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.addRequestHandler(this);
    }

    @Override
    public boolean handleRequest(
            com.vaadin.flow.server.VaadinSession session,
            VaadinRequest vaadinRequest, VaadinResponse vaadinResponse)
            throws IOException {
        String pathInfo = vaadinRequest.getPathInfo();
        if (pathInfo == null || !pathInfo.startsWith("/probe")) {
            return false;
        }
        HttpServletRequest request = ((VaadinServletRequest) vaadinRequest)
                .getHttpServletRequest();
        HttpServletResponse response = ((VaadinServletResponse) vaadinResponse)
                .getHttpServletResponse();
        String action = request.getParameter("do");
        switch (action == null ? "" : action) {
        case "error" -> response.sendError(418, "from Vaadin");
        case "redirect" -> response.sendRedirect(
                request.getContextPath() + "/redirect-target");
        case "throw" -> throw new IllegalStateException("probe exception");
        case "status" -> response.setStatus(204);
        case "stream" -> {
            response.setContentType("text/plain");
            response.getOutputStream()
                    .write("stream body".getBytes(StandardCharsets.UTF_8));
        }
        case "flush" -> {
            response.setContentType("text/plain");
            response.getOutputStream()
                    .write("first ".getBytes(StandardCharsets.UTF_8));
            response.flushBuffer();
            response.getOutputStream()
                    .write("second".getBytes(StandardCharsets.UTF_8));
        }
        default -> {
            response.setContentType("text/plain;charset=UTF-8");
            response.getWriter().write(describe(request));
        }
        }
        return true;
    }

    private static String describe(HttpServletRequest request) {
        VaadinServlet servlet = VaadinServlet.getCurrent();
        return """
                servlet=%s
                method=%s
                servletPath=%s
                pathInfo=%s
                requestUri=%s
                dispatcherType=%s
                trace=%s
                asyncSupported=%s
                requestContext=%s
                decorated=%s
                user=%s
                """.formatted(servlet.getServletName(), request.getMethod(),
                request.getServletPath(), request.getPathInfo(),
                request.getRequestURI(), request.getDispatcherType(),
                request.getAttribute(DispatchTrace.ATTRIBUTE),
                request.isAsyncSupported(),
                RequestContextHolder.getRequestAttributes() != null,
                request.getAttribute(ControllerReplacer.ATTRIBUTE),
                request.getRemoteUser());
    }
}
