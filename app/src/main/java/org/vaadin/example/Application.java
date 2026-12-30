package org.vaadin.example;

import jakarta.servlet.ServletContext;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.vaadin.example.ui.ConfigurationProbe;

import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.server.VaadinServletContext;

@SpringBootApplication
public class Application implements AppShellConfigurator {

    private final ServletContext servletContext;

    public Application(ServletContext servletContext) {
        this.servletContext = servletContext;
    }

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

    /** Prints the configuration, and stops with -Dprobe.exit=true. */
    @EventListener(ApplicationReadyEvent.class)
    public void printConfiguration() {
        System.out.println(ConfigurationProbe
                .describe(new VaadinServletContext(servletContext)));
        if (Boolean.getBoolean("probe.exit")) {
            Runtime.getRuntime().halt(0);
        }
    }
}
