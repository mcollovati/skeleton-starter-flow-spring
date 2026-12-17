package com.acme.plain;

import com.vaadin.flow.dom.DomEventData;
import com.vaadin.flow.dom.DomEventFilter;
import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsFunctionParameterNames;
import com.vaadin.flow.js.JsSnippets;

/**
 * Snippets without imports. They have string counterparts, so with the CSP
 * mode off they should run without the bundle too.
 */
@JsDefinition
public interface PlainSnippets extends JsSnippets {

    // P4
    @JsExpression("return event.key === $0; // P4-js")
    DomEventFilter isKey(String key);

    // P5
    @JsExpression("return 'P5:' + event.key + ':' + $0; // P5-js")
    DomEventData<String> keyWith(String suffix);

    // P6: an initializer runs with the element as this and no arguments
    @JsExpression("this.textContent = 'P6:' + $0; return null; // P6-js")
    JsFunction initializer(String tag);

    // P8
    @JsExpression("target.textContent = 'P8:' + $0 + ':' + from; // P8-snippet-js")
    @JsFunctionParameterNames({ "target", "from" })
    JsFunction marker(String tag);
}
