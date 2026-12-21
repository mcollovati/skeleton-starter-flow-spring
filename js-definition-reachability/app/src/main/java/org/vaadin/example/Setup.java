package org.vaadin.example;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.vaadin.flow.function.DeploymentConfiguration;
import com.vaadin.flow.server.VaadinService;

/**
 * How the application runs: production or development mode, CSP mode, and the
 * Maven profiles that the build used. It decides what the cases of a view are
 * expected to do, and {@link HelpDialog} shows it.
 *
 * @param productionMode
 *            whether the application runs in production mode
 * @param csp
 *            the Content Security Policy mode, in lower case
 * @param profiles
 *            the profiles found on the class path, see {@link #PROFILES}
 */
public record Setup(boolean productionMode, String csp, Set<String> profiles) {

    /**
     * The profiles that add a view or a case the application can show, each
     * with a class that only that profile adds. The profiles that stop the
     * build are not here: an application built with them does not start.
     */
    static final Map<String, String> PROFILES = orderedMap(
            "uses-fix", "org.vaadin.example.usesfix.UsesFixView",
            "prod-only", "com.acme.addon.unbundled.ProdOnlyCases",
            "requires-bundle", "com.acme.addon.unbundled.RequiresBundleCases",
            "module-invokers", "org.vaadin.example.modules.ModuleCallsView",
            "unreached-missing",
            "org.vaadin.example.unreachedmissing.UnreachedMissingView",
            "name-clash", "org.vaadin.example.nameclash.NameClashView",
            "rebuild-query", "org.vaadin.example.rebuild.RebuildQueryView",
            "rebuild-jar-query",
            "org.vaadin.example.rebuild.RebuildJarQueryView",
            "rebuild-no-extension",
            "org.vaadin.example.rebuild.RebuildNoExtensionView",
            "bundled-url-import",
            "org.vaadin.example.bundledurlimport.BundledUrlImportView",
            "bundled-url-import-ignored",
            "org.vaadin.example.bundledurlimportignored.BundledUrlImportView");

    public static Setup current() {
        DeploymentConfiguration configuration = VaadinService.getCurrent()
                .getDeploymentConfiguration();
        Set<String> profiles = new LinkedHashSet<>();
        PROFILES.forEach((profile, className) -> {
            if (exists(className)) {
                profiles.add(profile);
            }
        });
        return new Setup(configuration.isProductionMode(),
                configuration.getContentSecurityPolicyMode().name()
                        .toLowerCase(Locale.ROOT),
                Set.copyOf(profiles));
    }

    private static Map<String, String> orderedMap(String... pairs) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put(pairs[i], pairs[i + 1]);
        }
        return map;
    }

    private static boolean exists(String className) {
        try {
            Class.forName(className, false, Setup.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /**
     * Whether the uses-fix profile names the definitions, so the bundle has
     * them.
     */
    public boolean usesFix() {
        return profiles.contains("uses-fix");
    }

    /** Whether the add-on has the cases of the profile prod-only. */
    public boolean prodOnly() {
        return profiles.contains("prod-only");
    }

    /** Whether the add-on has the cases of the profile requires-bundle. */
    public boolean requiresBundle() {
        return profiles.contains("requires-bundle");
    }

    public boolean off() {
        return "off".equals(csp);
    }

    /**
     * The bundle has the definitions: uses-fix, or development mode, where
     * the dev bundle has every definition.
     */
    public boolean bundled() {
        return usesFix() || !productionMode;
    }

    /** The bundle lacks the definitions, and the CSP mode allows strings. */
    public boolean stringMode() {
        return !bundled() && off();
    }

    /** The bundle lacks the definitions, and the CSP mode refuses strings. */
    public boolean refused() {
        return !bundled() && !off();
    }

    /** A call that can run without the bundle works. */
    public boolean works() {
        return bundled() || off();
    }

    /** Describes the setup in a sentence or two. */
    public String describe() {
        String found = PROFILES.keySet().stream().filter(profiles::contains)
                .collect(Collectors.joining(", "));
        String profileText = found.isEmpty() ? "no profile that adds views"
                : "profiles " + found;
        if (!productionMode) {
            return "Development mode, CSP mode " + csp + ", " + profileText
                    + ". The dev bundle has every definition, and Flow sends"
                    + " no CSP header.";
        }
        return "Production mode, CSP mode " + csp + ", " + profileText + "."
                + (usesFix() ? " With uses-fix, open /uses-fix first and"
                        + " come to the page through the menu: some modules"
                        + " load only with that view (vaadin/flow#27821)."
                        : "");
    }
}
