package org.vaadin.example;

/**
 * Anchors of {@link AnchorsView} that {@code AnchorTester} handles differently
 * than a browser without vaadin/browserless-test#422. Each has the view that a
 * click leads to, and the text of that view.
 */
public enum AnchorCase {

    ENCODED_QUERY("query?q=a%26b", "query-view", "{q=[a&b]}"),
    UNENCODED_QUERY("query?q=a|b", "query-view", "{q=[a|b]}"),
    UNENCODED_ABSOLUTE_URL("{origin}/query?q=a b", "query-view", "{q=[a b]}"),
    UNENCODED_DOT_SEGMENT("./query?q=a b", "query-view", "{q=[a b]}"),
    DOT_SEGMENT("./other", "other-view", OtherView.TEXT),
    EMPTY_SEGMENT("wildcard/a//b", "wildcard-view", "a/b"),
    /**
     * Has the target {@code _SELF}, which is the same as {@code _self} for the
     * browser. Works without #422, but not with its earlier versions.
     */
    UPPER_CASE_TARGET("other", "other-view", OtherView.TEXT),
    PARENT_SEGMENT("../other", "other-view", OtherView.TEXT),
    /** The server fails to decode the query, so the view does not change. */
    LONE_PERCENT("query?q=100%", "anchors-view", ""),
    /** The browser reads a backslash as a slash. */
    BACKSLASH("wildcard\\a", "wildcard-view", "a"),
    /** The browser hands the link to another program. */
    CUSTOM_SCHEME("slack://open", "anchors-view", ""),
    /** The browser downloads the file and stays on the view. */
    DOWNLOAD("other", "anchors-view", ""),
    /**
     * Has a click listener that prevents the default action, so the browser
     * stays on the view.
     */
    CLICK_LISTENER("other", "anchors-view", AnchorsView.LISTENER_CALLED);

    private final String href;
    public final String expectedView;
    public final String expectedText;

    AnchorCase(String href, String expectedView, String expectedText) {
        this.href = href;
        this.expectedView = expectedView;
        this.expectedText = expectedText;
    }

    /** The href as the application writes it. Needs a current request. */
    public String href() {
        return LinkCase.replaceOrigin(href);
    }

    public String id() {
        return name().toLowerCase().replace('_', '-');
    }
}
