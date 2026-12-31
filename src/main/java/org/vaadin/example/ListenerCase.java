package org.vaadin.example;

/**
 * The links of {@link ListenerCasesView}, each with a click listener, and the
 * view that is shown after the click.
 */
public enum ListenerCase {

    /** The last item of a trail, without a path. */
    BREADCRUMBS_CURRENT("listener-cases-view"),
    /** The browser downloads the file. */
    ANCHOR_RESOURCE("listener-cases-view"),
    /** The listener is on the parent of the anchor. */
    ANCHOR_PARENT("other-view"),
    /** The listener on the parent prevents the default action. */
    ANCHOR_PARENT_PREVENTED("listener-cases-view"),
    /** As ANCHOR_PARENT, with a listener on the anchor that removes it. */
    ANCHOR_REMOVED("other-view"),
    /**
     * As ANCHOR_PARENT, with a listener on the anchor that removes both. The
     * listener on the parent is not called, as the parent is gone by then.
     */
    ANCHOR_PARENT_REMOVED("other-view"),
    /** As ANCHOR_PARENT, with a listener on the anchor that hides the parent. */
    ANCHOR_PARENT_HIDDEN("other-view"),
    /**
     * As ANCHOR_PARENT, with a listener on the anchor that disables the parent.
     * The listener on the parent is not called, as the parent is disabled.
     */
    ANCHOR_PARENT_DISABLED("other-view"),
    /** As ANCHOR_PARENT, with a listener on the anchor that opens a dialog. */
    ANCHOR_OPENS_DIALOG("other-view"),
    /**
     * As ANCHOR_PARENT, with a listener on the anchor that stops the event from
     * reaching the parent.
     */
    ANCHOR_PROPAGATION_STOPPED("other-view"),
    /** The listener on the parent is for a click on a matching element. */
    ANCHOR_PARENT_TARGET_FILTER("other-view"),
    /** The same with a custom filter. */
    ANCHOR_PARENT_CUSTOM_FILTER("other-view"),
    /** The same with a filter that is a JavaScript expression. */
    ANCHOR_PARENT_EXPRESSION_FILTER("other-view"),
    /**
     * The listener on the parent prevents the default action if a condition is
     * true that needs the browser's event target.
     */
    ANCHOR_PARENT_PREVENTED_IF_TARGET("listener-cases-view"),
    /** The listener on the parent is a component click listener. */
    ANCHOR_PARENT_COMPONENT_LISTENER("other-view"),
    /** The same as ANCHOR_PARENT and ANCHOR_PARENT_PREVENTED. */
    ROUTER_LINK_PARENT("other-view"),
    ROUTER_LINK_PARENT_PREVENTED("listener-cases-view"),
    /** A nested item, with the listener on the item that contains it. */
    SIDE_NAV_NESTED("other-view"),
    /** The listener navigates to another view than the anchor. */
    ANCHOR_LISTENER_NAVIGATES("other-view"),
    /** A group without a path, which the click expands. */
    SIDE_NAV_GROUP("listener-cases-view"),
    /** The same, with a listener that prevents the default action. */
    SIDE_NAV_GROUP_PREVENTED("listener-cases-view");

    public final String expectedView;

    ListenerCase(String expectedView) {
        this.expectedView = expectedView;
    }

    public String id() {
        return name().toLowerCase().replace('_', '-');
    }

    /** What the listener reports, {@code null} if it is not called. */
    public String expectedClicked() {
        return switch (this) {
        case ANCHOR_PARENT_REMOVED, ANCHOR_PARENT_DISABLED, ANCHOR_PROPAGATION_STOPPED ->
            null;
        default -> id();
        };
    }

    public boolean isGroup() {
        return this == SIDE_NAV_GROUP || this == SIDE_NAV_GROUP_PREVENTED;
    }
}
