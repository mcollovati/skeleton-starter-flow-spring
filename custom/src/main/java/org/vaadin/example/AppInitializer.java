package org.vaadin.example;

import jakarta.servlet.MultipartConfigElement;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletRegistration;

import org.atmosphere.cpr.ApplicationConfig;
import org.springframework.core.env.Environment;
import org.springframework.web.WebApplicationInitializer;
import org.springframework.web.context.ContextLoaderListener;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.DispatcherServlet;
import org.vaadin.example.api.ApiConfig;

import com.vaadin.flow.spring.SpringServlet;

/**
 * The app registers everything itself, without
 * {@code VaadinMVCWebAppInitializer}. The property {@code app.layout} selects
 * the servlets, see {@link Layout}.
 */
public class AppInitializer implements WebApplicationInitializer {

    enum Layout {
        /**
         * The servlets of
         * https://github.com/archiecobbs/vaadin-flow-bugs/tree/flow-issue-28055:
         * Vaadin at {@code /ui/*}, and a {@code DispatcherServlet} with a child
         * context at {@code /api/*}.
         */
        UI,
        /**
         * The same with Vaadin at {@code /*}. The linked project passes
         * {@code mapping.equals("/*")} as {@code rootMapping}, so it is
         * {@code true} here.
         */
        ROOT,
        /**
         * What Vaadin does for the root mapping, written by hand: a
         * {@code DispatcherServlet} at {@code /} passes requests to Vaadin,
         * which is registered at {@code /vaadinServlet/*}.
         */
        DISPATCHER_ROOT
    }

    @Override
    public void onStartup(ServletContext servletContext) {
        servletContext.setRequestCharacterEncoding("UTF-8");
        AnnotationConfigWebApplicationContext context = new AnnotationConfigWebApplicationContext();
        context.register(AppConfig.class);
        context.setServletContext(servletContext);
        context.refresh();
        servletContext.addListener(new ContextLoaderListener(context));

        Environment environment = context.getEnvironment();
        Layout layout = environment.getProperty("app.layout", Layout.class,
                Layout.UI);

        AnnotationConfigWebApplicationContext webContext = new AnnotationConfigWebApplicationContext();
        webContext.setParent(context);
        webContext.register(ApiConfig.class);
        ServletRegistration.Dynamic dispatcher = servletContext
                .addServlet("dispatcher", new DispatcherServlet(webContext));
        dispatcher.setLoadOnStartup(10);
        dispatcher.setAsyncSupported(true);
        dispatcher.setMultipartConfig(new MultipartConfigElement(""));
        dispatcher.addMapping(
                layout == Layout.DISPATCHER_ROOT ? "/" : "/api/*");

        ServletRegistration.Dynamic vaadin = servletContext.addServlet(
                environment.getProperty(Settings.SERVLET_NAME,
                        "appVaadinServlet"),
                new SpringServlet(context, layout != Layout.UI));
        vaadin.setLoadOnStartup(Settings.loadOnStartup(environment));
        vaadin.setAsyncSupported(true);
        vaadin.setMultipartConfig(new MultipartConfigElement(""));
        vaadin.addMapping(switch (layout) {
        case UI -> "/ui/*";
        case ROOT -> "/*";
        case DISPATCHER_ROOT -> "/vaadinServlet/*";
        });
        vaadin.setInitParameter(ApplicationConfig.JSR356_MAPPING_PATH,
                (layout == Layout.UI ? "/ui" : "") + "/VAADIN/push");

        WarFilters.register(servletContext);
    }
}
