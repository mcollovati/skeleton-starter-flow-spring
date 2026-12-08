package com.acme.widgets;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsModuleInvokers;

/**
 * The connector module acme-gauge.js, run as the JavaScript initializer of the
 * gauge element.
 */
@JsDefinition
@JsDefinitionImport(from = "./acme-gauge.js")
public interface GaugeConnector extends JsModuleInvokers {

    void init(Element gauge, JsFunction labelFormatter);
}
