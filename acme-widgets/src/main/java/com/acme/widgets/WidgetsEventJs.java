package com.acme.widgets;

import com.vaadin.flow.dom.DomEventFilter;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsSnippets;

@JsDefinition
public interface WidgetsEventJs extends JsSnippets {

    @JsExpression("return event.target.value.length > 2;")
    DomEventFilter longerThanTwo();
}
