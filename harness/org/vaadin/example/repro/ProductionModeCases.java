package org.vaadin.example.repro;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Starts an application once for each case, with a build info file and
 * runtime settings for {@code productionMode}, and checks the production mode
 * that the application configuration and the Vaadin servlet use, and the
 * number of errors that Flow logs about the runtime value.
 * <p>
 * Run with {@code -Dexpect=main} against Flow main before PR #28111, and with
 * {@code -Dexpect=pr} against the PR. See README.md. A subclass gives the
 * main class and a static {@code cases()} method.
 */
public abstract class ProductionModeCases {

    /** @return the main class of the application */
    protected abstract String mainClass();

    private static final String EXPECT = System.getProperty("expect", "main");

    private static final Path LOGS = Paths.get("target", "repro-logs",
            EXPECT);

    private static final List<String> RESULT_ROWS = new ArrayList<>();

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void productionMode(Case testCase) throws Exception {
        Assumptions.assumeFalse(
                Boolean.getBoolean("skipKnown")
                        && "pr".equals(EXPECT) && testCase.prNote() != null,
                "Known difference: " + testCase.prNote());

        Result actual = run(mainClass(), testCase);
        Result expected = "pr".equals(EXPECT) ? testCase.pr()
                : testCase.main();
        RESULT_ROWS.add(String.format("| %s | %s | %s | %s |", testCase.id(),
                testCase.describe(), expected, actual));

        String message = testCase.id() + ": " + testCase.describe()
                + (testCase.prNote() != null && "pr".equals(EXPECT)
                        ? " (" + testCase.prNote() + ")"
                        : "")
                + ", log: " + LOGS.resolve(testCase.id() + ".log");
        assertEquals(expected, actual, message);
    }

    /** A way to set productionMode at runtime. */
    record Source(String id, BiFunction<CaseBuilder, String, CaseBuilder> set) {
    }
    public static Result r(boolean app, boolean servlet) {
        return Result.of(app, servlet, 0);
    }

    public static Result r(boolean app, boolean servlet, int errors) {
        return Result.of(app, servlet, errors);
    }

    public static CaseBuilder c(String id, Build build) {
        return new CaseBuilder(id, build);
    }

    public static CaseBuilder c(String prefix, Build build, Source source,
            String value) {
        return source.set().apply(new CaseBuilder(prefix + "-" + source.id(),
                build), value);
    }


    /**
     * Applies {@code -Dcases=<regex>}: runs only the cases whose id matches.
     */
    static Stream<Case> filter(List<Case> cases) {
        String filter = System.getProperty("cases");
        return cases.stream().filter(c -> filter == null || filter.isBlank()
                || c.id().matches(filter));
    }

    @AfterAll
    static void writeResults() throws IOException {
        Files.createDirectories(LOGS);
        List<String> lines = new ArrayList<>();
        lines.add("| Case | Settings | Expected | Actual |");
        lines.add("| --- | --- | --- | --- |");
        lines.addAll(RESULT_ROWS.stream().sorted().toList());
        Files.write(LOGS.resolve("results.md"), lines);
    }

