package org.vaadin.example.stringfallback;

import java.util.Locale;

import com.vaadin.flow.function.DeploymentConfiguration;
import com.vaadin.flow.server.VaadinService;

/**
 * How the application runs, which decides what each case of
 * {@link StringFallbackView} is expected to do.
 *
 * @param productionMode
 *            whether the application runs in production mode
 * @param csp
 *            the Content Security Policy mode, in lower case
 * @param usesFix
 *            whether the uses-fix profile names the definitions, so the
 *            bundle has them
 * @param prodOnly
 *            whether the add-on has the cases of the profile prod-only
 * @param requiresBundle
 *            whether the add-on has the cases of the profile requires-bundle
 */
record Setup(boolean productionMode, String csp, boolean usesFix,
        boolean prodOnly, boolean requiresBundle) {

    static Setup current() {
        DeploymentConfiguration configuration = VaadinService.getCurrent()
                .getDeploymentConfiguration();
        return new Setup(configuration.isProductionMode(),
                configuration.getContentSecurityPolicyMode().name()
                        .toLowerCase(Locale.ROOT),
                exists("org.vaadin.example.usesfix.UsesFixView"),
                exists("com.acme.addon.unbundled.ProdOnlyCases"),
                exists("com.acme.addon.unbundled.RequiresBundleCases"));
    }

    private static boolean exists(String className) {
        try {
            Class.forName(className, false,
                    Setup.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    boolean off() {
        return "off".equals(csp);
    }

    /**
     * The bundle has the definitions: uses-fix, or development mode, where
     * the dev bundle has every definition.
     */
    boolean bundled() {
        return usesFix || !productionMode;
    }

    /** The bundle lacks the definitions, and the CSP mode allows strings. */
    boolean stringMode() {
        return !bundled() && off();
    }

    /** The bundle lacks the definitions, and the CSP mode refuses strings. */
    boolean refused() {
        return !bundled() && !off();
    }

    /** A call that can run without the bundle works. */
    boolean works() {
        return bundled() || off();
    }

    /** Describes the setup in one sentence. */
    String describe() {
        if (!productionMode) {
            return "Development mode. The dev bundle has every definition, so"
                    + " the expectations are those of uses-fix. StringFallbackIT"
                    + " does not cover this mode.";
        }
        return "Production mode, CSP mode " + csp + ", "
                + (usesFix ? "uses-fix: the bundle has the definitions (open"
                        + " /uses-fix first and come here through the menu:"
                        + " the modules of N1 load only with that view,"
                        + " vaadin/flow#27821)"
                        : "the bundle lacks the definitions")
                + ". Profile prod-only " + (prodOnly ? "on" : "off")
                + ", requires-bundle " + (requiresBundle ? "on" : "off")
                + ".";
    }
}
