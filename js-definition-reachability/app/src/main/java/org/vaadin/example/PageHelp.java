package org.vaadin.example;

import java.util.Arrays;
import java.util.List;

/**
 * A view that explains its cases and the setups that cover them, in the
 * {@link HelpDialog} that the "?" of {@link MainLayout} opens. The texts of
 * most views are in {@link Helps}.
 * <p>
 * The texts are sent to the browser. Some ITs look for JavaScript in the UIDL
 * responses, so write no quotes and no JavaScript in them.
 */
public interface PageHelp {

    /**
     * The help of a view.
     *
     * @param groups
     *            the groups of cases, briefly
     * @param setups
     *            the setups that together cover every expectation of the
     *            view
     * @param note
     *            a sentence on how to check all setups at once, such as the
     *            IT or the script that does, or empty
     */
    record Help(List<CaseGroup> groups, List<SetupOption> setups,
            String note) {

        /**
         * The setup of this view that the application runs in now, or
         * {@code null}. The uses-fix profile counts only for a view that
         * has a setup with it.
         */
        public SetupOption current(Setup setup) {
            boolean usesFixMatters = setups.stream()
                    .anyMatch(option -> option.profileList()
                            .contains("uses-fix"));
            return setups.stream()
                    .filter(option -> option.matches(setup, usesFixMatters))
                    .findFirst().orElse(null);
        }
    }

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
     * One setup that the cases of a view need to be checked in.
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

        private List<String> profileList() {
            return profiles.isEmpty() ? List.of()
                    : Arrays.asList(profiles.split(","));
        }

        /**
         * Whether the application runs in this setup: the same mode and CSP
         * mode, and every profile of the setup is on. Other profiles may be
         * on, as they only add views; but when uses-fix matters, it must be
         * on exactly when the setup has it.
         */
        boolean matches(Setup setup, boolean usesFixMatters) {
            if (productionMode != setup.productionMode()) {
                return false;
            }
            if (productionMode && !csp.equals(setup.csp())) {
                return false;
            }
            return setup.profiles().containsAll(profileList())
                    && (!usesFixMatters || profileList()
                            .contains("uses-fix") == setup.usesFix());
        }

        /** The commands to build and start this setup. */
        public String commands() {
            String version = " -Dvaadin.version=VERSION";
            String profileOption = profiles.isEmpty() ? "" : " -P" + profiles;
            String build = "mvn clean install -DskipTests" + version
                    + profileOption;
            if (!productionMode) {
                return build + "\nmvn spring-boot:run -pl app" + version
                        + profileOption;
            }
            return "rm -rf app/src/main/bundles\n" + build
                    + "\njava -Dvaadin.productionMode=true -jar"
                    + " app/target/app-1.0-SNAPSHOT.jar"
                    + " --vaadin.contentSecurityPolicy=" + csp;
        }
    }

    /** The help of this view. */
    Help help();
}
