package org.vaadin.example;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletRegistration;

import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;

import com.vaadin.flow.spring.SpringServlet;

/** A second Vaadin servlet at {@code /second/*}, next to the root one. */
public final class SecondServlet {

    private SecondServlet() {
    }

    public static void register(ServletContext servletContext,
            ApplicationContext context, Environment environment) {
        Boolean rootFlag = environment.getProperty(Settings.SECOND_ROOT_FLAG,
                Boolean.class);
        if (rootFlag == null) {
            return;
        }
        ServletRegistration.Dynamic second = servletContext.addServlet(
                "secondVaadinServlet", new SpringServlet(context, rootFlag));
        second.addMapping("/second/*");
        second.setAsyncSupported(true);
        second.setLoadOnStartup(environment.getProperty(
                Settings.SECOND_LOAD_ON_STARTUP, Integer.class, 5));
    }
}
