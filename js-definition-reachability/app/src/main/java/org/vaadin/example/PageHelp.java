package org.vaadin.example;

import java.util.List;

/**
 * A view that explains its cases and the setups that cover them, in the
 * {@link HelpDialog} that the "?" of {@link MainLayout} opens.
 * <p>
 * The texts are sent to the browser. Some ITs look for JavaScript in the UIDL
 * responses, so write no quotes and no JavaScript in them.
 */
public interface PageHelp {

    /**
     * A group of cases, explained in a sentence or two.
     *
     * @param cases
     *            the cases, such as S1-S16
     * @param text
     *            what they have in common and what they show
     */
    record CaseGroup(String cases, String text) {
    }

    /**
     * One setup that the cases of the view need to be checked in.
     *
     * @param name
     *            the name, as a script calls it
     * @param productionMode
     *            whether it runs in production mode
     * @param csp
     *            the CSP mode, for production mode
     * @param profiles
     *            the Maven profiles of the build, comma separated, or empty
     * @param covers
     *            what this setup shows
     */
    record SetupOption(String name, boolean productionMode, String csp,
            String profiles, String covers) {

        /** Whether the application runs in this setup now. */
        public boolean matches(Setup setup) {
            if (!productionMode) {
                return !setup.productionMode();
            }
            return setup.productionMode() && csp.equals(setup.csp())
                    && profiles.contains("uses-fix") == setup.usesFix()
                    && profiles.contains("prod-only") == setup.prodOnly()
                    && profiles.contains("requires-bundle") == setup
                            .requiresBundle();
        }

        /** The commands to build and start this setup. */
        public String commands() {
            String version = " -Dvaadin.version=VERSION";
            String build = "mvn clean install -DskipTests" + version
                    + (profiles.isEmpty() ? "" : " -P" + profiles);
            if (!productionMode) {
                return build + "\nmvn spring-boot:run -pl app" + version;
            }
            return "rm -rf app/src/main/bundles\n" + build
                    + "\njava -Dvaadin.productionMode=true -jar"
                    + " app/target/app-1.0-SNAPSHOT.jar"
                    + " --vaadin.contentSecurityPolicy=" + csp;
        }
    }

    /** The groups of cases on the view, briefly. */
    List<CaseGroup> caseGroups();

    /** The setups that together cover every expectation of the view. */
    List<SetupOption> setups();

    /** A sentence on how to run all setups, such as a script that does. */
    default String setupsNote() {
        return "";
    }
}