    private static Result run(String mainClass, Case testCase) throws Exception {
        Path caseDir = Files.createTempDirectory("repro-" + testCase.id());
        // Development mode needs a project folder: a stub pom.xml is enough
        Files.writeString(caseDir.resolve("pom.xml"),
                "<project><modelVersion>4.0.0</modelVersion>"
                        + "<groupId>repro</groupId><artifactId>repro</artifactId>"
                        + "<version>1</version></project>");
        if (testCase.build() != Build.NONE) {
            Path token = caseDir.resolve("META-INF/VAADIN/config");
            Files.createDirectories(token);
            Files.writeString(token.resolve("flow-build-info.json"),
                    "{\"productionMode\": "
                            + (testCase.build() == Build.TRUE) + "}");
        }
        if (!testCase.applicationProperties().isEmpty()) {
            Path config = caseDir.resolve("config");
            Files.createDirectories(config);
            StringBuilder properties = new StringBuilder();
            testCase.applicationProperties().forEach((key, value) -> properties
                    .append(key).append('=').append(value).append('\n'));
            Files.writeString(config.resolve("application.properties"),
                    properties);
        }

        String classPath = caseDir + java.io.File.pathSeparator
                + System.getProperty("repro.classes")
                + java.io.File.pathSeparator
                + Files.readString(Paths
                        .get(System.getProperty("repro.runtimeClasspath")))
                        .trim();

        List<String> command = new ArrayList<>();
        command.add(Paths.get(System.getProperty("java.home"), "bin", "java")
                .toString());
        command.add("-cp");
        command.add(classPath);
        testCase.systemProperties().forEach(
                (key, value) -> command.add("-D" + key + "=" + value));
        command.add(mainClass);
        command.addAll(testCase.arguments());

        ProcessBuilder builder = new ProcessBuilder(command)
                .directory(caseDir.toFile()).redirectErrorStream(true);
        builder.environment().put("PORT", "0");
        builder.environment().keySet()
                .removeIf(name -> name.startsWith("VAADIN_"));
        builder.environment().putAll(testCase.environment());

        Files.createDirectories(LOGS);
        List<String> output = new ArrayList<>();
        Process process = builder.start();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                process.getInputStream(), StandardCharsets.UTF_8))) {
            Thread timeout = Thread.ofVirtual().start(() -> {
                try {
                    if (!process.waitFor(180, TimeUnit.SECONDS)) {
                        process.destroyForcibly();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            String line;
            while ((line = reader.readLine()) != null) {
                output.add(line);
                if (line.startsWith("REPRO ready")) {
                    break;
                }
            }
            timeout.interrupt();
        } finally {
            process.destroy();
            if (!process.waitFor(30, TimeUnit.SECONDS)) {
                process.destroyForcibly();
            }
            Files.write(LOGS.resolve(testCase.id() + ".log"), output);
            deleteRecursively(caseDir);
        }
        return Result.parse(output);
    }

    private static void deleteRecursively(Path dir) throws IOException {
        // Development mode may have started npm in the case folder
        try (Stream<Path> paths = Files.walk(dir)) {
            paths.sorted(java.util.Comparator.reverseOrder())
                    .forEach(path -> path.toFile().delete());
        }
    }

    /** The build value in the build info file. */
    enum Build {
        NONE, FALSE, TRUE
    }

    /**
     * What the application uses: the production mode of the application
     * configuration and of the Vaadin servlet, and the number of errors about
     * a runtime value. {@code null} modes mean that the application did not
     * start.
     */
    record Result(Boolean app, Boolean servlet, int errors) {

        private static final Pattern APP = Pattern
                .compile("^REPRO app productionMode=(\\w+)");
        private static final Pattern SERVLET = Pattern
                .compile("^REPRO servlet \\S+ productionMode=(\\w+)");

        static Result parse(List<String> output) {
            Boolean app = null;
            Boolean servlet = null;
            int errors = 0;
            boolean ready = false;
            for (String line : output) {
                Matcher matcher = APP.matcher(line);
                if (matcher.find()) {
                    app = Boolean.valueOf(matcher.group(1));
                }
                matcher = SERVLET.matcher(line);
                if (matcher.find()) {
                    servlet = Boolean.valueOf(matcher.group(1));
                }
                if (line.contains("BuildTimeProperties")
                        && line.contains("ERROR")) {
                    errors++;
                }
                ready |= line.startsWith("REPRO ready");
            }
            return ready ? new Result(app, servlet, errors)
                    : new Result(null, null, errors);
        }

        static Result of(boolean app, boolean servlet, int errors) {
            return new Result(app, servlet, errors);
        }

        @Override
        public String toString() {
            if (app == null) {
                return "did not start";
            }
            return "app=" + app + ", servlet=" + servlet + ", errors="
                    + errors;
        }
    }

    /**
     * One way to start the application.
     *
     * @param prNote
     *            why the expected result on the PR is not decided yet, or
     *            {@code null}
     */
    record Case(String id, Build build, Map<String, String> systemProperties,
            Map<String, String> applicationProperties,
            Map<String, String> environment, List<String> arguments,
            Result main, Result pr, String prNote) {

        String describe() {
            List<String> parts = new ArrayList<>();
            parts.add("build " + build.name().toLowerCase());
            systemProperties.forEach((k, v) -> parts.add("-D" + k + "=" + v));
            applicationProperties.forEach(
                    (k, v) -> parts.add("application.properties " + k + "="
                            + v));
            environment.forEach((k, v) -> parts.add("env " + k + "=" + v));
            parts.addAll(arguments);
            return String.join(", ", parts);
        }

        @Override
        public String toString() {
            return id + " (" + describe() + ")";
        }
    }

    /** Builds a case. */
    static final class CaseBuilder {
        private final String id;
        private final Build build;
        private final Map<String, String> systemProperties = new LinkedHashMap<>();
        private final Map<String, String> applicationProperties = new LinkedHashMap<>();
        private final Map<String, String> environment = new LinkedHashMap<>();
        private final List<String> arguments = new ArrayList<>();

        CaseBuilder(String id, Build build) {
            this.id = id;
            this.build = build;
        }

        CaseBuilder sys(String name, String value) {
            systemProperties.put(name, value);
            return this;
        }

        CaseBuilder prop(String name, String value) {
            applicationProperties.put(name, value);
            return this;
        }

        CaseBuilder env(String name, String value) {
            environment.put(name, value);
            return this;
        }

        CaseBuilder arg(String argument) {
            arguments.add(argument);
            return this;
        }

        Case expect(Result main, Result pr) {
            return new Case(id, build, systemProperties,
                    applicationProperties, environment, arguments, main, pr,
                    null);
        }

        Case expect(Result main, Result pr, String prNote) {
            return new Case(id, build, systemProperties,
                    applicationProperties, environment, arguments, main, pr,
                    prNote);
        }
    }
}
