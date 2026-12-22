package org.vaadin.example.nobundle;

import java.util.List;

import org.vaadin.example.nobundle.PageHelp.CaseGroup;
import org.vaadin.example.nobundle.PageHelp.Help;
import org.vaadin.example.nobundle.PageHelp.SetupOption;

/**
 * The help of the needs-* pages: a route whose JavaScript only the build can
 * resolve. Each page runs its call when it opens and shows the result as its
 * own text.
 */
public final class NeedsHelp {

    private NeedsHelp() {
    }

    /**
     * @param profile
     *            the profile that adds the page, such as needs-import
     * @param what
     *            what the definition does that needs the bundle
     * @param expected
     *            the text the page shows when the call works
     */
    public static Help of(String profile, String what, String expected) {
        return new Help(List.of(new CaseGroup(profile,
                what + " Only the build resolves it, so every setup builds a"
                        + " bundle for it, also development mode with CSP off"
                        + " (the startup log names it in the list of"
                        + " JavaScript the bundle does not carry). The page"
                        + " shows " + expected + " when it opens.")),
                List.of(new SetupOption(profile,
                        "The production build passes and the page shows "
                                + expected,
                        Setups.prodCommands(profile, "off"),
                        Setups.prod("off")),
                        new SetupOption(profile + " in development mode",
                                "CSP off: the development bundle is rebuilt"
                                        + " and the page shows " + expected,
                                Setups.devCommands(profile, "off", false),
                                Setups.devOn("off"))),
                "scripts/no-bundle-cases.sh " + profile
                        + " checks the production build.");
    }
}
