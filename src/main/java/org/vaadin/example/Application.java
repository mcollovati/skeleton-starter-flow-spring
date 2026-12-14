package org.vaadin.example;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.server.PWA;
import com.vaadin.flow.theme.lumo.Lumo;

/**
 * Spring Boot application, deployed as a war in a standalone Tomcat. The
 * {@code @PWA} annotation adds the manifest and the icons, which Spring
 * Security must let an anonymous user load
 * ({@code RequestUtil.isPwaResource}).
 */
@SpringBootApplication
@PWA(name = "Spring Security without Boot", shortName = "PR 27805")
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles.css")
public class Application extends SpringBootServletInitializer
        implements AppShellConfigurator {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
