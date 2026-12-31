package org.vaadin.example;

/**
 * Hrefs with {@code ..} segments, backslashes, a {@code %} that does not start
 * an escape, and other characters that a browser resolves in its own way
 * (vaadin/browserless-test#463). Each has what a click on the link leads to:
 * the id and the text of the shown view, or one of the {@link Constants}.
 */
public enum HrefCase {

    // ".." and "."
    PARENTS("../../other", Constants.OTHER),
    PARENT_IN_PATH("a/../other", Constants.OTHER),
    CURRENT_AND_PARENT("./../other", Constants.OTHER),
    ENCODED_PARENT("%2e%2e/other", Constants.OTHER),
    ENCODED_PARENT_IN_PATH("wildcard/a/%2e%2e/b", "wildcard-view: b"),
    ONLY_PARENT("..", Constants.MAIN),
    ONLY_CURRENT(".", Constants.MAIN),
    ROOT_PARENT("/..", Constants.MAIN),
    PARENT_IN_QUERY("../query?q=../x", "query-view: {q=[../x]}"),
    PARENT_ABSOLUTE("{origin}/../other", Constants.OTHER),
    PARENT_LAST("wildcard/a/..", "wildcard-view: "),
    PARENT_AFTER_EMPTY_SEGMENT("wildcard/a//../b", "wildcard-view: a/b"),
    EMPTY_SEGMENT_ABSOLUTE("{origin}/wildcard/a//b", "wildcard-view: a/b"),
    PARENT_WITH_BRACKET("../wildcard/a[1]", "wildcard-view: a[1]"),
    BRACKET("wildcard/a[1]", "wildcard-view: a[1]"),

    // Square brackets, which are not valid there in a java.net.URI
    BRACKET_AND_SPACE("wildcard/a b[1]", "wildcard-view: a b[1]"),
    BRACKET_AND_SPACE_PLAIN("plain/a b[1]", "plain-view: a%20b[1]"),
    BRACKET_ABSOLUTE("{origin}/x/../wildcard/a[1]", "wildcard-view: a[1]"),
    BRACKET_IN_QUERY("../query?q[0]=a", "query-view: {q[0]=[a]}"),
    BRACKET_IN_FRAGMENT("../wildcard/a#[1]", "wildcard-view: a"),
    BRACKET_AND_LONE_PERCENT("../wildcard/%[100%]", "wildcard-view: %[100%]"),
    BRACKET_EXTERNAL("https://vaadin.com/a[1]", Constants.EXTERNAL),
    BRACKET_MAILTO("mailto:a[1]", Constants.EXTERNAL),

    // Backslashes
    ROOT_BACKSLASH("\\other", Constants.OTHER),
    SLASH_BACKSLASH_HOST("/\\vaadin.com/other", Constants.EXTERNAL),
    BACKSLASHES_HOST("\\\\vaadin.com\\other", Constants.EXTERNAL),
    HTTPS_BACKSLASHES_HOST("https:\\\\vaadin.com\\other", Constants.EXTERNAL),
    BACKSLASH_ABSOLUTE("{origin}\\other", Constants.OTHER),
    BACKSLASH_PARENT("..\\other", Constants.OTHER),
    BACKSLASH_IN_QUERY("query?q=a\\b", "query-view: {q=[a\\b]}"),
    BACKSLASH_IN_FRAGMENT("wildcard/a#x\\y", "wildcard-view: a"),
    BACKSLASH_MAILTO("mailto:a\\b", Constants.EXTERNAL),

    // "%" that does not start an escape
    LONE_PERCENT_BEFORE_PARAMETER("query?q=50%&x=1", Constants.STAYS),
    LONE_PERCENT_BEFORE_LETTERS("query?q=%zz", Constants.STAYS),
    LONE_PERCENT_ABSOLUTE("{origin}/query?q=100%", Constants.STAYS),
    LONE_PERCENT_IN_PATH("wildcard/100%", "wildcard-view: 100%"),
    LONE_PERCENT_IN_PATH_MIDDLE("wildcard/100%/b", "wildcard-view: 100%/b"),
    LONE_PERCENT_IN_FRAGMENT("wildcard/a#100%", "wildcard-view: a"),
    LONE_PERCENT_IN_FRAGMENT_AFTER_QUERY("query?q=1#100%", "query-view: {q=[1]}"),
    LONE_PERCENT_ONLY_FRAGMENT("#100%", Constants.MAIN),

