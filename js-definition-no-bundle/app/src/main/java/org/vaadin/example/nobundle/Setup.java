package org.vaadin.example.nobundle;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.vaadin.flow.function.DeploymentConfiguration;
import com.vaadin.flow.server.Mode;
import com.vaadin.flow.server.VaadinService;

/**
 * How the application runs: production or development mode, the CSP mode,
 * whether the frontend development server runs, whether the project has a
 * development bundle of its own, and the Maven profiles of the build. It
 * decides what the cases of a page are expected to do, and
 * {@link HelpDialog} shows it.
 *
 * @param productionMode
 *            whether the application runs in production mode
 * @param csp
 *            the Content Security Policy mode, in lower case
 * @param hotdeploy
 *            whether the frontend development server (Vite) runs
 * @param projectBundle
 *            whether app/src/main/bundles has a development bundle, which
 *            development mode then uses instead of the pre-compiled one
 * @param profiles
 *            the profiles found on the class path, see {@link #PROFILES}
 * @param buildCsp
 *            the contentSecurityPolicy value of the build info file, which a
 *            production build writes since vaadin/flow#28173, or empty
 */
public record Setup(boolean productionMode, String csp, boolean hotdeploy,
        boolean projectBundle, Set<String> profiles, String buildCsp) {

    /**
     * The profiles with JavaScript that needs a bundle, so that a production
     * build makes one with all JavaScript of the application, also with the
     * build mode off.
     */
    static final Set<String> BUNDLE_PROFILES = Set.of("import-forms",
            "requires-bundle", "requires-bundle-hot", "needs-import",
            "needs-relative-import", "needs-package-import",
            "needs-requires-bundle");

    private static final String BUILD_INFO = "META-INF/VAADIN/config/flow-build-info.json";
    private static final Pattern BUILD_CSP = Pattern
            .compile("\"contentSecurityPolicy\"\\s*:\\s*\"([^\"]*)\"");

    /** The contentSecurityPolicy value of the build info file, or empty. */
    static String readBuildCsp() {
        try (InputStream in = Setup.class.getClassLoader()
                .getResourceAsStream(BUILD_INFO)) {
            if (in == null) {
                return "";
            }
            Matcher matcher = BUILD_CSP.matcher(
                    new String(in.readAllBytes(), StandardCharsets.UTF_8));
            return matcher.find() ? matcher.group(1) : "";
        } catch (IOException e) {
            return "";
        }
    }

    /** The profiles that add a page, each with a class only it adds. */
    static final Map<String, String> PROFILES = orderedMap(
            "import-forms", "org.vaadin.example.nobundle.forms.ImportFormsView",
            "string-fallback",
            "org.vaadin.example.nobundle.fallback.StringFallbackView",
            "seed", "org.vaadin.example.nobundle.seed.SeedView",
            "requires-bundle",
            "org.vaadin.example.nobundle.requires.RequiresBundleView",
            "requires-bundle-control",
            "org.vaadin.example.nobundle.requires.RequiresBundleControlView",
            "requires-bundle-hot",
            "org.vaadin.example.nobundle.requires.RequiresBundleHotView",
            "needs-import",
            "org.vaadin.example.nobundle.needs.NeedsImportView",
            "needs-relative-import",
            "org.vaadin.example.nobundle.needs.NeedsRelativeImportView",
            "needs-package-import",
            "org.vaadin.example.nobundle.needs.NeedsPackageImportView",
            "needs-requires-bundle",
            "org.vaadin.example.nobundle.needs.NeedsRequiresBundleView");

    /** The setup of the running application. */
    public static Setup current() {
        DeploymentConfiguration configuration = VaadinService.getCurrent()
                .getDeploymentConfiguration();
        Set<String> profiles = new LinkedHashSet<>();
        PROFILES.forEach((profile, className) -> {
            if (exists(className)) {
                profiles.add(profile);
            }
        });
        boolean production = configuration.isProductionMode();
        File projectFolder = configuration.getProjectFolder();
        boolean projectBundle = !production && projectFolder != null
                && new File(projectFolder, "src/main/bundles/dev.bundle")
                        .exists();
        return new Setup(production,
                configuration.getContentSecurityPolicyMode().name()
                        .toLowerCase(Locale.ROOT),
                configuration
                        .getMode() == Mode.DEVELOPMENT_FRONTEND_LIVERELOAD,
                projectBundle, Set.copyOf(profiles), readBuildCsp());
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

    public boolean off() {
        return "off".equals(csp);
    }

    /** Development mode with a development bundle, no Vite. */
    public boolean devBundle() {
        return !productionMode && !hotdeploy;
    }

    /**
     * The add-on's JavaScript (P1-P8) is sent as a string.
     * <p>
     * In development mode: with the pre-compiled development bundle, which
     * lacks it, and the CSP mode off, so vaadin/flow#28105 builds no bundle
     * for it. A project bundle is assumed to have it, as a run with warn or
     * strict makes one with everything.
     * <p>
     * In production mode: the build was made with the mode off
     * (vaadin/flow#28173), so it made no bundle for it, unless a profile
     * needs a bundle for other reasons, and the application runs with off.
     * Before #28173 the build info has no mode and the build always makes a
     * bundle.
     */
    public boolean strings() {
        if (productionMode) {
            return off() && "off".equals(buildCsp) && profiles.stream()
                    .noneMatch(BUNDLE_PROFILES::contains);
        }
        return devBundle() && off() && !projectBundle;
    }

    /** One sentence for the help. */
    public String describe() {
        StringBuilder text = new StringBuilder();
        if (productionMode) {
            text.append("Production mode, built with the CSP mode ").append(
                    buildCsp.isEmpty() ? "(none in the build info)" : buildCsp);
        } else if (hotdeploy) {
            text.append("Development mode with the frontend development"
                    + " server (Vite)");
        } else if (projectBundle) {
            text.append("Development mode with the development bundle of the"
                    + " project (app/src/main/bundles)");
        } else {
            text.append("Development mode with the pre-compiled development"
                    + " bundle (app/src/main/bundles is empty)");
        }
        text.append(", CSP mode ").append(csp).append(", profiles: ")
                .append(profiles.isEmpty() ? "none"
                        : String.join(", ", PROFILES.keySet().stream()
                                .filter(profiles::contains).toList()))
                .append(". ");
        text.append(strings()
                ? "The JavaScript of the add-on is sent to the browser as"
                        + " strings."
                : "The JavaScript of the add-on comes from the bundle or the"
                        + " development server, not as strings.");
        return text.toString();
    }
}
