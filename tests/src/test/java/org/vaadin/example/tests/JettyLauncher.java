package org.vaadin.example.tests;

import java.nio.file.Path;

import org.eclipse.jetty.ee11.annotations.AnnotationConfiguration;
import org.eclipse.jetty.ee11.webapp.WebAppContext;
import org.eclipse.jetty.ee11.websocket.jakarta.server.config.JakartaWebSocketServletContainerInitializer;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;

/**
 * Deploys an exploded war in Jetty, in its own process. Arguments: the
 * directory of the war and the context path.
 */
public class JettyLauncher {

    public static void main(String[] args) throws Exception {
        Server server = new Server(0);
        WebAppContext context = new WebAppContext(
                Path.of(args[0]).toAbsolutePath().toString(), args[1]);
        context.addConfiguration(new AnnotationConfiguration());
        context.setThrowUnavailableOnStartupException(true);
        JakartaWebSocketServletContainerInitializer.configure(context, null);
        server.setHandler(context);
        server.start();
        System.out.println("READY on port "
                + ((ServerConnector) server.getConnectors()[0]).getLocalPort());
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                server.stop();
                System.out.println("STOPPED");
            } catch (Exception e) {
                e.printStackTrace(System.out);
            }
        }));
        server.join();
    }
}
