package org.vaadin.example.tests;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** One of the apps, running in its own process with the settings of a case. */
class AppProcess implements AutoCloseable {

    private static final Pattern READY = Pattern
            .compile("(?:READY on port|(?:Tomcat|Jetty) started on port) (\\d+)");
    private static final Path ROOT = Path.of("").toAbsolutePath().getParent();

    private final Process process;
    private final Path log;
    private final String baseUrl;

    private AppProcess(Process process, Path log, String contextPath)
            throws Exception {
        this.process = process;
        this.log = log;
        this.baseUrl = "http://localhost:" + waitForPort() + contextPath;
    }

    static AppProcess start(CaseSpec spec) throws Exception {
        return start(spec, "");
    }

    static AppProcess start(CaseSpec spec, String logSuffix)
            throws Exception {
        List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java")
                .toString());
        command.add("-Xmx300m");
        for (Map.Entry<String, String> entry : spec.properties().entrySet()) {
            command.add("-D" + entry.getKey() + "=" + entry.getValue());
        }
        Path target = ROOT.resolve(spec.app().module).resolve("target");
        if (spec.app().executable) {
            command.add("-Dserver.port=0");
            command.add("-jar");
            command.add(target.resolve(spec.app().module + ".war").toString());
        } else {
            command.add("-cp");
            command.add(spec.app().container.classPath());
            command.add(spec.app().container.launcher.getName());
            command.add(target.resolve(spec.app().module).toString());
            command.add(spec.app().contextPath);
        }
        Path log = Path.of("target", "app-logs", spec.id() + logSuffix + ".log");
        Files.createDirectories(log.getParent());
        Process process = new ProcessBuilder(command).redirectErrorStream(true)
                .redirectOutput(log.toFile()).start();
        try {
            return new AppProcess(process, log, spec.app().contextPath);
        } catch (Throwable e) {
            process.destroyForcibly();
            throw e;
        }
    }

    private String waitForPort() throws Exception {
        long end = System.nanoTime() + Duration.ofSeconds(120).toNanos();
        while (System.nanoTime() < end) {
            Matcher matcher = READY.matcher(log());
            if (matcher.find()) {
                return matcher.group(1);
            }
            if (!process.isAlive()) {
                break;
            }
            Thread.sleep(200);
        }
        throw new IllegalStateException(
                "The app did not start, see " + log.toAbsolutePath());
    }

    String baseUrl() {
        return baseUrl;
    }

    String log() throws IOException {
        return Files.readString(log);
    }

    /** Stops the app and returns what it logs while it stops. */
    String stop() throws Exception {
        int before = log().length();
        process.destroy();
        if (!process.waitFor(20, java.util.concurrent.TimeUnit.SECONDS)) {
            throw new AssertionError("the app does not stop");
        }
        return log().substring(before);
    }

    @Override
    public void close() throws Exception {
        process.destroy();
        if (!process.waitFor(10, java.util.concurrent.TimeUnit.SECONDS)) {
            process.destroyForcibly();
        }
    }
}
