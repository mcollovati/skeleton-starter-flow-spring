package org.vaadin.example;

import java.util.function.Consumer;

import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.RouteParameters;
import com.vaadin.flow.router.RouterLink;

/**
 * Links of {@link RouterLinkCasesView}. Each has what a click on it does in a
 * browser, and the view that the link leads to with its text.
 */
public enum RouterLinkCase {

    PARAMETER_SPACE(wildcard("a b"), Result.ROUTED, "wildcard-view", "a b"),
    PARAMETER_NON_ASCII(wildcard("\u00fc"), Result.ROUTED, "wildcard-view",
            "\u00fc"),
    PARAMETER_PLUS(wildcard("a+b"), Result.ROUTED, "wildcard-view", "a+b"),
    PARAMETER_PERCENT(wildcard("100%"), Result.ROUTED, "wildcard-view",
            "100%"),
    PARAMETER_PERCENT_ESCAPE(wildcard("a%20b"), Result.ROUTED, "wildcard-view",
            "a%20b"),
    /** RouterLink drops the part after a question mark from the href. */
    PARAMETER_QUESTION_MARK(wildcard("a?b"), Result.ROUTED, "wildcard-view",
            "a"),
    /** RouterLink does not encode the hash, so it starts a fragment. */
    PARAMETER_HASH(wildcard("a#b"), Result.ROUTED, "wildcard-view", "a"),

    // Flow decodes only wildcard parameters. The view gets the others as they
    // are in the URL.
    PLAIN_SPACE(plain("a b"), Result.ROUTED, "plain-view", "a%20b"),
    PLAIN_NON_ASCII(plain("\u00fc"), Result.ROUTED, "plain-view", "%C3%BC"),
    PLAIN_PLUS(plain("a+b"), Result.ROUTED, "plain-view", "a+b"),
    PLAIN_PERCENT(plain("100%"), Result.ROUTED, "plain-view", "100%25"),
    PLAIN_PERCENT_ESCAPE(plain("a%20b"), Result.ROUTED, "plain-view",
            "a%2520b"),
    TEMPLATE_SPACE(template("a b"), Result.ROUTED, "template-view", "a%20b"),
    TEMPLATE_NON_ASCII(template("\u00fc"), Result.ROUTED, "template-view",
            "%C3%BC"),
    TEMPLATE_PLUS(template("a+b"), Result.ROUTED, "template-view", "a+b"),
    TEMPLATE_PERCENT(template("100%"), Result.ROUTED, "template-view",
            "100%25"),
    TEMPLATE_PERCENT_ESCAPE(template("a%20b"), Result.ROUTED, "template-view",
            "a%2520b"),
    ROUTE_NON_ASCII(link -> link.setRoute(NonAsciiRouteView.class),
            Result.ROUTED, "non-ascii-route-view", NonAsciiRouteView.TEXT),

    QUERY_PLUS(query("a+b"), Result.ROUTED, "query-view", "{q=[a+b]}"),
    QUERY_PERCENT(query("100%25"), Result.ROUTED, "query-view",
            "{q=[100%25]}"),

    TARGET_UPPER_CASE_SELF(other(link -> link.setTarget("_SELF")),
            Result.ROUTED, "other-view", OtherView.TEXT),
    TARGET_TOP(other(link -> link.setTarget("_top")), Result.PAGE_LOAD,
            "other-view", OtherView.TEXT),
    TARGET_NAMED(other(link -> link.setTarget("report")), Result.NEW_WINDOW,
            "other-view", OtherView.TEXT),

    /** RouterLink has no API for these, only the attributes. */
    ROUTER_IGNORE(other(link -> link.getElement().setAttribute("router-ignore",
            true)), Result.PAGE_LOAD, "other-view", OtherView.TEXT),
    DOWNLOAD(other(link -> link.getElement().setAttribute("download", true)),
            Result.STAYS, "other-view", OtherView.TEXT),

    ROUTER_IGNORE_TARGET_BLANK(other(link -> {
        link.getElement().setAttribute("router-ignore", true);
        link.setTarget("_blank");
    }), Result.NEW_WINDOW, "other-view", OtherView.TEXT),
    ROUTER_IGNORE_PARAMETER_SPACE(link -> {
        link.setRoute(WildcardView.class, "a b");
        link.getElement().setAttribute("router-ignore", true);
    }, Result.PAGE_LOAD, "wildcard-view", "a b"),
    DOWNLOAD_TARGET_BLANK(other(link -> {
        link.getElement().setAttribute("download", true);
        link.setTarget("_blank");
    }), Result.STAYS, "other-view", OtherView.TEXT),
    DOWNLOAD_ROUTER_IGNORE(other(link -> {
        link.getElement().setAttribute("download", true);
        link.getElement().setAttribute("router-ignore", true);
    }), Result.STAYS, "other-view", OtherView.TEXT),

    /** Has an empty href, unlike a link without a route. */
    ROOT(link -> link.setRoute(MainView.class), Result.ROUTED, "main-view",
            null),
    ROOT_ROUTER_IGNORE(link -> {
        link.setRoute(MainView.class);
        link.getElement().setAttribute("router-ignore", true);
    }, Result.PAGE_LOAD, "main-view", null),

    /** Has no href, so the browser does not follow it. */
    NO_ROUTE(link -> {
    }, Result.STAYS, null, null);

    enum Result {
        /** The router shows the view. */
        ROUTED,
        /** The browser loads a new page in the same window. */
        PAGE_LOAD,
        /** The browser opens another window. */
        NEW_WINDOW,
        /** The view stays, and no other window opens. */
        STAYS
    }

    public final Consumer<RouterLink> setup;
    public final Result result;
    public final String targetView;
    /** The text of the view, or null to check only that it is shown. */
    public final String targetText;

    RouterLinkCase(Consumer<RouterLink> setup, Result result,
            String targetView, String targetText) {
        this.setup = setup;
        this.result = result;
        this.targetView = targetView;
        this.targetText = targetText;
    }

    public String id() {
        return name().toLowerCase().replace('_', '-');
    }

    private static Consumer<RouterLink> wildcard(String parameter) {
        return link -> link.setRoute(WildcardView.class, parameter);
    }

    private static Consumer<RouterLink> plain(String parameter) {
        return link -> link.setRoute(PlainParameterView.class, parameter);
    }

    private static Consumer<RouterLink> template(String parameter) {
        return link -> link.setRoute(TemplateView.class,
                new RouteParameters("id", parameter));
    }

    private static Consumer<RouterLink> query(String value) {
        return link -> {
            link.setRoute(QueryView.class);
            link.setQueryParameters(QueryParameters.of("q", value));
        };
    }

    private static Consumer<RouterLink> other(Consumer<RouterLink> setup) {
        return link -> {
            link.setRoute(OtherView.class);
            setup.accept(link);
        };
    }
}