    // Valid escapes, non-ASCII characters and spaces
    ESCAPED_PERCENT("query?q=100%25", "query-view: {q=[100%]}"),
    ESCAPED_PERCENT_IN_PATH("wildcard/100%25", "wildcard-view: 100%"),
    ESCAPED_SPACE_IN_PATH("wildcard/a%20b", "wildcard-view: a b"),
    NON_ASCII_IN_PATH("wildcard/ä b", "wildcard-view: ä b"),
    NON_ASCII_IN_QUERY("query?q=ä b", "query-view: {q=[ä b]}"),
    INVALID_UTF8_IN_QUERY("query?q=%E4", "query-view: {q=[�]}"),
    INVALID_UTF8_IN_PATH("wildcard/%E4", "wildcard-view: �"),

    // The other links that are resolved the same way
    SIDE_NAV_PARENT(Type.SIDE_NAV, "../other", Constants.OTHER),
    SIDE_NAV_BACKSLASH(Type.SIDE_NAV, "wildcard\\a", Constants.NOT_FOUND),
    SIDE_NAV_BACKSLASHES_HOST(Type.SIDE_NAV, "\\\\vaadin.com\\other", Constants.NOT_FOUND),
    SIDE_NAV_LONE_PERCENT(Type.SIDE_NAV, "query?q=100%", "query-view: {}"),
    SIDE_NAV_LONE_PERCENT_IN_PATH(Type.SIDE_NAV, "wildcard/100%", "wildcard-view: 100%"),
    SIDE_NAV_LONE_PERCENT_IN_FRAGMENT(Type.SIDE_NAV, "wildcard/a#100%", "wildcard-view: a"),
    SIDE_NAV_BRACKET(Type.SIDE_NAV, "../wildcard/a[1]", "wildcard-view: a[1]"),
    BREADCRUMBS_BRACKET(Type.BREADCRUMBS, "../wildcard/a[1]", "wildcard-view: a[1]"),
    BREADCRUMBS_PARENT(Type.BREADCRUMBS, "../other", Constants.OTHER),
    BREADCRUMBS_BACKSLASH(Type.BREADCRUMBS, "wildcard\\a", "wildcard-view: a"),
    BREADCRUMBS_BACKSLASHES_HOST(Type.BREADCRUMBS, "\\\\vaadin.com\\other", Constants.EXTERNAL),
    BREADCRUMBS_LONE_PERCENT(Type.BREADCRUMBS, "query?q=100%", Constants.STAYS),
    BREADCRUMBS_LONE_PERCENT_IN_PATH(Type.BREADCRUMBS, "wildcard/100%", "wildcard-view: 100%"),
    BREADCRUMBS_LONE_PERCENT_IN_FRAGMENT(Type.BREADCRUMBS, "wildcard/a#100%", "wildcard-view: a");

    public enum Type {
        ANCHOR, SIDE_NAV, BREADCRUMBS
    }

    // An enum constant cannot refer to a static field of its own enum
    static final class Constants {
        /** The browser leaves the application. */
        static final String EXTERNAL = "external";
        /** The root route is shown. */
        static final String MAIN = "main-view: ";
        /** The view with the links stays. */
        static final String STAYS = "hrefs-view: ";
        static final String OTHER = "other-view: " + OtherView.TEXT;
        /** The error view for an unknown route is shown. */
        static final String NOT_FOUND = "not found";
    }

    public final Type type;
    private final String href;
    public final String expected;

    HrefCase(String href, String expected) {
        this(Type.ANCHOR, href, expected);
    }

    HrefCase(Type type, String href, String expected) {
        this.type = type;
        this.href = href;
        this.expected = expected;
    }

    /** The href as the application writes it. Needs a current request. */
    public String href() {
        return href.replace("{origin}",
                LinkCase.replaceOrigin("{origin}/").replaceAll("/$", ""));
    }

    public String id() {
        return name().toLowerCase().replace('_', '-');
    }
}
