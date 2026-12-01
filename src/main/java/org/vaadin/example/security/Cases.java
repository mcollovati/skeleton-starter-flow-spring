package org.vaadin.example.security;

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

    /** The path that {@link #CONFIGURER_MATCHER} sends no policy for. */
    public static final String NO_POLICY_PATH = "no-policy";

    private Cases() {
    }
}
