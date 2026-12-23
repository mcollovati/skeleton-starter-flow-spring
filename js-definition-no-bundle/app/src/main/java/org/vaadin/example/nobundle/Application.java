package org.vaadin.example.nobundle;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.theme.lumo.Lumo;

/**
 * The entry point. No @PWA, no theme folder and no frontend files, so nothing
 * but the add-on's definitions could make the application need a bundle.
 * Extends SpringBootServletInitializer for the war profile, which deploys it
 * to an external servlet container.
 */
@SpringBootApplication
@StyleSheet(Lumo.STYLESHEET)
public class Application extends SpringBootServletInitializer
        implements AppShellConfigurator {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
