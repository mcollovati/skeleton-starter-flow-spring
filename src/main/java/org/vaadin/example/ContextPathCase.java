package org.vaadin.example;

/**
 * Links of an application with the context path {@code /ctx}. A link with
 * {@code ..} segments can leave the context path and also come back to it.
 */
public enum ContextPathCase {

    RELATIVE("other", true),
    PARENT("../other", false),
    ONLY_PARENT("..", false),
    PARENT_AND_BACK("../ctx/other", true),
    PARENTS_ABOVE_ROOT_AND_BACK("../../ctx/other", true),
    BACKSLASHES_AND_BACK("..\\ctx\\other", true),
    PARENT_IN_ROOT_RELATIVE("/ctx/../other", false),
    OTHER_CONTEXT("../ctx2/other", false);

    static final String CONTEXT_PATH = "/ctx";

    public final String href;
    /** Whether the link shows {@link OtherView}, or leaves the application. */
    public final boolean opensOtherView;

    ContextPathCase(String href, boolean opensOtherView) {
        this.href = href;
        this.opensOtherView = opensOtherView;
    }

    public String id() {
        return name().toLowerCase().replace('_', '-');
    }
}
