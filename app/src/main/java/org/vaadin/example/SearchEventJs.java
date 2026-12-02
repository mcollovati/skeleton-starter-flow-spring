package org.vaadin.example;

import com.vaadin.flow.dom.DomEventFilter;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsSnippets;

@JsDefinition
public interface SearchEventJs extends JsSnippets {

    @JsExpression("return event.key === 'Enter';")
    DomEventFilter enterKey();
}
