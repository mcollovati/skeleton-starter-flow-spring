package com.acme.addon.unbundled;

import com.vaadin.flow.dom.DomEventData;
import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsFunctionParameterNames;
import com.vaadin.flow.js.JsSnippets;

/**
 * SN12 and SN13 (vaadin/flow#28104): snippets whose JavaScript does not
 * compile. The server does not parse JavaScript, so it sends them as strings
 * like any other snippet that the bundle lacks, and the browser fails to
 * compile them.
 * <p>
 * Never in the bundle: {@code UsesFixView} does not name this interface,
 * because a syntax error in the bundle stops the production build. Only in
 * the add-on profile prod-only, because development mode puts every
 * definition into the generated file, where the syntax error stops Vite.
 */
@JsDefinition
public interface UnbundledBrokenSnippets extends JsSnippets {

    // SN12: event data that does not compile
    @JsExpression("return 'SN12:' + ;")
    DomEventData<String> brokenData();

    // SN13: a function that does not compile
    @JsExpression("target.textContent = 'SN13:' + ;")
    @JsFunctionParameterNames({ "target", "from" })
    JsFunction brokenFunction();
}
