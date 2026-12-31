package org.vaadin.example;

import java.net.URI;

import com.vaadin.flow.server.VaadinServletRequest;

/**
 * The links of {@link LinksView}, each with what a click on it does. The
 * browserless test and the browser test check the same expectations.
 */
public enum LinkCase {

    // The two rows of the table in vaadin/browserless-test#421
    ANCHOR_EXTERNAL_ROOT(Type.ANCHOR, "https://vaadin.com",
            Outcome.LEAVES_ROUTER),
    ANCHOR_EXTERNAL_PATH(Type.ANCHOR, "https://vaadin.com/other",
            Outcome.LEAVES_ROUTER),

    ANCHOR_PROTOCOL_RELATIVE(Type.ANCHOR, "//vaadin.com/other",
            Outcome.LEAVES_ROUTER),
    ANCHOR_MAILTO(Type.ANCHOR, "mailto:info@vaadin.com",
            Outcome.LEAVES_ROUTER),
    ANCHOR_ROUTER_IGNORE(Type.ANCHOR_ROUTER_IGNORE, "other",
            Outcome.LEAVES_ROUTER),
    ANCHOR_BLANK(Type.ANCHOR_BLANK, "other", Outcome.OPENS_WINDOW),
    BREADCRUMBS_EXTERNAL_PATH(Type.BREADCRUMBS, "https://vaadin.com/other",
            Outcome.LEAVES_ROUTER),
    SIDE_NAV_EXTERNAL_PATH(Type.SIDE_NAV, "https://vaadin.com/other",
            Outcome.LEAVES_ROUTER),

    // Resolved against the root of the application, not the current view
    ANCHOR_FRAGMENT(Type.ANCHOR, "#sec", Outcome.ROUTES_TO_ROOT),
    BREADCRUMBS_FRAGMENT(Type.BREADCRUMBS, "#sec", Outcome.ROUTES_TO_ROOT),
    SIDE_NAV_FRAGMENT(Type.SIDE_NAV, "#sec", Outcome.ROUTES_TO_ROOT),

    // Controls: these stay in the application. "{origin}" is replaced with the
    // origin of the application.
    ANCHOR_RELATIVE(Type.ANCHOR, "other", Outcome.ROUTES_TO_OTHER),
    ANCHOR_SAME_ORIGIN(Type.ANCHOR, "{origin}/other", Outcome.ROUTES_TO_OTHER),
    BREADCRUMBS_SAME_ORIGIN(Type.BREADCRUMBS, "{origin}/other",
            Outcome.ROUTES_TO_OTHER),
    SIDE_NAV_SAME_ORIGIN(Type.SIDE_NAV, "{origin}/other",
            Outcome.ROUTES_TO_OTHER);

    public enum Type {
        ANCHOR, ANCHOR_ROUTER_IGNORE, ANCHOR_BLANK, BREADCRUMBS, SIDE_NAV
    }

    public enum Outcome {
        /** The router shows {@link OtherView}. */
        ROUTES_TO_OTHER,
        /** The router shows {@link MainView}, the root route. */
        ROUTES_TO_ROOT,
        /** The browser follows the link itself, in the same window. */
        LEAVES_ROUTER,
        /** The browser opens the link in a new window. */
        OPENS_WINDOW
    }

    public final Type type;
    public final Outcome expected;
    private final String href;

    LinkCase(Type type, String href, Outcome expected) {
        this.type = type;
        this.href = href;
        this.expected = expected;
    }

    public String id() {
        return name().toLowerCase().replace('_', '-');
    }

    /** The href as the application writes it. Needs a current request. */
    public String href() {
        return replaceOrigin(href);
    }

    /**
     * Replaces "{origin}" with the origin of the application, such as
     * {@code http://localhost:8080}. Needs a current request.
     */
    static String replaceOrigin(String href) {
        if (!href.startsWith("{origin}")) {
            return href;
        }
        URI root = URI.create(VaadinServletRequest.getCurrent().getRequestURL()
                .toString()).resolve("/");
        return root + href.substring("{origin}/".length());
    }
}
