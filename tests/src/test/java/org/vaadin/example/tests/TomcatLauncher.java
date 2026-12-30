package org.vaadin.example.tests;

import java.nio.file.Files;
import java.nio.file.Path;

import org.apache.catalina.Context;
import org.apache.catalina.LifecycleState;
import org.apache.catalina.startup.Tomcat;

/**
 * Deploys an exploded war in Tomcat, in its own process. Arguments: the
 * directory of the war and the context path.
 */
public class TomcatLauncher {

    public static void main(String[] args) throws Exception {
        Tomcat tomcat = new Tomcat();
        Path baseDir = Files.createTempDirectory("tomcat-27898");
        Files.createDirectories(baseDir.resolve("webapps"));
        tomcat.setBaseDir(baseDir.toString());
        tomcat.setPort(0);
        tomcat.getConnector();
        Context context = tomcat.addWebapp(args[1],
                Path.of(args[0]).toAbsolutePath().toString());
        tomcat.start();
        if (context.getState() != LifecycleState.STARTED) {
            System.out.println("DEPLOY FAILED");
            System.exit(1);
        }
        System.out.println(
                "READY on port " + tomcat.getConnector().getLocalPort());
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                tomcat.stop();
                System.out.println("STOPPED");
            } catch (Exception e) {
                e.printStackTrace(System.out);
            }
        }));
        tomcat.getServer().await();
    }
}
