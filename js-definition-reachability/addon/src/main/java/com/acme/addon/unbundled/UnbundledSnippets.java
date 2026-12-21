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

    // SN10 (vaadin/flow#28104): variadic. The last parameter of the function
    // that the server sends collects the rest into an array, as the bundled
    // function does
    @JsExpression("target.textContent = 'SN10:' + $0 + ':' + $1.length + ':' + $1.join('|') + ':' + from;")
    @JsFunctionParameterNames({ "target", "from" })
    JsFunction joined(String prefix, String... parts);

    // SN10c (vaadin/flow#28104): the form of SnippetView in the root app,
    // which spreads the rest parameter $1 into a new array. separator is a
    // parameter of the function, which BundledCallerJs.callWithSeparator
    // passes
    @JsExpression("target.textContent = 'SN10c:' + [$0, ...$1].join(separator);")
    @JsFunctionParameterNames({ "target", "separator" })
    JsFunction spread(String first, String... rest);

    // SN11 (vaadin/flow#28104): `this` of a snippet called as a plain
    // function. The bundle is a module, so strict code: `this` is undefined.
    // The source sent as a string must be strict code too
    @JsExpression("target.textContent = 'SN11:' + (this === undefined ? 'undefined' : String(this));")
    @JsFunctionParameterNames({ "target", "from" })
    JsFunction thisValue();
}
