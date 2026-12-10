package org.vaadin.example.domfilters;

import com.vaadin.flow.dom.DomEventFilter;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsSnippets;

/**
 * A declared filter, for the cases that switch between a declared filter and
 * a property path filter (F17, F18).
 */
@JsDefinition
public interface FilterSnippets extends JsSnippets {

    @JsExpression("return event.altKey;")
    DomEventFilter altKey();
}
