package org.vaadin.example.nobundle;

import java.util.List;
import java.util.function.Predicate;

import org.vaadin.example.nobundle.PageHelp.SetupOption;

/**
 * The setups that the pages list in their help, with the commands to build
 * and start each, from the js-definition-no-bundle folder. VERSION is the
 * Flow and platform version under test.
 */
public final class Setups {

    private static final String VERSION = " -Dvaadin.version=VERSION";
    private static final String CLEAN = "rm -rf app/src/main/bundles"
            + " app/target/dev-bundle\n";

    private Setups() {
    }

    /**
     * Development mode with the development bundle.
     *
     * @param profile
     *            a profile of the app, or empty
     * @param csp
     *            the CSP mode
     * @param keepBundle
     *            whether to keep the project development bundle of an earlier
     *            run instead of deleting it
     */
    public static String devCommands(String profile, String csp,
            boolean keepBundle) {
        String profileOption = profile.isEmpty() ? "" : " -P" + profile;
        return (keepBundle ? "" : CLEAN) + "mvn install -DskipTests" + VERSION
                + profileOption + "\nmvn spring-boot:run -pl app" + VERSION
                + profileOption
                + " -Dspring-boot.run.arguments=--vaadin.contentSecurityPolicyOverride="
                + csp;
    }

    /** Development mode with the frontend development server. */
    public static String hotdeployCommands(String csp) {
        return devCommands("", csp, false)
                + " -Dspring-boot.run.jvmArguments=-Dvaadin.frontend.hotdeploy=true";
    }

    /**
     * Production mode: a production build for a CSP mode (the
     * contentSecurityPolicy build setting of vaadin/flow#28173), then the
     * jar, which runs with the mode of the build.
     */
    public static String prodCommands(String profile, String csp) {
        String profiles = profile.isEmpty() ? "production"
                : "production," + profile;
        return "rm -rf app/src/main/bundles\nmvn clean install -DskipTests"
                + VERSION + " -P" + profiles + " -Dbuild.csp=" + csp
                + "\njava -Dvaadin.productionMode=true -jar"
                + " app/target/no-bundle-app-1.0-SNAPSHOT.jar";
    }

    static Predicate<Setup> dev(String csp, boolean projectBundle) {
        return setup -> setup.devBundle() && setup.csp().equals(csp)
                && setup.projectBundle() == projectBundle;
    }

    /** Development mode with the development bundle, with or without one of the project. */
    public static Predicate<Setup> devOn(String csp) {
        return setup -> setup.devBundle() && setup.csp().equals(csp);
    }

    static Predicate<Setup> hotdeploy(String csp) {
        return setup -> !setup.productionMode() && setup.hotdeploy()
                && setup.csp().equals(csp);
    }

    static Predicate<Setup> prod(String csp) {
        return setup -> setup.productionMode() && setup.csp().equals(csp);
    }

    /** The runs of scripts/no-bundle-cases.sh for the P1-P8 page. */
    static List<SetupOption> mainRuns() {
        return List.of(
                new SetupOption("dev-off",
                        "No bundle build; the JavaScript is sent as strings,"
                                + " the startup log says a development mode"
                                + " bundle build is not needed",
                        devCommands("", "off", false), dev("off", false)),
                new SetupOption("dev-warn",
                        "A development bundle is built with the add-on's"
                                + " JavaScript; nothing is sent as a string",
                        devCommands("", "warn", false), dev("warn", false)
                                .or(dev("warn", true))),
                new SetupOption("dev-strict", "The same with strict",
                        devCommands("", "strict", false),
                        dev("strict", false).or(dev("strict", true))),
                new SetupOption("dev-hotdeploy-off",
                        "The frontend development server serves everything;"
                                + " nothing is sent as a string",
                        hotdeployCommands("off"), hotdeploy("off")),
                new SetupOption("dev-hotdeploy-strict", "The same with strict",
                        hotdeployCommands("strict"), hotdeploy("strict")),
                new SetupOption("prod-off",
                        "Built with the CSP mode off, the default"
                                + " (vaadin/flow#28173): no production bundle"
                                + " build; the JavaScript is sent as strings",
                        prodCommands("", "off"), prod("off")),
                new SetupOption("prod-strict",
                        "Built with strict: the production bundle has the"
                                + " add-on's JavaScript",
                        prodCommands("", "strict"), prod("strict")));
    }
}
