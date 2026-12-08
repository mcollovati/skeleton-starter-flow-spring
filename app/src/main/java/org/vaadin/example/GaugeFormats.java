package org.vaadin.example;

import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsFunctionParameterNames;
import com.vaadin.flow.js.JsSnippets;

/**
 * Label formats for the gauge of acme-widgets.
 */
@JsDefinition
public interface GaugeFormats extends JsSnippets {

    @JsExpression("return value + ' %';")
    @JsFunctionParameterNames("value")
    JsFunction percent();

    @JsExpression("return value + ' units';")
    @JsFunctionParameterNames("value")
    JsFunction units();
}
