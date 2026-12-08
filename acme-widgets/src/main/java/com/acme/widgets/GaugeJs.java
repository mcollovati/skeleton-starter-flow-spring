package com.acme.widgets;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * Calls on the gauge element, through the connector that the initializer
 * installed.
 */
@JsDefinition
public interface GaugeJs extends JsInvokers {

    @JsExpression("this.$acmeGauge.setValue($0)")
    void setValue(double value);
}
