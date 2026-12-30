package org.vaadin.example;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletRegistration;

import java.util.Arrays;

import org.springframework.core.env.Environment;
import org.springframework.web.WebApplicationInitializer;
import org.springframework.web.context.ContextLoaderListener;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.DispatcherServlet;
import org.vaadin.example.web.WebConfig;

import com.vaadin.flow.spring.SpringServlet;

/**
 * The app registers everything itself, without
 * {@code VaadinMVCWebAppInitializer}. The setup follows
 * https://github.com/archiecobbs/vaadin-flow-bugs/tree/flow-issue-28055: the
 * Vaadin servlet has its own name and a mapping from a constant of the app, and
 * a {@code DispatcherServlet} at {@code /api/*} has a child context.
 * <p>
 * The property {@code app.order} tells when the application context, and with
 * it the security filter chain, is created.
 */
public class AppInitializer implements WebApplicationInitializer {

    /** When the application context is refreshed. */
    enum Order {
        /** Before the servlet is registered, as in the linked project. */
        REFRESH_FIRST,
        /** After the servlet is registered. */
        REGISTER_FIRST
    }

    @Override
    public void onStartup(ServletContext servletContext) {
        AnnotationConfigWebApplicationContext context = new AnnotationConfigWebApplicationContext();
        context.register(AppConfig.class);
        Environment environment = context.getEnvironment();
        Order order = environment.getProperty("app.order", Order.class,
                Order.REFRESH_FIRST);

        if (order == Order.REFRESH_FIRST) {
            context.setServletContext(servletContext);
            context.refresh();
        }
        servletContext.addListener(new ContextLoaderListener(context));

        AnnotationConfigWebApplicationContext webContext = new AnnotationConfigWebApplicationContext();
        webContext.setParent(context);
        webContext.register(WebConfig.class);
        ServletRegistration.Dynamic dispatcher = servletContext
                .addServlet("dispatcher", new DispatcherServlet(webContext));
        dispatcher.setLoadOnStartup(10);
        dispatcher.addMapping("/api/*");

        String[] mappings = ServletMappings.get(environment, "/ui/*");
        ServletRegistration.Dynamic vaadin = servletContext.addServlet(
                "appVaadinServlet",
                new SpringServlet(context,
                        Arrays.asList(mappings).contains("/*")));
        vaadin.setLoadOnStartup(ServletMappings.loadOnStartup(environment));
        vaadin.setAsyncSupported(true);
        vaadin.addMapping(mappings);
        ServletMappings.addSecondServlet(servletContext, context, environment);

        // The listener can not refresh the context instead: Vaadin's own
        // startup listener runs before it and needs the refreshed context
        if (order == Order.REGISTER_FIRST) {
            context.setServletContext(servletContext);
            context.refresh();
        }
    }
}
