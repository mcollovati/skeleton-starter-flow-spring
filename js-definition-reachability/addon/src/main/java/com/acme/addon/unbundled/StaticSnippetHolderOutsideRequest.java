package com.acme.addon.unbundled;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsSnippets;

/**
 * SN9: the same as {@link StaticSnippetHolder}, but the case initializes the
 * class in a thread of its own, where no request is handled, so
 * {@code JsSnippets.of} sees no configuration.
 */
public final class StaticSnippetHolderOutsideRequest {

    static final UnbundledStaticSnippets SNIPPETS = JsSnippets
            .of(UnbundledStaticSnippets.class);

    private StaticSnippetHolderOutsideRequest() {
    }

    static void apply(Element target, String tag) {
        target.addJsInitializer(SNIPPETS.initializer(tag));
    }
}
