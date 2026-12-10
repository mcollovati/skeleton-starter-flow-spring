package org.vaadin.example.security;

import java.util.List;

/**
 * The names of the Spring profiles. Each one turns on one security
 * configuration class of this package. See README.md for what each case
 * expects.
 */
public final class Cases {

    /** Spring Security without a policy. Vaadin sends its own policy. */
    public static final String VAADIN_ONLY = "vaadin-only";

    /** {@code VaadinSecurityConfigurer.contentSecurityPolicy()}. */
    public static final String CONFIGURER = "configurer";

    /** Same as {@link #CONFIGURER}, with {@code vaadin.contentSecurityPolicy=warn}. */
    public static final String CONFIGURER_WARN = "configurer-warn";

    /** Same as {@link #CONFIGURER}, with {@code vaadin.contentSecurityPolicy=off}. */
    public static final String CONFIGURER_OFF = "configurer-off";

    /** The configurer with a changed policy (extra img-src, form-action). */
    public static final String CONFIGURER_CUSTOM = "configurer-custom";

    /** The configurer with a request matcher that leaves out /no-policy. */
    public static final String CONFIGURER_MATCHER = "configurer-matcher";

    /** The configurer with {@code reportOnly()}. */
    public static final String CONFIGURER_REPORT_ONLY = "configurer-report-only";

    /**
     * {@code http.headers()} with a policy, and then the configurer: the
     * configurer replaces it.
     */
    public static final String CONFIGURER_AND_HEADERS = "configurer-and-headers";

    /**
     * {@code http.headers().disable()} and then the configurer: the default
     * headers of Spring Security should stay off.
     */
    public static final String CONFIGURER_HEADERS_DISABLED = "configurer-headers-disabled";

    /** A policy written by hand with {@code 'nonce-{nonce}'}. */
    public static final String HEADERS_NONCE = "headers-nonce";

    /**
     * A policy written by hand that restricts scripts without the nonce, as
     * an application may have had before this PR.
     */
    public static final String HEADERS_LEGACY = "headers-legacy";

    /** A policy written by hand that does not restrict scripts. */
    public static final String HEADERS_FRAME_ANCESTORS = "headers-frame-ancestors";

    /**
     * Two filter chains: /api/** with its own policy, Vaadin without one.
     */
    public static final String TWO_CHAINS = "two-chains";

    // ------------------------------------------------- vaadin/flow#27612
    // Report-only policy in the warn mode

    /**
     * Spring Security without a policy,
     * {@code vaadin.contentSecurityPolicy=warn}: Vaadin sends its strict
     * policy as {@code Content-Security-Policy-Report-Only}.
     */
    public static final String WARN_VAADIN_ONLY = "warn-vaadin-only";

    /**
     * Same as {@link #WARN_VAADIN_ONLY}, and the listener adds
     * {@code report-uri /csp-report} to the policy of Vaadin.
     */
    public static final String WARN_REPORT_URI = "warn-report-uri";

    /**
     * Same as {@link #WARN_VAADIN_ONLY}, and a servlet filter sets a
     * {@code Content-Security-Policy-Report-Only} header before Vaadin: Vaadin
     * keeps it and logs a warning once.
     */
    public static final String WARN_EXISTING_REPORT_ONLY = "warn-existing-report-only";

    /**
     * Same as {@link #WARN_VAADIN_ONLY}, and a servlet filter sets an enforced
     * {@code Content-Security-Policy} header: Vaadin leaves it and sends its
     * report-only policy next to it.
     */
    public static final String WARN_EXISTING_ENFORCED = "warn-existing-enforced";

    /**
     * Spring Security without a policy,
     * {@code vaadin.contentSecurityPolicy=off}: nothing changes, no policy and
     * no nonce.
     */
    public static final String OFF_VAADIN_ONLY = "off-vaadin-only";

    /**
     * The configurer with {@code reportOnly()} and
     * {@code vaadin.contentSecurityPolicy=warn}, as the Javadoc of the
     * configurer suggests for the warn mode.
     */
    public static final String CONFIGURER_WARN_REPORT_ONLY = "configurer-warn-report-only";

    /** The warn cases where Vaadin sends its own report-only policy. */
    public static final List<String> WARN_VAADIN_POLICY = List.of(
            WARN_VAADIN_ONLY, WARN_REPORT_URI, WARN_EXISTING_ENFORCED);

    /** The cases of vaadin/flow#27612. */
    public static final List<String> REPORT_ONLY_CASES = List.of(
            WARN_VAADIN_ONLY, WARN_REPORT_URI, WARN_EXISTING_REPORT_ONLY,
            WARN_EXISTING_ENFORCED, OFF_VAADIN_ONLY,
            CONFIGURER_WARN_REPORT_ONLY, CONFIGURER_WARN, CONFIGURER_OFF);

    /**
     * vaadin/flow#27765: the configurer sends its policy as report-only by
     * itself unless the mode is strict in production mode.
     */
    public static final List<String> CONFIGURER_REPORT_ONLY_BY_MODE = List
            .of(CONFIGURER_WARN_REPORT_ONLY, CONFIGURER_WARN, CONFIGURER_OFF);

    // ------------------------------------------------- vaadin/flow#27612
    // Report-only policy in the strict mode in development mode
    // (vaadin.contentSecurityPolicy=strict, the default of application.properties)

    /**
     * Same as {@link #WARN_REPORT_URI}, in the strict mode: in development
     * mode the policy with {@code report-uri} is sent as report-only.
     */
    public static final String STRICT_REPORT_URI = "strict-report-uri";

    /**
     * Same as {@link #WARN_EXISTING_REPORT_ONLY}, in the strict mode: in
     * development mode Vaadin keeps the header and logs a warning once.
     */
    public static final String STRICT_EXISTING_REPORT_ONLY = "strict-existing-report-only";

    /**
     * Same as {@link #WARN_EXISTING_ENFORCED}, in the strict mode: in
     * development mode Vaadin sends its report-only policy next to it. In
     * production mode the request fails with an IllegalStateException.
     */
    public static final String STRICT_EXISTING_ENFORCED = "strict-existing-enforced";

    /**
     * The strict cases where Vaadin sends its own report-only policy in
     * development mode ({@link #VAADIN_ONLY} is the strict mode too).
     */
    public static final List<String> STRICT_DEV_VAADIN_POLICY = List.of(
            VAADIN_ONLY, STRICT_REPORT_URI, STRICT_EXISTING_ENFORCED);

    /** The path of the report collector, see {@code CspReportController}. */
    public static final String REPORT_PATH = "/csp-report";

    /** Lists the warnings of IndexHtmlRequestHandler, see {@code CspReportController}. */
    public static final String WARNINGS_PATH = "/csp-warnings";

    /** The path that {@link #CONFIGURER_MATCHER} sends no policy for. */
    public static final String NO_POLICY_PATH = "no-policy";

    private Cases() {
    }
}
