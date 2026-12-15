package com.acme.addon.unbundled;

import com.vaadin.flow.dom.DomEventData;
import com.vaadin.flow.dom.DomEventFilter;
import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsFunctionParameterNames;
import com.vaadin.flow.js.JsSnippets;

/**
 * Snippets that the bundle lacks. They have string counterparts
 * ({@code setFilter(String)}, {@code addEventData(String)},
 * {@code JsFunction.of}), so with CSP mode {@code off} they should be sent as
 * strings too (Legioth on vaadin/flow#27884). Not part of vaadin/flow#27885.
 */
@JsDefinition
public interface UnbundledSnippets extends JsSnippets {

    // SN1
    @JsExpression("return event.key === $0; // SN1:")
    DomEventFilter isKey(String key);

    // SN2
    @JsExpression("return 'SN2:' + event.key + ':' + $0;")
    DomEventData<String> keyWith(String suffix);

    // SN3 and SN4
    @JsExpression("target.textContent = 'SN3:' + $0 + ':' + from;")
    @JsFunctionParameterNames({ "target", "from" })
    JsFunction marker(String tag);

    // SN5: an initializer runs with the element as this and no arguments
    @JsExpression("this.textContent = 'SN5:' + $0; return null;")
    JsFunction initializer(String tag);
}
