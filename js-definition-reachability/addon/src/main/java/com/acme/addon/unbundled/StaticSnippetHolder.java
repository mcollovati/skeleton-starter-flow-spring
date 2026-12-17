package com.acme.addon.unbundled;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsSnippets;

/**
 * SN8: gets its snippets in a static field. The class is first initialized
 * while a request is handled, so {@code JsSnippets.of} sees the configuration
 * of the application.
 */
public final class StaticSnippetHolder {

    static final UnbundledStaticSnippets SNIPPETS = JsSnippets
            .of(UnbundledStaticSnippets.class);

    private StaticSnippetHolder() {
    }

    static void apply(Element target, String tag) {
        target.addJsInitializer(SNIPPETS.initializer(tag));
    }
}
