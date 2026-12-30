package org.vaadin.example.web;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * Spring MVC endpoints next to Vaadin. The paths have no {@code /api} when the
 * {@code DispatcherServlet} itself is mapped to {@code /api/*}.
 */
@Controller
@RequestMapping({ "/api", "" })
public class ApiController {

    @GetMapping("/hello")
    @ResponseBody
    public String hello() {
        return "Hello from the REST API";
    }

    /** Needs a {@code DispatcherServlet} that supports async. */
    @GetMapping("/async")
    @ResponseBody
    public CompletableFuture<String> async() {
        return CompletableFuture.supplyAsync(() -> "Hello from async");
    }

    /** The app itself forwards to a page of Vaadin. */
    @GetMapping("/forward")
    public String forward(@RequestParam("to") String to) {
        return "forward:" + to;
    }

    /** The error page of status 410 is a page of Vaadin. */
    @GetMapping("/gone")
    public void gone(HttpServletResponse response) throws IOException {
        response.sendError(HttpServletResponse.SC_GONE);
    }
}
