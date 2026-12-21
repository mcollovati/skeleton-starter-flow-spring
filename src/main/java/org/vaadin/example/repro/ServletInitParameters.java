package org.vaadin.example.repro;

import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.stereotype.Component;

import com.vaadin.flow.spring.SpringServlet;

/**
 * Adds servlet init parameters to the Vaadin servlet, the way an application
 * does it in Spring Boot. The values come from the system properties
 * {@code repro.servlet-init.productionMode} and
 * {@code repro.servlet-init.productionmode}, which Vaadin does not read.
 */
@Component
public class ServletInitParameters implements BeanPostProcessor {

    private static final String PREFIX = "repro.servlet-init.";

    @Override
    public Object postProcessBeforeInitialization(Object bean,
            String beanName) {
        if (bean instanceof ServletRegistrationBean<?> registration
                && registration.getServlet() instanceof SpringServlet) {
            for (String name : new String[] { "productionMode",
                    "productionmode" }) {
                String value = System.getProperty(PREFIX + name);
                if (value != null) {
                    registration.addInitParameter(name, value);
                }
            }
        }
        return bean;
    }
}
