package com.acme.addon.unbundled;

import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsSnippets;

/**
 * SN8 and SN9: a snippet that an add-on keeps in a static field, the pattern
 * that the {@code DomEventData} Javadoc shows. The bundle lacks it.
 */
@JsDefinition
public interface UnbundledStaticSnippets extends JsSnippets {

    // An initializer runs with the element as this and no arguments
    @JsExpression("this.textContent = 'SN8:' + $0; return null;")
    JsFunction initializer(String tag);
}
