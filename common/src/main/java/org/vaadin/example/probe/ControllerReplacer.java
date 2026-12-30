package org.vaadin.example.probe;

import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.Controller;
import org.springframework.web.servlet.mvc.ServletForwardingController;
import org.vaadin.example.Settings;

/**
 * An app that replaces Vaadin's {@code vaadinForwardingController} bean, see
 * {@link Settings#CONTROLLER}. Does nothing by default.
 */
@Component
public class ControllerReplacer
        implements BeanPostProcessor, ApplicationContextAware {

    public static final String ATTRIBUTE = "app.decorated";

    private ApplicationContext context;

    @Override
    public void setApplicationContext(ApplicationContext context) {
        this.context = context;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String name) {
        if (!name.equals("vaadinForwardingController")) {
            return bean;
        }
        return switch (context.getEnvironment()
                .getProperty(Settings.CONTROLLER, "")) {
        case "DECORATE" -> (Controller) (request, response) -> {
            request.setAttribute(ATTRIBUTE, true);
            return ((Controller) bean).handleRequest(request, response);
        };
        case "FORWARD" -> {
            ServletForwardingController controller = new ServletForwardingController();
            controller.setServletName("springServlet");
            controller.setApplicationContext(context);
            yield controller;
        }
        default -> bean;
        };
    }
}
