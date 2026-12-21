package org.vaadin.example.plain;

import java.nio.file.Files;
import java.nio.file.Path;

import org.eclipse.jetty.ee11.annotations.AnnotationConfiguration;
import org.eclipse.jetty.ee11.servlet.ServletHolder;
import org.eclipse.jetty.ee11.webapp.WebAppContext;
import org.eclipse.jetty.server.Server;

/**
 * Starts a Vaadin application without Spring in embedded Jetty.
 * <p>
 * The tests set the parameters with system properties that Vaadin does not
 * read:
 * <ul>
 * <li>{@code repro.context.<name>}: a context parameter</li>
 * <li>{@code repro.servlet-init.<name>}: an init parameter of the Vaadin
 * servlet</li>
 * <li>{@code repro.other-servlet-init.<name>}: an init parameter of a servlet
 * that is not a Vaadin servlet</li>
 * </ul>
 */
public class PlainApplication {

    private static final String[] NAMES = { "productionMode",
            "productionmode" };

    public static void main(String[] args) throws Exception {
        Server server = new Server(0);

        WebAppContext context = new WebAppContext();
        context.setContextPath("/");
        Path webapp = Files.createTempDirectory("repro-webapp");
        context.setBaseResourceAsPath(webapp);
        context.setParentLoaderPriority(true);
        // Scan the jars on the class path, so that Jetty finds the
        // initializers and listeners of Flow (the same as a war)
        context.setAttribute(
                "org.eclipse.jetty.server.webapp.ContainerIncludeJarPattern",
                ".*\\.jar$");
        context.addConfiguration(new AnnotationConfiguration());

        for (String name : NAMES) {
            String value = System.getProperty("repro.context." + name);
            if (value != null) {
                context.setInitParameter(name, value);
            }
        }

        ServletHolder vaadin = new ServletHolder("vaadinServlet",
                ReproServlet.class);
        vaadin.setInitOrder(1);
        vaadin.setAsyncSupported(true);
        setInitParameters(vaadin, "repro.servlet-init.");
        context.addServlet(vaadin, "/*");

        ServletHolder other = new ServletHolder("otherServlet",
                OtherServlet.class);
        setInitParameters(other, "repro.other-servlet-init.");
        context.addServlet(other, "/other/*");

        server.setHandler(context);
        server.start();
        System.out.println("REPRO ready");
        server.join();
    }

    private static void setInitParameters(ServletHolder holder,
            String prefix) {
        for (String name : NAMES) {
            String value = System.getProperty(prefix + name);
            if (value != null) {
                holder.setInitParameter(name, value);
            }
        }
    }
}
