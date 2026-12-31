package org.vaadin.example;

import com.vaadin.flow.dom.DomEventFilter;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsSnippets;

/** A custom filter, as an application or an add-on can declare it. */
@JsDefinition
public interface TagFilterJs extends JsSnippets {

    @JsExpression("return event.composedPath()[0].localName === $0;")
    DomEventFilter isTargetTag(String tag);
}
