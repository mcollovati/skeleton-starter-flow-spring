package org.vaadin.example.nobundle;

import java.util.List;
import java.util.function.Predicate;

/**
 * A page that explains its cases and the setups that cover them, in the
 * {@link HelpDialog} that the "?" of {@link MainLayout} opens. Common setups
 * are in {@link Setups}.
 * <p>
 * The texts are sent to the browser. NoBundleIT looks for the marker comments
 * of the add-on's JavaScript in the UIDL responses, so write no JavaScript
 * and no marker (a case name followed by -js) in them.
 */
public interface PageHelp {

    /**
     * The help of a page.
     *
     * @param groups
     *            the groups of cases, briefly
     * @param setups
     *            the setups that together cover every expectation of the page
     * @param note
     *            a sentence on how to check all setups at once, such as the
     *            script that does, or empty
     */
    record Help(List<CaseGroup> groups, List<SetupOption> setups,
            String note) {

        /** The setup of this page that runs now, or {@code null}. */
        public SetupOption current(Setup setup) {
            return setups.stream().filter(option -> option.matches().test(setup))
                    .findFirst().orElse(null);
        }
    }

    /**
     * A group of cases, explained in a sentence or two.
     *
     * @param cases
     *            the cases, such as P1-P8
     * @param text
     *            what they have in common and what they show
     */
    record CaseGroup(String cases, String text) {
    }

    /**
     * One setup that the cases of a page need to be checked in.
     *
     * @param name
     *            the name, as scripts/no-bundle-cases.sh calls the run
     * @param covers
     *            what this setup shows
     * @param commands
     *            the commands to build and start it, from the
     *            js-definition-no-bundle folder
     * @param matches
     *            whether the application runs in this setup now
     */
    record SetupOption(String name, String covers, String commands,
            Predicate<Setup> matches) {
    }

    /** The help of this page. */
    Help help();
}
