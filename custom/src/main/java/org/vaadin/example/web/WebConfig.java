package org.vaadin.example.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

/** The child context of the {@code DispatcherServlet} at {@code /api/*}. */
@Configuration
@EnableWebMvc
@Import(WebConfig.HelloController.class)
public class WebConfig {

    @RestController
    public static class HelloController {

        @GetMapping("/hello")
        public String hello() {
            return "Hello from the REST API";
        }
    }
}
