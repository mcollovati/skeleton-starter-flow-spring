package org.vaadin.example;

/**
 * The links of {@link ListenersView}. Each is there twice, with a click
 * listener that prevents the default action and with one that does not.
 */
public enum ListenerLink {

    ANCHOR("other", true),
    /** Leaves the application. */
    ANCHOR_EXTERNAL("https://vaadin.com/other", false),
    /** Loaded as a full page. */
    ANCHOR_ROUTER_IGNORE("other", false),
    /** Opens a new window. */
    ANCHOR_BLANK("other", true),
    /** Downloads the file. */
    ANCHOR_DOWNLOAD("other", true),
    BREADCRUMBS("other", true),
    SIDE_NAV("other", true);

    public final String href;

    /**
     * Whether to check that a listener without {@code preventDefault()} is
     * called. Not when the browser replaces the page, as it then depends on
     * timing.
     */
    public final boolean checkPlainListener;

    ListenerLink(String href, boolean checkPlainListener) {
        this.href = href;
        this.checkPlainListener = checkPlainListener;
    }

    public String id(boolean preventDefault) {
        return name().toLowerCase().replace('_', '-')
                + (preventDefault ? "-prevented" : "-plain");
    }
}
